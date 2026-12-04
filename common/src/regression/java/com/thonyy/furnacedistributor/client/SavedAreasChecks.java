package com.thonyy.furnacedistributor.client;

import com.thonyy.furnacedistributor.logic.AreaBounds;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Saved areas and the linked chest without a game window: names, limits, scopes and file recovery. */
public final class SavedAreasChecks {
    private static int checks;

    public static int run() throws Exception {
        checks = 0;
        names();
        validation();
        lifecycle();
        keys();
        return checks;
    }

    private static void keys() {
        var keys = List.of(KeyBindings.DISTRIBUTE_KEY, KeyBindings.COLLECT_KEY, KeyBindings.CANCEL_KEY, KeyBindings.SETTINGS_KEY,
                KeyBindings.BULK_KEY, KeyBindings.LINK_CHEST_KEY, KeyBindings.SUPPLY_CHEST_KEY, KeyBindings.AREAS_KEY);
        var defaults = new java.util.HashSet<Integer>();
        for (var key : keys) {
            int code = key.getDefaultKey().getValue();
            check(code == com.mojang.blaze3d.platform.InputConstants.UNKNOWN.getValue() || defaults.add(code),
                    "default key of " + key.getName() + " is not shared with another mod action");
        }
        // R links chests and the B menu holds the rest; these shortcuts exist only for players who bind them.
        for (var optional : List.of(KeyBindings.LINK_CHEST_KEY, KeyBindings.SUPPLY_CHEST_KEY, KeyBindings.AREAS_KEY)) {
            check(optional.getDefaultKey().getValue() == com.mojang.blaze3d.platform.InputConstants.UNKNOWN.getValue(),
                    optional.getName() + " is unbound by default");
        }
    }

    private static void names() {
        check("Ores".equals(SavedAreas.cleanName("  Ores  ")), "names are trimmed");
        check(SavedAreas.cleanName("   ") == null && SavedAreas.cleanName(null) == null, "blank names rejected");
        check(SavedAreas.cleanName("x".repeat(SavedAreas.MAX_NAME_LENGTH)) != null
                && SavedAreas.cleanName("x".repeat(SavedAreas.MAX_NAME_LENGTH + 1)) == null, "name length limit");
        check(SavedAreas.cleanName("a\nb") == null, "control characters rejected");
    }

    private static SavedAreas.Area area(String name, int x) {
        return SavedAreas.Area.of(name, new BlockPos(x, 64, 0), new BlockPos(x + 3, 64, 0), null, 4);
    }

    private static void validation() {
        SavedAreas.Data data = new SavedAreas.Data();
        SavedAreas.Scope scope = new SavedAreas.Scope();
        scope.areas.add(area("Ores", 0));
        scope.areas.add(area("ores", 10));
        scope.areas.add(null);
        SavedAreas.Area broken = area("Broken", 20);
        broken.first = new int[]{1, 2};
        scope.areas.add(broken);
        SavedAreas.Area huge = SavedAreas.Area.of("Huge", new BlockPos(0, 0, 0), new BlockPos(1000, 300, 1000), null, 1);
        scope.areas.add(huge);
        SavedAreas.Area unnamed = area(null, 30);
        scope.areas.add(unnamed);
        SavedAreas.Area count = area("Count", 40);
        count.furnaces = 1_000_000;
        scope.areas.add(count);
        for (int i = 0; i < 40; i++) scope.areas.add(area("Extra " + i, 100 + i * 10));
        data.scopes.put("local:world|minecraft:overworld", scope);
        data.scopes.put("local:world|minecraft:the_nether", new SavedAreas.Scope());
        data.validate();
        List<SavedAreas.Area> areas = data.scopes.get("local:world|minecraft:overworld").areas;
        check(areas.get(0).name.equals("Ores") && areas.stream().filter(a -> a.name.equalsIgnoreCase("ores")).count() == 1,
                "case-insensitive duplicate names keep the first");
        check(areas.stream().noneMatch(a -> a.name.equals("Broken") || a.name.equals("Huge")), "malformed and oversized areas dropped");
        check(areas.size() == SavedAreas.MAX_AREAS, "area count capped");
        check(areas.get(1).name.equals("Count") && areas.get(1).furnaces == AreaBounds.MAX_FURNACES, "furnace count clamped");
        check(!data.scopes.containsKey("local:world|minecraft:the_nether"), "empty scopes removed");
        SavedAreas.Data empty = new SavedAreas.Data();
        empty.scopes = null;
        empty.validate();
        check(empty.scopes != null && empty.scopes.isEmpty(), "missing scope map recovered");
    }

