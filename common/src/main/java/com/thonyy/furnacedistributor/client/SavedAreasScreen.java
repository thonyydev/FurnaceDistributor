package com.thonyy.furnacedistributor.client;

import net.minecraft.util.Mth;
import com.thonyy.furnacedistributor.feedback.PlayerFeedback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;

import java.util.List;

/** Lists this world's named areas; only local client state changes here, nothing is sent to the server. */
public final class SavedAreasScreen extends Screen {
    private static final int ROWS = 4;
    private final ClientLevel level;
    private final UiTransition entrance = new UiTransition();
    private final Button[] rows = new Button[ROWS];
    private List<SavedAreas.Area> areas = List.of();
    private int selected = -1;
    private int page;
    private boolean deleteArmed;
    private Component status = Component.empty();
    private int statusColor = 0xFFAAAAAA;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private EditBox name;
    private Button save;
    private Button previous;
    private Button next;
    private Button use;
    private Button rename;
    private Button delete;

    private final Screen parent;

    /** {@code parent} is the screen Done returns to (the menu), or null to return to the game. */
    public static void open(Minecraft mc, Screen parent) {
        if (mc.level == null || SavedAreas.scopeKey(mc) == null) return;
        mc.setScreen(new SavedAreasScreen(mc.level, parent));
    }

    private SavedAreasScreen(ClientLevel level, Screen parent) {
        super(Component.translatable("areas.furnacedistributor.title"));
        this.level = level;
        this.parent = parent;
    }

