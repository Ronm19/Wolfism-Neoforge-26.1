package net.ronm19.wolfism.client.staff;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.ronm19.wolfism.client.staff.WolfStaffPresentation.GuideAbility;
import org.jspecify.annotations.Nullable;

/** The Wolf Codex is a read-only guide, independent of the nearby companion roster. */
public final class WolfCodexScreen extends Screen {
    private static final int TEXT = 0xffeee8d6, MUTED = 0xffb6b4aa, GOLD = 0xffd4b56c;
    private static final int PANEL = 0xf21c201e, INNER = 0xff111613, BORDER = 0xff64705f;
    private final List<Identifier> profiles;
    private final Map<Identifier, WolfEntry> rows = new HashMap<>();
    private Identifier selectedSpecies;
    private String searchText = "";
    private boolean compact, detailsTab, updatingRoster, openDetailsNextTick;
    private int left, top, panelWidth, panelHeight, bodyTop, bodyBottom;
    private int rosterX, rosterWidth, detailX, detailWidth;
    private EditBox search;
    private WolfList roster;
    private GuideList details;
    private Button wolvesTab, guideTab;
    private double rememberedRosterScroll, rememberedDetailsScroll;

    public WolfCodexScreen() {
        super(tr("title"));
        profiles = WolfStaffPresentation.profiles().stream()
                .sorted(Comparator.comparing(id -> WolfStaffPresentation.name(id).getString(), String.CASE_INSENSITIVE_ORDER))
                .toList();
        selectedSpecies = profiles.isEmpty() ? Identifier.fromNamespaceAndPath("wolfism", "timber_wolf") : profiles.getFirst();
    }

    @Override protected void init() {
        rows.clear();
        panelWidth = Math.max(1, Math.min(720, width - 16));
        panelHeight = Math.max(1, Math.min(430, height - 16));
        left = (width - panelWidth) / 2; top = (height - panelHeight) / 2;
        compact = panelWidth < 520;
        bodyTop = top + (compact ? 64 : 42); bodyBottom = top + panelHeight - 34;
        rosterX = left + 8;
        rosterWidth = compact ? panelWidth - 16 : Math.min(216, Math.max(174, panelWidth / 3));
        detailX = compact ? rosterX : rosterX + rosterWidth + 10;
        detailWidth = compact ? rosterWidth : left + panelWidth - 8 - detailX;
        if (compact) {
            int tabWidth = (panelWidth - 22) / 2;
            wolvesTab = addRenderableWidget(button(tr("tab.wolves"), rosterX, top + 39, tabWidth, b -> showTab(false)));
            guideTab = addRenderableWidget(button(tr("tab.guide"), rosterX + tabWidth + 6, top + 39, tabWidth, b -> showTab(true)));
        } else { wolvesTab = null; guideTab = null; }
        addRenderableWidget(button(tr("crafting.open"), left + panelWidth - 86, top + 8, 78, b -> openCrafting()));
        search = addRenderableWidget(new EditBox(font, rosterX, bodyTop, rosterWidth, 20, tr("search")));
        search.setMaxLength(64); search.setHint(tr("search")); search.setValue(searchText);
        search.setTooltip(Tooltip.create(tr("search.help")));
        search.setResponder(value -> { searchText = value; updateRoster(true); });
        int listTop = bodyTop + 25;
        roster = addRenderableWidget(new WolfList(rosterX, listTop, rosterWidth, Math.max(20, bodyBottom - listTop - 15)));
        details = addRenderableWidget(new GuideList(detailX, bodyTop, detailWidth, Math.max(20, bodyBottom - bodyTop)));
        addRenderableWidget(button(tr("done"), left + panelWidth - 76, top + panelHeight - 26, 68, b -> onClose()));
        updateRoster(false); updateDetails();
        roster.setScrollAmount(rememberedRosterScroll); details.setScrollAmount(rememberedDetailsScroll);
        updateControls();
        setInitialFocus(compact && detailsTab ? details : search);
    }

