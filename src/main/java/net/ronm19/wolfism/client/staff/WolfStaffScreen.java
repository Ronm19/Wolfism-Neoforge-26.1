package net.ronm19.wolfism.client.staff;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.ronm19.wolfism.registry.ModItems;
import net.ronm19.wolfism.staff.StaffMenuAction;
import net.ronm19.wolfism.staff.StaffMenuAction.Action;
import net.ronm19.wolfism.staff.StaffMenuSnapshot;
import net.ronm19.wolfism.staff.StaffMenuSnapshot.AbilityRow;
import net.ronm19.wolfism.staff.StaffMenuSnapshot.WolfRow;
import org.jspecify.annotations.Nullable;

/** A non-pausing view of the server's nearby pack. Browsing never issues an order. */
public final class WolfStaffScreen extends Screen {
    private static final int TEXT = 0xffeee8d6, MUTED = 0xffb6b4aa, GOLD = 0xffd4b56c;
    private static final int PANEL = 0xf21c201e, INNER = 0xff111613, BORDER = 0xff64705f;
    private static final int GAP = 6;
    private StaffMenuSnapshot snapshot;
    private int sequence, pendingRequest, pendingAge, refreshAge;
    private boolean closed, stale, updatingRoster, openDetailsNextTick;
    private boolean detailsTab = true;
    private String searchText = "";
    private Component localFeedback = Component.empty();
    private Component lastFeedback = Component.empty();
    private int feedbackTicks;
    private int left, top, panelWidth, panelHeight, bodyTop, bodyBottom;
    private boolean compact;
    private int rosterX, rosterWidth, detailX, detailWidth;
    private EditBox search;
    private Button allButton, previousPage, nextPage, packTab, ordersTab;
    private WolfList roster;
    private DetailsList details;
    private final Map<UUID, WolfEntry> rows = new HashMap<>();
    private final List<AbilityEntry> cards = new ArrayList<>();
    private final List<Button> commands = new ArrayList<>();
    private @Nullable UUID detailsFor;
    private List<String> abilityIds = List.of();
    private double rememberedRosterScroll, rememberedDetailsScroll;

    public WolfStaffScreen(StaffMenuSnapshot snapshot) {
        super(tr("title"));
        this.snapshot = snapshot;
        this.sequence = snapshot.acknowledgedRequest();
    }

    UUID session() { return snapshot.session(); }

    void accept(StaffMenuSnapshot next) {
        if (closed || !snapshot.session().equals(next.session()) || next.revision() < snapshot.revision()) return;
        snapshot = next;
        if (!next.feedback().getString().isEmpty()) rememberFeedback(WolfStaffPresentation.feedback(next.feedback()));
        sequence = Math.max(sequence, next.acknowledgedRequest());
        if (pendingRequest != 0 && next.acknowledgedRequest() >= pendingRequest) {
            pendingRequest = 0;
            stale = false;
            localFeedback = Component.empty();
        }
        refreshAge = 0;
        if (roster != null) {
            updateRoster(false);
            updateDetails(false);
            updateControls();
        }
    }