    private static void lifecycle() throws ReflectiveOperationException {
        var dataField = SavedAreas.class.getDeclaredField("data");
        dataField.setAccessible(true);
        Object previous = dataField.get(null);
        dataField.set(null, new SavedAreas.Data());
        try {
            SavedAreas.enter("local:world|minecraft:overworld");
            check(!FurnaceSelectionHandler.hasConfirmedArea(), "a new scope starts without an area");
            check(SavedAreas.saveCurrent("Ores") == SavedAreas.SaveResult.NO_AREA, "nothing to save without an area");
            BlockPos chest = new BlockPos(2, 65, 0);
            FurnaceSelectionHandler.restore(SavedAreas.Area.of(null, new BlockPos(0, 64, 0), new BlockPos(3, 64, 0), chest, 4));
            check(SavedAreas.saveCurrent(" ") == SavedAreas.SaveResult.INVALID_NAME, "invalid name not saved");
            check(SavedAreas.saveCurrent("Ores") == SavedAreas.SaveResult.SAVED
                    && "Ores".equals(FurnaceSelectionHandler.getActiveName()), "saving names the current area");
            check(SavedAreas.list().get(0).chestPos().equals(chest), "saved area keeps the linked chest");

            FurnaceSelectionHandler.setLinkedChest(null);
            SavedAreas.currentChanged();
            check(SavedAreas.list().get(0).chestPos() == null, "unlinking updates the active named area");

            FurnaceSelectionHandler.restore(SavedAreas.Area.of(null, new BlockPos(10, 64, 0), new BlockPos(12, 64, 0), chest, 3));
            SavedAreas.currentChanged();
            check(SavedAreas.list().get(0).chestPos() == null, "an unnamed area never changes a saved one");
            check(SavedAreas.saveCurrent("food") == SavedAreas.SaveResult.SAVED && SavedAreas.list().size() == 2, "second area saved");
            check(SavedAreas.saveCurrent("FOOD") == SavedAreas.SaveResult.REPLACED && SavedAreas.list().size() == 2,
                    "same name, any case, replaces");

            SavedAreas.Area used = SavedAreas.use(0);
            check(used != null && "Ores".equals(FurnaceSelectionHandler.getActiveName())
                    && FurnaceSelectionHandler.getLastConfirmedFirstPos().equals(new BlockPos(0, 64, 0))
                    && FurnaceSelectionHandler.getLinkedChest() == null, "using an area restores bounds, name and chest");
            check(SavedAreas.use(5) == null && SavedAreas.use(-1) == null, "out-of-range use ignored");

            check(SavedAreas.rename(0, "FOOD") == SavedAreas.RenameResult.NAME_TAKEN, "rename cannot duplicate a name");
            check(SavedAreas.rename(0, "Iron") == SavedAreas.RenameResult.RENAMED
                    && "Iron".equals(FurnaceSelectionHandler.getActiveName()), "renaming the active area renames the current one");
            check(SavedAreas.rename(0, "iron") == SavedAreas.RenameResult.RENAMED, "an area may change its own case");

            check("iron".equals(SavedAreas.delete(0)) && FurnaceSelectionHandler.getActiveName() == null
                    && FurnaceSelectionHandler.hasConfirmedArea(), "deleting the active area keeps it as the current area");
            check(SavedAreas.list().size() == 1 && SavedAreas.delete(3) == null, "delete removes one entry only");

            List<String> names = new ArrayList<>();
            for (int i = SavedAreas.list().size(); i < SavedAreas.MAX_AREAS; i++) {
                names.add("Area " + i);
                SavedAreas.saveCurrent("Area " + i);
            }
            check(SavedAreas.list().size() == SavedAreas.MAX_AREAS, "fills up to the limit");
            check(SavedAreas.saveCurrent("One too many") == SavedAreas.SaveResult.FULL, "limit enforced");
            check(SavedAreas.saveCurrent(com.google.common.collect.Iterables.getLast(names)) == SavedAreas.SaveResult.REPLACED, "replacing still works when full");

            SavedAreas.enter("server:example.org|minecraft:overworld");
            check(!FurnaceSelectionHandler.hasConfirmedArea() && SavedAreas.list().isEmpty(), "scopes are separate per world/server");
            SavedAreas.enter("local:world|minecraft:overworld");
            check(FurnaceSelectionHandler.hasConfirmedArea() && SavedAreas.list().size() == SavedAreas.MAX_AREAS,
                    "returning restores the stored current area and list");
            FurnaceSelectionHandler.clearConfirmedArea();
            SavedAreas.currentChanged();
            SavedAreas.enter("local:world|minecraft:overworld");
            check(!FurnaceSelectionHandler.hasConfirmedArea() && SavedAreas.list().size() == SavedAreas.MAX_AREAS,
                    "clearing the current area keeps the named ones");
        } finally {
            SavedAreas.enter(null);
            dataField.set(null, previous);
            FurnaceSelectionHandler.resetSelection();
            FurnaceSelectionHandler.clearConfirmedArea();
        }
    }

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) throw new AssertionError(label);
    }

    private SavedAreasChecks() { }
}
