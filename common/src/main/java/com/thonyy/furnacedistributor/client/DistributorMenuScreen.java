package com.thonyy.furnacedistributor.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;

/** The B menu: every action for the current area in one place, so only R, C, X and B need remembering. */
public final class DistributorMenuScreen extends Screen {
    private static final int ROW = 24;
    private final ClientLevel level;
    private final UiTransition entrance = new UiTransition();
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;

    public static void open(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        mc.gui.setScreen(new DistributorMenuScreen(mc.level));
    }

    private DistributorMenuScreen(ClientLevel level) {
        super(Component.translatable("menu.furnacedistributor.title"));
        this.level = level;
    }

    @Override protected void init() {
        // Wide enough for the longest label in the current language, so no button text is cut off.
        int unlinkWidth = label("menu.furnacedistributor.unlink") + 16;
        int needed = Math.max(label("menu.furnacedistributor.supply") + 16 + 4 + unlinkWidth,
                Math.max(Math.max(label("menu.furnacedistributor.bulk"), label("menu.furnacedistributor.collect_chest")),
                        Math.max(label("menu.furnacedistributor.collect"), Math.max(label("menu.furnacedistributor.areas"),
                                label("menu.furnacedistributor.settings")))) + 16);
        panelWidth = Math.min(Math.max(280, needed + 16), width - 16);
        panelHeight = 46 + 6 * ROW + 4;
        left = (width - panelWidth) / 2;
        top = Math.max(4, (height - panelHeight) / 2);
        int inner = panelWidth - 16;
        int y = top + 46;
        boolean area = FurnaceSelectionHandler.hasConfirmedArea() && !FurnaceSelectionHandler.isInSelectionMode();
        boolean chest = area && FurnaceSelectionHandler.getLinkedChest() != null;
        Tooltip needsArea = Tooltip.create(Component.translatable("areas.furnacedistributor.no_current",
                KeyBindings.DISTRIBUTE_KEY.getTranslatedKeyMessage()));

        Button bulk = addRenderableWidget(Button.builder(Component.translatable("menu.furnacedistributor.bulk"),
                button -> run(() -> BulkDistributionScreen.open(minecraft))).bounds(left + 8, y, inner, 20).build());
        bulk.active = area;
        if (!area) bulk.setTooltip(needsArea);
        y += ROW;

        Button supply = addRenderableWidget(Button.builder(Component.translatable("menu.furnacedistributor.supply"),
                button -> run(() -> ChestLink.supply(minecraft))).bounds(left + 8, y, inner - unlinkWidth - 4, 20).build());
        supply.active = chest;
        if (!chest) supply.setTooltip(area ? Tooltip.create(Component.translatable("menu.furnacedistributor.link_hint",
                KeyBindings.DISTRIBUTE_KEY.getTranslatedKeyMessage())) : needsArea);
        Button unlink = addRenderableWidget(Button.builder(Component.translatable("menu.furnacedistributor.unlink"),
                button -> run(() -> ChestLink.unlink(minecraft))).bounds(left + 8 + inner - unlinkWidth, y, unlinkWidth, 20).build());
        unlink.active = chest;
        y += ROW;

        Button collect = addRenderableWidget(Button.builder(Component.translatable(chest
                        ? "menu.furnacedistributor.collect_chest" : "menu.furnacedistributor.collect"),
                button -> run(Collector::collectCurrentArea)).bounds(left + 8, y, inner, 20).build());
        collect.active = area;
        if (!area) collect.setTooltip(needsArea);
        y += ROW;

        addRenderableWidget(Button.builder(Component.translatable("menu.furnacedistributor.areas"),
                button -> SavedAreasScreen.open(minecraft, this)).bounds(left + 8, y, inner, 20).build());
        y += ROW;
        addRenderableWidget(Button.builder(Component.translatable("menu.furnacedistributor.settings"),
                button -> minecraft.gui.setScreen(new DistributorSettingsScreen(this))).bounds(left + 8, y, inner, 20).build());
        y += ROW;
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(width / 2 - 50, y, 100, 20).build());
    }

    private int label(String key) {
        return font.width(Component.translatable(key));
    }

    /** Closes the menu first, so the action's own screen or action-bar feedback is what the player sees. */
    private void run(Runnable action) {
        minecraft.gui.setScreen(null);
        action.run();
    }

    private Component summary() {
        if (!FurnaceSelectionHandler.hasConfirmedArea()) {
            return Component.translatable("areas.furnacedistributor.no_current", KeyBindings.DISTRIBUTE_KEY.getTranslatedKeyMessage());
        }
        String active = FurnaceSelectionHandler.getActiveName();
        return Component.translatable("areas.furnacedistributor.current",
                active == null ? Component.translatable("areas.furnacedistributor.unsaved") : Component.literal(active),
                FurnaceSelectionHandler.getConfirmedFurnaceCount(),
                Component.translatable(FurnaceSelectionHandler.getLinkedChest() == null
                        ? "areas.furnacedistributor.no_chest" : "areas.furnacedistributor.chest"));
    }

    @Override public void tick() {
        if (minecraft.level != level || minecraft.player == null || !minecraft.player.isAlive()) onClose();
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        float alpha = entrance.update(1, Util.getMillis(), ClientConfig.get().enableUiAnimations ? 180 : 0, true);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, ARGB.multiplyAlpha(0xE0202020, alpha));
        graphics.fill(left, top, left + 2, top + panelHeight, ARGB.multiplyAlpha(0xFF55FFFF, alpha));
        graphics.centeredText(font, title, width / 2, top + 8, 0xFFFFFFFF);
        graphics.textWithWordWrap(font, summary(), left + 8, top + 22, panelWidth - 16, 0xFFDDDDDD);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }
}