    @Override
    protected void init() {
        rows.clear(); cards.clear(); commands.clear();
        panelWidth = Math.max(1, Math.min(420, width - 16));
        panelHeight = Math.max(1, Math.min(300, height - 16));
        left = (width - panelWidth) / 2; top = (height - panelHeight) / 2;
        compact = panelWidth < 520;
        bodyTop = top + (compact ? 64 : 42);
        bodyBottom = top + panelHeight - 34;
        rosterX = left + 8;
        rosterWidth = compact ? panelWidth - 16 : Math.min(216, Math.max(172, panelWidth / 3));
        detailX = compact ? rosterX : rosterX + rosterWidth + 10;
        detailWidth = compact ? rosterWidth : left + panelWidth - 8 - detailX;
        if (compact) {
            int tabWidth = (panelWidth - 22) / 2;
            packTab = addRenderableWidget(button(tr("tab.pack"), rosterX, top + 39, tabWidth, b -> showTab(false)));
            ordersTab = addRenderableWidget(button(tr("tab.orders"), rosterX + tabWidth + GAP, top + 39, tabWidth, b -> showTab(true)));
        } else { packTab = null; ordersTab = null; }
        search = addRenderableWidget(new EditBox(font, rosterX, bodyTop, rosterWidth, 20, tr("search")));
        search.setMaxLength(64); search.setHint(tr("search")); search.setValue(searchText);
        search.setTooltip(Tooltip.create(tr("search.help")));
        search.setResponder(value -> { searchText = value; updateRoster(true); });
        allButton = addRenderableWidget(button(tr("all"), rosterX, bodyTop + 24, rosterWidth, b -> {
            select(null);
            openDetailsNextTick = compact;
        }));
        allButton.setTooltip(Tooltip.create(tr("scope.help")));
        int rosterTop = bodyTop + 49;
        roster = addRenderableWidget(new WolfList(rosterX, rosterTop, rosterWidth, Math.max(20, bodyBottom - rosterTop - 27)));
        previousPage = addRenderableWidget(button(Component.literal("<"), rosterX, bodyBottom - 22, 24, b -> changePage(-1)));
        nextPage = addRenderableWidget(button(Component.literal(">"), rosterX + rosterWidth - 24, bodyBottom - 22, 24, b -> changePage(1)));
        previousPage.setTooltip(Tooltip.create(tr("page.previous")));
        nextPage.setTooltip(Tooltip.create(tr("page.next")));
        details = addRenderableWidget(new DetailsList(detailX, bodyTop, detailWidth, Math.max(20, bodyBottom - bodyTop)));
        addRenderableWidget(button(tr("done"), left + panelWidth - 76, top + panelHeight - 26, 68, b -> onClose()));
        updateRoster(false);
        updateDetails(true);
        roster.setScrollAmount(rememberedRosterScroll);
        details.setScrollAmount(rememberedDetailsScroll);
        updateControls();
        setInitialFocus(compact && detailsTab ? details : search);
    }

    @Override
    protected void repositionElements() {
        if (roster != null) rememberedRosterScroll = roster.scrollAmount();
        if (details != null) rememberedDetailsScroll = details.scrollAmount();
        super.repositionElements();
    }

    private void showTab(boolean showDetails) {
        detailsTab = showDetails;
        updateControls();
        clearFocus();
        setInitialFocus(showDetails ? details : allButton);
    }

    private void select(@Nullable UUID wolf) {
        if (pendingRequest != 0 || Objects.equals(snapshot.selectedWolf(), wolf)) {
            return;
        }
        request(Action.SELECT, wolf, "", snapshot.page());
    }

    private void changePage(int delta) {
        if (pendingRequest != 0) return;
        request(Action.REFRESH, snapshot.selectedWolf(), "", Math.clamp(snapshot.page() + delta, 0, pages() - 1));
    }

    private int pages() { return Math.max(1, (snapshot.totalWolves() + StaffMenuSnapshot.PAGE_SIZE - 1) / StaffMenuSnapshot.PAGE_SIZE); }

    private void request(Action action, @Nullable UUID wolf, String id, int page) {
        if (closed || pendingRequest != 0 || minecraft.getConnection() == null) return;
        pendingRequest = ++sequence; pendingAge = 0;
        if (action == Action.COMMAND || action == Action.ABILITY) localFeedback = tr("waiting");
        WolfStaffClient.send(new StaffMenuAction(snapshot.session(), snapshot.revision(), pendingRequest, action, wolf, id, page));
        updateControls();
    }

    private void command(String id) {
        request(Action.COMMAND, snapshot.selectedWolf(), id, snapshot.page());
    }

    private boolean readyToCommand() {
        return !closed && !stale && pendingRequest == 0 && snapshot.totalWolves() > 0
                && (snapshot.selectedWolf() == null || snapshot.selectedDetails() != null);
    }

    private void updateControls() {
        if (roster == null) return;
        boolean showPack = !compact || !detailsTab;
        search.visible = showPack; allButton.visible = showPack; roster.visible = showPack;
        previousPage.visible = showPack; nextPage.visible = showPack;
        details.visible = !compact || detailsTab;
        allButton.active = pendingRequest == 0;
        allButton.setMessage(snapshot.selectedWolf() == null ? tr("all.selected", snapshot.totalWolves()) : tr("all.count", snapshot.totalWolves()));
        previousPage.active = pendingRequest == 0 && snapshot.page() > 0;
        nextPage.active = pendingRequest == 0 && snapshot.page() + 1 < pages();
        if (packTab != null) { packTab.active = detailsTab; ordersTab.active = !detailsTab; }
        for (Button button : commands) button.active = readyToCommand();
        for (AbilityEntry card : cards) card.refresh();
        for (DetailEntry entry : details.children()) {
            if (entry instanceof TargetEntry target) target.refresh();
            if (entry instanceof CommandsEntry order) order.refresh();
        }
    }

