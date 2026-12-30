package net.ronm19.wolfism.client.staff;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.ronm19.wolfism.registry.ModItems;

/** A read-only crafting guide. Viewing a recipe never crafts or consumes items. */
public final class WolfCodexRecipes extends Screen {
    private static final int TEXT = 0xffeee8d6, MUTED = 0xffb6b4aa, GOLD = 0xffd4b56c;
    private static final int PANEL = 0xf21c201e, INNER = 0xff111613, BORDER = 0xff64705f;
    private static final int CELL = 18;
    private final WolfCodexScreen parent;
    private boolean codexRecipe;
    private int left, top, panelWidth, panelHeight, gridX, gridY, outputX, outputY;
    private Button staffTab, codexTab, backButton;

    public WolfCodexRecipes(WolfCodexScreen parent) {
        super(tr("title"));
        this.parent = parent;
    }

    @Override protected void init() {
        panelWidth = Math.max(1, Math.min(460, width - 16));
        panelHeight = Math.max(1, Math.min(280, height - 16));
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        int tabWidth = (panelWidth - 22) / 2;
        staffTab = addRenderableWidget(Button.builder(result(false).getHoverName(), b -> showRecipe(false))
                .bounds(left + 8, top + 32, tabWidth, 20).build());
        codexTab = addRenderableWidget(Button.builder(result(true).getHoverName(), b -> showRecipe(true))
                .bounds(left + 14 + tabWidth, top + 32, tabWidth, 20).build());
        backButton = addRenderableWidget(Button.builder(tr("back"), b -> onClose())
                .bounds(left + panelWidth - 76, top + panelHeight - 26, 68, 20).build());
        backButton.setTooltip(Tooltip.create(tr("back.help")));
        gridX = left + (panelWidth - 108) / 2;
        gridY = top + 62;
        outputX = gridX + 86;
        outputY = gridY + 16;
        updateControls();
        setInitialFocus(codexRecipe ? staffTab : codexTab);
    }

    private void showRecipe(boolean codex) {
        codexRecipe = codex;
        updateControls();
    }

    private void updateControls() {
        staffTab.active = codexRecipe;
        codexTab.active = !codexRecipe;
    }

    /** The standard recipe, in row-major crafting-grid order. Each call returns fresh stacks. */
    public static List<ItemStack> ingredients(boolean codex) {
        if (codex) return List.of(new ItemStack(Items.BOOK), new ItemStack(Items.BONE), new ItemStack(Items.LEATHER),
                new ItemStack(Items.INK_SAC), ItemStack.EMPTY, ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
        return List.of(ItemStack.EMPTY, new ItemStack(Items.BONE), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY);
    }

    public static ItemStack result(boolean codex) {
        return new ItemStack(codex ? ModItems.WOLF_CODEX.get() : ModItems.WOLF_STAFF.get());
    }

    private Component ingredientsText() { return tr(codexRecipe ? "codex.ingredients" : "staff.ingredients"); }
    private Component instructions() { return tr(codexRecipe ? "codex.instructions" : "staff.instructions"); }

    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean isInGameUi() { return true; }
    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public Component getNarrationMessage() {
        return title.copy().append(". ").append(result(codexRecipe).getHoverName()).append(". ")
                .append(ingredientsText()).append(". ").append(instructions()).append(". ").append(tr("gift"));
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        g.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        g.outline(left, top, panelWidth, panelHeight, BORDER);
        g.fill(left + 1, top + 1, left + panelWidth - 1, top + 3, GOLD);
        g.text(font, title, left + 10, top + 13, TEXT);
        List<ItemStack> items = ingredients(codexRecipe);
        for (int slot = 0; slot < items.size(); slot++) {
            int x = gridX + slot % 3 * CELL, y = gridY + slot / 3 * CELL;
            slot(g, items.get(slot), x, y, CELL, mouseX, mouseY, false);
        }
        int arrowX = gridX + 62, arrowY = gridY + 26;
        g.horizontalLine(arrowX, arrowX + 15, arrowY, GOLD);
        g.fill(arrowX + 11, arrowY - 3, arrowX + 13, arrowY + 4, GOLD);
        g.fill(arrowX + 13, arrowY - 2, arrowX + 15, arrowY + 3, GOLD);
        slot(g, result(codexRecipe), outputX, outputY, 22, mouseX, mouseY, true);
        int textX = left + 14, textWidth = Math.max(20, panelWidth - 28), y = top + 122;
        y = wrapped(g, ingredientsText(), textX, y, textWidth, TEXT) + 5;
        y = wrapped(g, instructions(), textX, y, textWidth, MUTED) + 8;
        wrapped(g, tr("gift"), textX, y, textWidth, GOLD);
        g.horizontalLine(left + 8, left + panelWidth - 9, top + panelHeight - 33, BORDER);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }

    private void slot(GuiGraphicsExtractor g, ItemStack item, int x, int y, int size,
            int mouseX, int mouseY, boolean output) {
        g.fill(x, y, x + size, y + size, INNER);
        g.outline(x, y, size, size, output ? GOLD : BORDER);
        if (item.isEmpty()) return;
        g.item(item, x + (size - 16) / 2, y + (size - 16) / 2);
        if (mouseX >= x && mouseX < x + size && mouseY >= y && mouseY < y + size)
            g.setTooltipForNextFrame(item.getHoverName(), mouseX, mouseY);
    }

    private int wrapped(GuiGraphicsExtractor g, Component text, int x, int y, int width, int color) {
        var lines = font.split(text, width);
        for (int i = 0; i < lines.size(); i++) g.text(font, lines.get(i), x, y + i * font.lineHeight, color);
        return y + lines.size() * font.lineHeight;
    }

    private static Component tr(String key) { return Component.translatable("screen.wolfism.codex.crafting." + key); }
}