    @Override public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override protected void init() {
        areas = SavedAreas.list();
        panelWidth = Math.min(300, width - 16);
        panelHeight = 248;
        left = (width - panelWidth) / 2;
        top = Math.max(4, (height - panelHeight) / 2);
        int inner = panelWidth - 16;
        String previousName = name == null ? null : name.getValue();
        name = addRenderableWidget(new EditBox(font, left + 8, top + 46, inner - 84, 20,
                Component.translatable("areas.furnacedistributor.name_hint")));
        name.setMaxLength(SavedAreas.MAX_NAME_LENGTH);
        name.setHint(Component.translatable("areas.furnacedistributor.name_hint"));
        name.setValue(previousName != null ? previousName : defaultName());
        name.setResponder(value -> refresh());
        save = addRenderableWidget(Button.builder(Component.translatable("areas.furnacedistributor.save"), button -> save())
                .bounds(left + 8 + inner - 80, top + 46, 80, 20).build());
        for (int row = 0; row < ROWS; row++) {
            int index = row;
            rows[row] = addRenderableWidget(Button.builder(Component.empty(), button -> select(page * ROWS + index))
                    .bounds(left + 8, top + 72 + row * 22, inner, 20).build());
        }
        previous = addRenderableWidget(Button.builder(Component.literal("<"), button -> turn(-1))
                .bounds(left + 8, top + 162, 20, 20).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), button -> turn(1))
                .bounds(left + 8 + inner - 20, top + 162, 20, 20).build());
        int third = (inner - 8) / 3;
        use = addRenderableWidget(Button.builder(Component.translatable("areas.furnacedistributor.use"), button -> use())
                .bounds(left + 8, top + 186, third, 20).build());
        rename = addRenderableWidget(Button.builder(Component.translatable("areas.furnacedistributor.rename"), button -> rename())
                .bounds(left + 12 + third, top + 186, third, 20).build());
        delete = addRenderableWidget(Button.builder(Component.translatable("areas.furnacedistributor.delete"), button -> delete())
                .bounds(left + 16 + 2 * third, top + 186, inner - 8 - 2 * third, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(width / 2 - 50, top + 210, 100, 20).build());
        refresh();
    }

    private String defaultName() {
        String active = FurnaceSelectionHandler.getActiveName();
        if (active != null) return active;
        // Suggest an unused name so pressing Save never silently replaces an existing area.
        for (int number = areas.size() + 1; ; number++) {
            String candidate = Component.translatable("areas.furnacedistributor.default_name", number).getString();
            if (areas.stream().noneMatch(area -> area.name.equalsIgnoreCase(candidate))) return candidate;
        }
    }

    private void save() {
        String value = name.getValue();
        switch (SavedAreas.saveCurrent(value)) {
            case SAVED -> status(Component.translatable("areas.furnacedistributor.saved", value.strip()), 0xFF55FF55);
            case REPLACED -> status(Component.translatable("areas.furnacedistributor.replaced", value.strip()), 0xFF55FF55);
            case INVALID_NAME -> status(Component.translatable("areas.furnacedistributor.invalid_name",
                    SavedAreas.MAX_NAME_LENGTH), 0xFFFF5555);
            case FULL -> status(Component.translatable("areas.furnacedistributor.full", SavedAreas.MAX_AREAS), 0xFFFF5555);
            case NO_AREA -> status(noCurrentArea(), 0xFFFF5555);
        }
        reload();
    }

    private void use() {
        SavedAreas.Area area = SavedAreas.use(selected);
        if (area == null) return;
        minecraft.setScreen(null);
        FurnaceSelectionHandler.showConfirmedArea();
        PlayerFeedback.actionBar(minecraft.player, Component.translatable("message.furnacedistributor.area_activated",
                area.name, area.furnaces).withStyle(ChatFormatting.GREEN));
    }

    private void rename() {
        String value = name.getValue();
        switch (SavedAreas.rename(selected, value)) {
            case RENAMED -> status(Component.translatable("areas.furnacedistributor.renamed", value.strip()), 0xFF55FF55);
            case INVALID_NAME -> status(Component.translatable("areas.furnacedistributor.invalid_name",
                    SavedAreas.MAX_NAME_LENGTH), 0xFFFF5555);
            case NAME_TAKEN -> status(Component.translatable("areas.furnacedistributor.name_taken", value.strip()), 0xFFFF5555);
            case MISSING -> { }
        }
        reload();
    }

    private void delete() {
        if (!deleteArmed) {
            deleteArmed = true;
            refresh();
            return;
        }
        String removed = SavedAreas.delete(selected);
        if (removed != null) status(Component.translatable("areas.furnacedistributor.deleted", removed), 0xFFFFAA00);
        selected = -1;
        reload();
    }

    private void select(int index) {
        selected = index == selected ? -1 : index;
        deleteArmed = false;
        if (selected >= 0) name.setValue(areas.get(selected).name);
        refresh();
    }

    private void turn(int direction) {
        page = Mth.clamp(page + direction, 0, pages() - 1);
        refresh();
    }

    private void reload() {
        areas = SavedAreas.list();
        if (selected >= areas.size()) selected = -1;
        deleteArmed = false;
        page = Mth.clamp(page, 0, pages() - 1);
        refresh();
    }

    private int pages() {
        return Math.max(1, (areas.size() + ROWS - 1) / ROWS);
    }

    private void status(Component message, int color) {
        status = message;
        statusColor = color;
    }

    private void refresh() {
        for (int row = 0; row < ROWS; row++) {
            int index = page * ROWS + row;
            Button button = rows[row];
            button.visible = index < areas.size();
            if (!button.visible) continue;
            SavedAreas.Area area = areas.get(index);
            Component label = Component.translatable(area.chest == null ? "areas.furnacedistributor.row"
                    : "areas.furnacedistributor.row_chest", area.name, area.furnaces);
            button.setMessage(index == selected ? Component.literal("> ").append(label).append(" <") : label);
        }
        previous.active = page > 0;
        next.active = page < pages() - 1;
        previous.visible = next.visible = pages() > 1;
        boolean chosen = selected >= 0 && selected < areas.size();
        save.active = FurnaceSelectionHandler.hasConfirmedArea() && SavedAreas.cleanName(name.getValue()) != null;
        use.active = chosen;
        rename.active = chosen && SavedAreas.cleanName(name.getValue()) != null;
        delete.active = chosen;
        delete.setMessage(Component.translatable(deleteArmed ? "areas.furnacedistributor.confirm_delete"
                : "areas.furnacedistributor.delete"));
    }

    private Component noCurrentArea() {
        return Component.translatable("areas.furnacedistributor.no_current", KeyBindings.DISTRIBUTE_KEY.getTranslatedKeyMessage());
    }

    private Component currentSummary() {
        if (!FurnaceSelectionHandler.hasConfirmedArea()) return noCurrentArea();
        String active = FurnaceSelectionHandler.getActiveName();
        return Component.translatable("areas.furnacedistributor.current",
                active == null ? Component.translatable("areas.furnacedistributor.unsaved") : Component.literal(active),
                FurnaceSelectionHandler.getConfirmedFurnaceCount(),
                Component.translatable(FurnaceSelectionHandler.getLinkedChest() == null
                        ? "areas.furnacedistributor.no_chest" : "areas.furnacedistributor.chest"));
    }

    @Override public void tick() {
        // A world or dimension change means this list no longer applies.
        if (minecraft.level != level || minecraft.player == null || !minecraft.player.isAlive()) minecraft.setScreen(null);
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        float alpha = entrance.update(1, Util.getMillis(), ClientConfig.get().enableUiAnimations ? 180 : 0, true);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, ARGB.multiplyAlpha(0xE0202020, alpha));
        graphics.fill(left, top, left + 2, top + panelHeight, ARGB.multiplyAlpha(0xFFFFAA00, alpha));
        graphics.centeredText(font, title, width / 2, top + 8, 0xFFFFFFFF);
        graphics.textWithWordWrap(font, currentSummary(), left + 8, top + 22, panelWidth - 16, 0xFFDDDDDD);
        if (areas.isEmpty()) {
            graphics.textWithWordWrap(font, Component.translatable("areas.furnacedistributor.empty"),
                    left + 8, top + 76, panelWidth - 16, 0xFFAAAAAA);
        }
        if (pages() > 1) {
            graphics.centeredText(font, Component.translatable("areas.furnacedistributor.page", page + 1, pages()),
                    width / 2, top + 168, 0xFFAAAAAA);
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (!status.getString().isEmpty()) graphics.centeredText(font, status, width / 2, top + 236, statusColor);
    }
}