    @Override protected void repositionElements() {
        if (roster != null) rememberedRosterScroll = roster.scrollAmount();
        if (details != null) rememberedDetailsScroll = details.scrollAmount();
        super.repositionElements();
    }

    private void openCrafting() {
        rememberedRosterScroll = roster.scrollAmount();
        rememberedDetailsScroll = details.scrollAmount();
        minecraft.setScreen(new WolfCodexRecipes(this));
    }

    private void showTab(boolean showDetails) {
        detailsTab = showDetails; updateControls(); clearFocus();
        setInitialFocus(showDetails ? details : search);
    }

    private void updateControls() {
        if (roster == null) return;
        search.visible = roster.visible = !compact || !detailsTab;
        details.visible = !compact || detailsTab;
        if (wolvesTab != null) { wolvesTab.active = detailsTab; guideTab.active = !detailsTab; }
    }

    private void choose(Identifier species) {
        if (Objects.equals(selectedSpecies, species)) return;
        selectedSpecies = species; updateDetails();
    }

    private void updateRoster(boolean resetScroll) {
        if (roster == null) return;
        String filter = searchText.toLowerCase(Locale.ROOT).strip();
        List<WolfEntry> visible = new ArrayList<>();
        for (Identifier species : profiles) {
            WolfEntry entry = rows.computeIfAbsent(species, WolfEntry::new);
            String searchable = WolfStaffPresentation.name(species).getString() + " " + WolfStaffPresentation.habitat(species).getString();
            if (filter.isEmpty() || searchable.toLowerCase(Locale.ROOT).contains(filter)) visible.add(entry);
        }
        double scroll = resetScroll ? 0 : roster.scrollAmount();
        updatingRoster = true;
        try {
            WolfEntry focused = roster.getFocused();
            if (focused != null && !visible.contains(focused)) roster.setFocused(null);
            roster.replaceEntries(visible);
            WolfEntry selected = rows.get(selectedSpecies);
            WolfEntry desired = visible.contains(selected) ? selected : null;
            if (roster.getSelected() != desired) roster.setSelected(desired);
            roster.setScrollAmount(scroll);
        } finally { updatingRoster = false; }
    }

    private void updateDetails() {
        if (details == null) return;
        if (getFocused() == details) clearFocus();
        details.setFocused(null); details.clearEntries();
        details.append(new HeadingEntry(selectedSpecies), 62);
        details.append(new TextEntry(tr("about"), WolfStaffPresentation.overview(selectedSpecies)), textHeight(WolfStaffPresentation.overview(selectedSpecies)));
        details.append(new TextEntry(tr("habitat"), WolfStaffPresentation.habitat(selectedSpecies)), textHeight(WolfStaffPresentation.habitat(selectedSpecies)));
        details.append(new SectionEntry(tr("abilities")), 23);
        for (GuideAbility ability : WolfStaffPresentation.abilities(selectedSpecies)) {
            AbilityEntry entry = new AbilityEntry(ability); details.append(entry, entry.height());
        }
        details.setScrollAmount(0);
    }

    private int lineCount(Component text) { return Math.max(1, font.split(text, Math.max(20, detailWidth - 30)).size()); }
    private int textHeight(Component text) { return 25 + lineCount(text) * font.lineHeight; }

    @Override public void tick() {
        if (openDetailsNextTick) { openDetailsNextTick = false; showTab(true); }
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean isInGameUi() { return true; }
    @Override public Component getNarrationMessage() { return title.copy().append(". ").append(WolfStaffPresentation.name(selectedSpecies)); }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        graphics.outline(left, top, panelWidth, panelHeight, BORDER);
        graphics.fill(left + 1, top + 1, left + panelWidth - 1, top + 3, GOLD);
        graphics.text(font, title, left + 10, top + 9, TEXT);
        clipped(graphics, tr("subtitle"), left + 10, top + 23, panelWidth - 104, MUTED);
        graphics.horizontalLine(left + 8, left + panelWidth - 9, bodyBottom + 4, BORDER);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (roster.visible) {
            graphics.centeredText(font, tr("roster.count", roster.children().size(), profiles.size()), rosterX + rosterWidth / 2, bodyBottom - 10, MUTED);
            if (roster.children().isEmpty()) graphics.textWithWordWrap(font, tr("no_matches"), rosterX + 7, roster.getY() + 8, Math.max(20, rosterWidth - 18), MUTED);
        }
        clipped(graphics, tr("footer"), left + 9, top + panelHeight - 23, panelWidth - 96, MUTED);
    }