    private void updateRoster(boolean resetScroll) {
        if (roster == null) return;
        String filter = searchText.toLowerCase(Locale.ROOT).strip();
        List<WolfEntry> visible = new ArrayList<>();
        for (WolfRow wolf : snapshot.wolves()) {
            WolfEntry entry = rows.computeIfAbsent(wolf.uuid(), id -> new WolfEntry(wolf));
            entry.wolf = wolf;
            if (filter.isEmpty() || species(wolf).getString().toLowerCase(Locale.ROOT).contains(filter)) visible.add(entry);
        }
        rows.keySet().retainAll(snapshot.wolves().stream().map(WolfRow::uuid).toList());
        boolean changed = !roster.children().equals(visible);
        double scroll = resetScroll ? 0 : roster.scrollAmount();
        updatingRoster = true;
        try {
            if (changed) {
                WolfEntry focused = roster.getFocused();
                if (focused != null && !visible.contains(focused)) roster.setFocused(null);
                roster.replaceEntries(visible);
            }
            WolfEntry selected = rows.get(snapshot.selectedWolf());
            WolfEntry desired = visible.contains(selected) ? selected : null;
            // Re-selecting the same row makes Minecraft scroll it back into view.
            // A state refresh must preserve the player's current browsing position.
            if (roster.getSelected() != desired) roster.setSelected(desired);
            if (changed || resetScroll) roster.setScrollAmount(scroll);
        } finally { updatingRoster = false; }
    }

    private void updateDetails(boolean force) {
        List<AbilityRow> visibleAbilities = snapshot.abilities().stream()
                .filter(ability -> !WolfStaffPresentation.passive(abilitySpecies(), ability)).toList();
        List<String> ids = visibleAbilities.stream().map(AbilityRow::id).toList();
        if (force || !Objects.equals(detailsFor, snapshot.selectedWolf()) || !abilityIds.equals(ids)) {
            boolean sameWolf = Objects.equals(detailsFor, snapshot.selectedWolf());
            double scroll = sameWolf && !force ? details.scrollAmount() : 0;
            detailsFor = snapshot.selectedWolf(); abilityIds = ids;
            if (getFocused() == details) clearFocus();
            details.setFocused(null);
            details.clearEntries(); cards.clear(); commands.clear();
            details.append(new SummaryEntry(), 62);
            details.append(new CommandsEntry(), ((9 + commandColumns() - 1) / commandColumns()) * 23 + 3);
            details.append(new TargetEntry(), 46);
            if (snapshot.selectedWolf() != null) {
                details.append(new SectionEntry(tr("abilities")), 20);
                if (snapshot.selectedDetails() == null) details.append(new TextEntry(tr("unavailable.help")), 44);
                else if (visibleAbilities.isEmpty()) details.append(new TextEntry(tr("abilities.empty")), 48);
                else for (AbilityRow ability : visibleAbilities) {
                    AbilityEntry card = new AbilityEntry(ability); cards.add(card); details.append(card, card.height());
                }
            }
            details.setScrollAmount(scroll);
        } else {
            for (int i = 0; i < cards.size(); i++) cards.get(i).ability = visibleAbilities.get(i);
        }
    }

    @Override
    public void tick() {
        if (feedbackTicks > 0) feedbackTicks--;
        if (minecraft.player == null || !minecraft.player.isAlive() || minecraft.level == null || minecraft.getConnection() == null
                || !minecraft.player.getMainHandItem().is(ModItems.WOLF_STAFF.get())
                    && !minecraft.player.getOffhandItem().is(ModItems.WOLF_STAFF.get())
                || !minecraft.level.dimension().identifier().equals(snapshot.dimension())) { onClose(); return; }
        // Selection callbacks run inside Minecraft's focus dispatch. Switch panes
        // afterward, so the completed click cannot refocus a now-hidden roster.
        if (openDetailsNextTick) { openDetailsNextTick = false; showTab(true); }
        if (pendingRequest != 0 && ++pendingAge > 200) {
            // Never retry a mutation: reconcile with a new read-only refresh.
            pendingRequest = 0; stale = true; localFeedback = tr("timeout"); refreshAge = 20;
        }
        if (++refreshAge >= 20 && pendingRequest == 0) {
            refreshAge = 0;
            request(Action.REFRESH, snapshot.selectedWolf(), "", snapshot.page());
        }
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean isInGameUi() { return true; }

    @Override
    public void onClose() { closeSession(); super.onClose(); }

    @Override
    public void removed() { closeSession(); }

    private void closeSession() {
        if (closed) return;
        closed = true;
        WolfStaffClient.send(new StaffMenuAction(snapshot.session(), snapshot.revision(), ++sequence,
                Action.CLOSE, snapshot.selectedWolf(), "", snapshot.page()));
    }

    @Override
    public Component getNarrationMessage() {
        WolfRow selected = snapshot.selectedDetails();
        Component selection = snapshot.selectedWolf() == null ? tr("all.count", snapshot.totalWolves())
                : selected == null ? tr("unavailable") : describe(selected);
        return title.copy().append(". ").append(selection);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        graphics.outline(left, top, panelWidth, panelHeight, BORDER);
        graphics.fill(left + 1, top + 1, left + panelWidth - 1, top + 3, GOLD);
        graphics.text(font, title, left + 10, top + 9, TEXT);
        clipped(graphics, tr("subtitle"), left + 10, top + 23, panelWidth - 20, MUTED);
        graphics.horizontalLine(left + 8, left + panelWidth - 9, bodyBottom + 4, BORDER);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (roster.visible) {
            graphics.centeredText(font, tr("page", snapshot.page() + 1, pages()), rosterX + rosterWidth / 2, bodyBottom - 16, MUTED);
            if (roster.children().isEmpty()) {
                graphics.textWithWordWrap(font, tr(snapshot.totalWolves() == 0 ? "empty" : "no_matches"),
                        rosterX + 7, roster.getY() + 8, Math.max(20, rosterWidth - 18), MUTED);
            }
        }
        Component message = !localFeedback.getString().isEmpty() ? localFeedback
                : feedbackTicks > 0 ? lastFeedback : WolfStaffPresentation.feedback(snapshot.feedback());
        if (message.getString().isEmpty()) message = tr("scope.short");
        clipped(graphics, message, left + 9, top + panelHeight - 23, panelWidth - 96, stale ? 0xffffbb88 : MUTED);
        if (mouseX >= left + 8 && mouseX < left + panelWidth - 80
                && mouseY >= top + panelHeight - 30 && mouseY < top + panelHeight - 5) {
            graphics.setTooltipForNextFrame(message, mouseX, mouseY);
        }
    }

    private final class WolfList extends ObjectSelectionList<WolfEntry> {
        WolfList(int x, int y, int w, int h) {
            super(Minecraft.getInstance(), w, h, y, 39);
            centerListVertically = false;
            updateSizeAndPosition(w, h, x, y);
        }
        @Override public int getRowWidth() { return Math.max(20, getWidth() - 14); }
        @Override public @Nullable ComponentPath nextFocusPath(FocusNavigationEvent event) { return visible ? super.nextFocusPath(event) : null; }
        @Override protected int scrollBarX() { return getRight() - 6; }
        @Override protected void extractListSeparators(GuiGraphicsExtractor g) {}
        @Override protected void extractListBackground(GuiGraphicsExtractor g) { g.fill(getX(), getY(), getRight(), getBottom(), INNER); }
        @Override public void setSelected(@Nullable WolfEntry entry) {
            super.setSelected(entry);
            if (!updatingRoster && entry != null) select(entry.wolf.uuid());
        }
    }

    private final class WolfEntry extends ObjectSelectionList.Entry<WolfEntry> {
        private WolfRow wolf;
        WolfEntry(WolfRow wolf) { this.wolf = wolf; }
        @Override public Component getNarration() { return describe(wolf); }
        @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (event.button() != 0 || pendingRequest != 0) return false;
            roster.setSelected(this); openDetailsNextTick = compact; return true;
        }
        @Override public boolean keyPressed(KeyEvent event) {
            if (event.isSelection() && pendingRequest == 0) {
                select(wolf.uuid()); openDetailsNextTick = compact; return true;
            }
            return false;
        }
        @Override public void extractContent(GuiGraphicsExtractor g, int mx, int my, boolean hovered, float a) {
            int x = getContentX() + 3, y = getContentY() + 2, w = getContentWidth() - 6;
            if (hovered) g.fill(getX() + 1, getY() + 1, getX() + getWidth() - 1, getY() + getHeight() - 1, 0xff283229);
            clipped(g, species(wolf), x, y + 2, w, Objects.equals(wolf.uuid(), snapshot.selectedWolf()) ? GOLD : TEXT);
            clipped(g, tr("row.state", order(wolf), distance(wolf.distance())), x, y + 15, w, MUTED);
            healthBar(g, wolf, x, y + 28, Math.min(64, w), 4);
            if (hovered) g.setTooltipForNextFrame(describe(wolf), mx, my);
        }
    }