    private final class WolfList extends ObjectSelectionList<WolfEntry> {
        WolfList(int x, int y, int w, int h) {
            super(Minecraft.getInstance(), w, h, y, 42); centerListVertically = false; updateSizeAndPosition(w, h, x, y);
        }
        @Override public int getRowWidth() { return Math.max(20, getWidth() - 14); }
        @Override public @Nullable ComponentPath nextFocusPath(FocusNavigationEvent event) { return visible ? super.nextFocusPath(event) : null; }
        @Override protected int scrollBarX() { return getRight() - 6; }
        @Override protected void extractListSeparators(GuiGraphicsExtractor g) {}
        @Override protected void extractListBackground(GuiGraphicsExtractor g) { g.fill(getX(), getY(), getRight(), getBottom(), INNER); }
        @Override public void setSelected(@Nullable WolfEntry entry) {
            super.setSelected(entry); if (!updatingRoster && entry != null) choose(entry.species);
        }
    }

    private final class WolfEntry extends ObjectSelectionList.Entry<WolfEntry> {
        final Identifier species;
        WolfEntry(Identifier species) { this.species = species; }
        @Override public Component getNarration() { return WolfStaffPresentation.name(species).copy().append(". ").append(WolfStaffPresentation.overview(species)); }
        @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (event.button() != 0) return false;
            roster.setSelected(this); openDetailsNextTick = compact; return true;
        }
        @Override public boolean keyPressed(KeyEvent event) {
            if (!event.isSelection()) return false;
            choose(species); openDetailsNextTick = compact; return true;
        }
        @Override public void extractContent(GuiGraphicsExtractor g, int mx, int my, boolean hovered, float a) {
            int x = getContentX() + 2, y = getContentY() + 2, w = getContentWidth() - 4;
            if (hovered) g.fill(getX() + 1, getY() + 1, getX() + getWidth() - 1, getY() + getHeight() - 1, 0xff283229);
            WolfStaffPortrait.draw(g, species, x, y, 32);
            clipped(g, WolfStaffPresentation.name(species), x + 36, y + 3, w - 36, species.equals(selectedSpecies) ? GOLD : TEXT);
            clipped(g, WolfStaffPresentation.habitat(species), x + 36, y + 17, w - 36, MUTED);
            if (hovered) g.setTooltipForNextFrame(getNarration().copy().append(". ").append(WolfStaffPresentation.habitat(species)), mx, my);
        }
    }

    private final class GuideList extends ObjectSelectionList<GuideEntry> {
        GuideList(int x, int y, int w, int h) {
            super(Minecraft.getInstance(), w, h, y, 40); centerListVertically = false; updateSizeAndPosition(w, h, x, y);
        }
        void append(GuideEntry entry, int height) { addEntry(entry, height); }
        @Override public int getRowWidth() { return Math.max(20, getWidth() - 12); }
        @Override public @Nullable ComponentPath nextFocusPath(FocusNavigationEvent event) { return visible ? super.nextFocusPath(event) : null; }
        @Override protected int scrollBarX() { return getRight() - 6; }
        @Override protected void extractListSeparators(GuiGraphicsExtractor g) {}
        @Override protected void extractListBackground(GuiGraphicsExtractor g) { g.fill(getX(), getY(), getRight(), getBottom(), INNER); }
    }

    private abstract class GuideEntry extends ObjectSelectionList.Entry<GuideEntry> { }
    private final class HeadingEntry extends GuideEntry {
        final Identifier species;
        HeadingEntry(Identifier species) { this.species = species; }
        @Override public Component getNarration() { return WolfStaffPresentation.name(species); }
        @Override public void extractContent(GuiGraphicsExtractor g, int mx, int my, boolean hovered, float a) {
            int x = getContentX() + 3, y = getContentY() + 3;
            WolfStaffPortrait.draw(g, species, x, y, 52);
            wrapped(g, WolfStaffPresentation.name(species), x + 58, y + 15, getContentWidth() - 64, GOLD);
        }
    }
    private final class TextEntry extends GuideEntry {
        final Component label, text;
        TextEntry(Component label, Component text) { this.label = label; this.text = text; }
        @Override public Component getNarration() { return label.copy().append(". ").append(text); }
        @Override public void extractContent(GuiGraphicsExtractor g, int mx, int my, boolean hovered, float a) {
            int x = getContentX() + 4, y = getContentY() + 4;
            g.text(font, label, x, y, GOLD);
            wrapped(g, text, x, y + 13, getContentWidth() - 10, MUTED);
        }
    }
    private final class SectionEntry extends GuideEntry {
        final Component label;
        SectionEntry(Component label) { this.label = label; }
        @Override public Component getNarration() { return label; }
        @Override public void extractContent(GuiGraphicsExtractor g, int mx, int my, boolean hovered, float a) {
            g.horizontalLine(getContentX() + 3, getContentRight() - 4, getContentY() + 1, BORDER);
            g.text(font, label, getContentX() + 3, getContentY() + 8, GOLD);
        }
    }
    private final class AbilityEntry extends GuideEntry {
        final GuideAbility ability;
        AbilityEntry(GuideAbility ability) { this.ability = ability; }
        Component kind() { return WolfStaffPresentation.guideAbilityUsage(selectedSpecies, ability); }
        int height() { return 29 + (lineCount(ability.title()) + lineCount(ability.description()) + lineCount(kind())) * font.lineHeight; }
        @Override public Component getNarration() { return ability.title().copy().append(". ").append(ability.description()).append(". ").append(kind()); }
        @Override public void extractContent(GuiGraphicsExtractor g, int mx, int my, boolean hovered, float a) {
            int x = getContentX(), y = getContentY(), w = getContentWidth();
            g.fill(x, y, x + w, y + getContentHeight() - 3, 0xff242a24);
            g.fill(x, y, x + 2, y + getContentHeight() - 3, ability.automatic() ? BORDER : GOLD);
            int titleY = y + 6;
            wrapped(g, ability.title(), x + 7, titleY, w - 14, TEXT);
            int descriptionY = titleY + lineCount(ability.title()) * font.lineHeight + 5;
            wrapped(g, ability.description(), x + 7, descriptionY, w - 14, MUTED);
            int kindY = descriptionY + lineCount(ability.description()) * font.lineHeight + 5;
            wrapped(g, kind(), x + 7, kindY, w - 14, GOLD);
        }
    }

    private Button button(Component label, int x, int y, int w, Button.OnPress press) { return Button.builder(label, press).bounds(x, y, w, 20).build(); }
    private static Component tr(String key, Object... args) { return Component.translatable("screen.wolfism.codex." + key, args); }
    private void clipped(GuiGraphicsExtractor g, Component text, int x, int y, int maxWidth, int color) {
        if (maxWidth <= 0) return;
        g.enableScissor(x, y, x + maxWidth, y + font.lineHeight + 1); g.text(font, text, x, y, color); g.disableScissor();
    }
    private void wrapped(GuiGraphicsExtractor g, Component text, int x, int y, int width, int color) {
        var lines = font.split(text, Math.max(20, width));
        for (int i = 0; i < lines.size(); i++) g.text(font, lines.get(i), x, y + i * font.lineHeight, color);
    }
}