    private final class DetailsList extends ContainerObjectSelectionList<DetailEntry> {
        DetailsList(int x, int y, int w, int h) {
            super(Minecraft.getInstance(), w, h, y, 40);
            centerListVertically = false;
            updateSizeAndPosition(w, h, x, y);
        }
        void append(DetailEntry entry, int height) { addEntry(entry, height); }
        @Override public int getRowWidth() { return Math.max(20, getWidth() - 12); }
        @Override public @Nullable ComponentPath nextFocusPath(FocusNavigationEvent event) { return visible ? super.nextFocusPath(event) : null; }
        @Override protected int scrollBarX() { return getRight() - 6; }
        @Override protected void extractListSeparators(GuiGraphicsExtractor g) {}
        @Override protected void extractListBackground(GuiGraphicsExtractor g) { g.fill(getX(), getY(), getRight(), getBottom(), INNER); }
    }

    private abstract class DetailEntry extends ContainerObjectSelectionList.Entry<DetailEntry> {
        final List<Button> buttons = new ArrayList<>();
        @Override public List<? extends GuiEventListener> children() { return buttons; }
        @Override public List<? extends NarratableEntry> narratables() { return buttons; }
        @Override public void setX(int x) { super.setX(x); layoutButtons(); }
        @Override public void setY(int y) { super.setY(y); layoutButtons(); }
        @Override public void setWidth(int width) { super.setWidth(width); layoutButtons(); }
        @Override public void setHeight(int height) { super.setHeight(height); layoutButtons(); }
        void layoutButtons() {}
        void drawButtons(GuiGraphicsExtractor g, int mx, int my, float a) {
            for (Button b : buttons) b.extractRenderState(g, mx, my, a);
        }
    }

    private final class SummaryEntry extends DetailEntry {
        @Override public void extractContent(GuiGraphicsExtractor g, int mx, int my, boolean hovered, float a) {
            int x = getContentX() + 4, y = getContentY() + 3, w = getContentWidth() - 8;
            WolfRow wolf = snapshot.selectedDetails();
            if (snapshot.selectedWolf() == null) {
                clipped(g, tr("all.count", snapshot.totalWolves()), x, y, w, GOLD);
                clipped(g, tr("scope.short"), x, y + 13, w, MUTED);
                clipped(g, tr("all.help"), x, y + 27, w, MUTED);
                clipped(g, tr("home.pack_ready", snapshot.homeReadyCount(), snapshot.totalWolves()), x, y + 41, w, MUTED);
            } else if (wolf == null) {
                clipped(g, tr("unavailable"), x, y, w, GOLD);
                clipped(g, tr("unavailable.help"), x, y + 14, w, MUTED);
            } else {
                clipped(g, species(wolf), x, y + 1, w, GOLD);
                clipped(g, tr("row.state", order(wolf), distance(wolf.distance())), x, y + 14, w, MUTED);
                int barWidth = Math.min(64, Math.max(24, w / 3));
                healthBar(g, wolf, x, y + 33, barWidth, 5);
                clipped(g, tr("health", number(wolf.health()), number(wolf.maxHealth())), x + barWidth + 7, y + 30, w - barWidth - 7, TEXT);
                clipped(g, tr(wolf.homeHere() ? "home.ready" : "home.not_ready"), x, y + 45, w, MUTED);
                if (hovered) g.setTooltipForNextFrame(describe(wolf), mx, my);
            }
        }
    }

    private int commandColumns() { return detailWidth >= 360 ? 4 : detailWidth >= 270 ? 3 : 2; }

    private final class CommandsEntry extends DetailEntry {
        private final String[] ids = {"follow", "sit", "guard", "attack", "recall", "set_home", "return_home", "wander", "patrol"};
        CommandsEntry() {
            for (String id : ids) {
                Button b = button(tr("command." + id), 0, 0, 60, ignored -> command(id));
                b.setTooltip(Tooltip.create(tr("command." + id + ".help")));
                buttons.add(b); commands.add(b);
            }
        }
        @Override void layoutButtons() {
            int columns = commandColumns();
            int w = Math.max(20, (getContentWidth() - (columns - 1) * 4 - 4) / columns);
            for (int i = 0; i < buttons.size(); i++) {
                buttons.get(i).setWidth(w);
                buttons.get(i).setPosition(getContentX() + 2 + (i % columns) * (w + 4), getContentY() + (i / columns) * 23);
            }
        }
        void refresh() {
            boolean home = snapshot.selectedWolf() == null ? snapshot.homeReadyCount() > 0
                    : snapshot.selectedDetails() != null && snapshot.selectedDetails().homeHere();
            for (int i = 0; i < ids.length; i++) {
                String id = ids[i];
                boolean requiresHome = id.equals("return_home") || id.equals("patrol");
                Button b = buttons.get(i);
                b.active = readyToCommand() && (!requiresHome || home);
                b.setTooltip(Tooltip.create(tr(requiresHome && !home ? "home.required" : "command." + id + ".help")));
            }
        }
        @Override public void extractContent(GuiGraphicsExtractor g, int mx, int my, boolean hovered, float a) { drawButtons(g, mx, my, a); }
    }

    private final class TargetEntry extends DetailEntry {
        final Button focus = button(tr("target.attack"), 0, 0, 110, b -> command("focus"));
        TargetEntry() { buttons.add(focus); }
        @Override void layoutButtons() { focus.setWidth(Math.min(110, Math.max(40, getContentWidth() - 8))); focus.setPosition(getContentX() + 3, getContentY() + 18); }
        void refresh() {
            focus.active = readyToCommand() && snapshot.focusAvailable();
            focus.setTooltip(Tooltip.create(tr(snapshot.focusAvailable() ? "target.help" : "target.none.help")));
        }
        @Override public void extractContent(GuiGraphicsExtractor g, int mx, int my, boolean hovered, float a) {
            Component target = snapshot.focusAvailable() ? tr("target.named", snapshot.aimedTargetName()) : tr("target.none");
            clipped(g, target, getContentX() + 3, getContentY() + 4, getContentWidth() - 8, MUTED);
            drawButtons(g, mx, my, a);
        }
    }

    private final class SectionEntry extends DetailEntry {
        final Component label;
        SectionEntry(Component label) { this.label = label; }
        @Override public void extractContent(GuiGraphicsExtractor g, int mx, int my, boolean hovered, float a) {
            g.horizontalLine(getContentX() + 3, getContentRight() - 4, getContentY() + 1, BORDER);
            g.text(font, label, getContentX() + 3, getContentY() + 7, GOLD);
        }
    }

    private final class TextEntry extends DetailEntry {
        final Component text;
        TextEntry(Component text) { this.text = text; }
        @Override public void extractContent(GuiGraphicsExtractor g, int mx, int my, boolean hovered, float a) {
            wrapped(g, text, getContentX() + 4, getContentY() + 4, getContentWidth() - 8, 3, MUTED);
            if (hovered) g.setTooltipForNextFrame(text, mx, my);
        }
    }

    private final class AbilityEntry extends DetailEntry {
        AbilityRow ability;
        final Button activate, info;
        final boolean passive;
        AbilityEntry(AbilityRow ability) {
            this.ability = ability;
            passive = WolfStaffPresentation.passive(abilitySpecies(), ability);
            activate = button(tr("ability.use"), 0, 0, 82,
                    b -> request(Action.ABILITY, snapshot.selectedWolf(), this.ability.id(), snapshot.page()));
            info = Button.builder(Component.literal("?"), b -> rememberFeedback(narration()))
                    .bounds(0, 0, 20, 20).createNarration(supplier -> narration()).build();
            if (!passive) buttons.add(activate);
            buttons.add(info);
            refresh();
        }
        int descriptionLines() { return Math.max(1, font.split(description(), Math.max(20, detailWidth - 30)).size()); }
        int height() { return (passive ? 45 : 61) + descriptionLines() * font.lineHeight; }
        Component abilityTitle() { return WolfStaffPresentation.abilityTitle(abilitySpecies(), ability); }
        Component description() { return WolfStaffPresentation.abilityDescription(abilitySpecies(), ability); }
        Component state() { return WolfStaffPresentation.abilityStatus(abilitySpecies(), ability); }
        MutableComponent narration() { return abilityTitle().copy().append(". ").append(WolfStaffPresentation.abilityHelp(abilitySpecies(), ability)); }
        void refresh() {
            activate.active = readyToCommand() && snapshot.selectedWolf() != null && ability.enabled();
            activate.setTooltip(Tooltip.create(narration()));
            info.setTooltip(Tooltip.create(narration()));
        }
        @Override void layoutButtons() {
            if (activate == null || info == null) return;
            int buttonY = getContentY() + getContentHeight() - 24;
            activate.setPosition(getContentX() + 4, buttonY);
            info.setPosition(getContentRight() - 25, buttonY);
        }
        @Override public void extractContent(GuiGraphicsExtractor g, int mx, int my, boolean hovered, float a) {
            int x = getContentX(), y = getContentY(), w = getContentWidth();
            g.fill(x, y, x + w, y + getContentHeight(), 0xff242a24);
            g.fill(x, y, x + 2, y + getContentHeight(), ability.enabled() ? GOLD : BORDER);
            clipped(g, abilityTitle(), x + 6, y + 4, w - 12, TEXT);
            wrapped(g, description(), x + 6, y + 18, w - 12, descriptionLines(), MUTED);
            int statusY = y + getContentHeight() - (passive ? 18 : 35);
            clipped(g, state(), x + 6, statusY, w - (passive ? 36 : 12), ability.enabled() ? 0xffb6d7a5 : MUTED);
            drawButtons(g, mx, my, a);
        }
    }

    private Identifier abilitySpecies() {
        WolfRow selected = snapshot.selectedDetails();
        return selected == null ? Identifier.fromNamespaceAndPath("wolfism", "timber_wolf") : selected.species();
    }

    private Button button(Component label, int x, int y, int w, Button.OnPress press) {
        return Button.builder(label, press).bounds(x, y, w, 20).build();
    }
    private void rememberFeedback(Component message) { lastFeedback = message; feedbackTicks = 120; }
    private static MutableComponent tr(String key, Object... args) { return Component.translatable("screen.wolfism.staff." + key, args); }
    private static Component species(WolfRow wolf) { return WolfStaffPresentation.name(wolf.species()); }
    private static Component order(WolfRow wolf) {
        return tr("order." + (wolf.recalling() ? "recall" : wolf.sitting() ? "sit" : wolf.order()));
    }
    private static String number(float number) { return String.format(Locale.ROOT, "%.1f", number); }
    private static String distance(float distance) { return Integer.toString(Math.round(distance)); }
    private static Component describe(WolfRow wolf) {
        return tr("wolf.narration", species(wolf), species(wolf), number(wolf.health()), number(wolf.maxHealth()),
                order(wolf), distance(wolf.distance()), wolf.baby() ? tr("baby") : Component.empty());
    }
    private void clipped(GuiGraphicsExtractor g, Component text, int x, int y, int maxWidth, int color) {
        if (maxWidth <= 0) return;
        g.enableScissor(x, y, x + maxWidth, y + font.lineHeight + 1);
        g.text(font, text, x, y, color);
        g.disableScissor();
    }
    private void wrapped(GuiGraphicsExtractor g, Component text, int x, int y, int maxWidth, int maxLines, int color) {
        if (maxWidth <= 0) return;
        var lines = font.split(text, maxWidth);
        for (int i = 0; i < Math.min(maxLines, lines.size()); i++) g.text(font, lines.get(i), x, y + i * font.lineHeight, color);
    }
    private static void healthBar(GuiGraphicsExtractor g, WolfRow wolf, int x, int y, int width, int height) {
        g.fill(x, y, x + width, y + height, 0xff3c302c);
        float fraction = wolf.maxHealth() <= 0 ? 0 : Math.clamp(wolf.health() / wolf.maxHealth(), 0f, 1f);
        g.fill(x, y, x + Math.round(width * fraction), y + height, 0xff8eae6a);
    }
}
