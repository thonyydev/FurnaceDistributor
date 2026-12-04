package com.thonyy.furnacedistributor.client;

import net.minecraft.util.Mth;
import com.thonyy.furnacedistributor.config.ConfigFile;
import com.thonyy.furnacedistributor.feedback.PlayerFeedback;
import com.thonyy.furnacedistributor.logic.AreaBounds;
import com.thonyy.furnacedistributor.logic.FurnaceArea;
import dev.architectury.platform.Platform;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelResource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Named furnace areas and the current area, kept on this computer per world/server and dimension.
 * Positions are client intent only; the server validates every operation again.
 */
public final class SavedAreas {
    public static final int MAX_AREAS = 32;
    public static final int MAX_NAME_LENGTH = 32;

    public enum SaveResult { SAVED, REPLACED, NO_AREA, INVALID_NAME, FULL }
    public enum RenameResult { RENAMED, INVALID_NAME, NAME_TAKEN, MISSING }

    public static final class Area {
        /** Null for the current area while it is not saved under a name. */
        public String name;
        public int[] first;
        public int[] second;
        /** Null when no chest is linked. */
        public int[] chest;
        public int furnaces;

        public static Area of(String name, BlockPos first, BlockPos second, BlockPos chest, int furnaces) {
            Area area = new Area();
            area.name = name;
            area.first = coordinates(first);
            area.second = coordinates(second);
            area.chest = chest == null ? null : coordinates(chest);
            area.furnaces = furnaces;
            return area;
        }

        public BlockPos firstPos() { return position(first); }
        public BlockPos secondPos() { return position(second); }
        public BlockPos chestPos() { return chest == null ? null : position(chest); }

        Area copy() {
            return of(name, firstPos(), secondPos(), chestPos(), furnaces);
        }

        boolean valid() {
            if (first == null || first.length != 3 || second == null || second.length != 3
                    || chest != null && chest.length != 3) return false;
            if (name != null && cleanName(name) == null) return false;
            return FurnaceArea.bounds(firstPos(), secondPos()).isWithinVolumeLimit();
        }

        boolean sameBounds(Area other) {
            return java.util.Arrays.equals(first, other.first) && java.util.Arrays.equals(second, other.second);
        }
    }

    public static final class Scope {
        public List<Area> areas = new ArrayList<>();
        public Area current;
    }

    public static final class Data {
        public Map<String, Scope> scopes = new LinkedHashMap<>();

        /** Drops malformed entries instead of rejecting the whole file. */
        public void validate() {
            if (scopes == null) scopes = new LinkedHashMap<>();
            scopes.entrySet().removeIf(entry -> entry.getKey() == null || entry.getValue() == null);
            for (Scope scope : scopes.values()) {
                if (scope.areas == null) scope.areas = new ArrayList<>();
                scope.areas.removeIf(area -> area == null || area.name == null || !area.valid());
                List<String> seen = new ArrayList<>();
                scope.areas.removeIf(area -> {
                    area.name = cleanName(area.name);
                    String key = area.name.toLowerCase(Locale.ROOT);
                    if (seen.contains(key)) return true;
                    seen.add(key);
                    return false;
                });
                while (scope.areas.size() > MAX_AREAS) scope.areas.remove(scope.areas.size() - 1);
                for (Area area : scope.areas) area.furnaces = Mth.clamp(area.furnaces, 0, AreaBounds.MAX_FURNACES);
                if (scope.current != null && !scope.current.valid()) scope.current = null;
                if (scope.current != null) {
                    scope.current.furnaces = Mth.clamp(scope.current.furnaces, 0, AreaBounds.MAX_FURNACES);
                    if (scope.current.name != null) scope.current.name = cleanName(scope.current.name);
                }
            }
            scopes.values().removeIf(scope -> scope.areas.isEmpty() && scope.current == null);
        }
    }

    private static Data data = new Data();
    private static ConfigFile<Data> file;
    private static String scope;
    private static boolean saveFailureReported;

    public static void load() {
        file = new ConfigFile<>(Platform.getConfigFolder().resolve("furnacedistributor-areas.json"),
                Data.class, Data::validate);
        data = file.load(Data::new);
    }

    /** Identifies the world (local save folder or server address) and dimension, or null outside a world. */
    static String scopeKey(Minecraft mc) {
        if (mc.level == null) return null;
        String world;
        var server = mc.getSingleplayerServer();
        if (server != null) {
            var folder = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
            world = "local:" + (folder == null ? "world" : folder);
        } else {
            var current = mc.getCurrentServer();
            world = "server:" + (current == null || current.ip == null ? "unknown" : current.ip.toLowerCase(Locale.ROOT));
        }
        return world + "|" + mc.level.dimension().location();
    }

    /** Switches to another world/dimension: the current area becomes that scope's stored one. */
    static void enter(String key) {
        scope = key;
        FurnaceSelectionHandler.clearConfirmedArea();
        Scope stored = key == null ? null : data.scopes.get(key);
        if (stored != null && stored.current != null) FurnaceSelectionHandler.restore(stored.current.copy());
    }

    /** Stores the current area; a named area keeps its linked chest in step while its bounds are unchanged. */
    static void currentChanged() {
        if (scope == null) return;
        Scope target = scope(true);
        target.current = FurnaceSelectionHandler.currentArea();
        if (target.current != null && target.current.name != null) {
            Area named = find(target, target.current.name);
            if (named != null && named.sameBounds(target.current)) {
                named.chest = target.current.chest == null ? null : target.current.chest.clone();
                named.furnaces = target.current.furnaces;
            }
        }
        persist();
    }

    static List<Area> list() {
        Scope stored = scope(false);
        List<Area> copies = new ArrayList<>();
        if (stored != null) for (Area area : stored.areas) copies.add(area.copy());
        return copies;
    }

    static SaveResult saveCurrent(String requestedName) {
        String name = cleanName(requestedName);
        if (name == null) return SaveResult.INVALID_NAME;
        Area current = FurnaceSelectionHandler.currentArea();
        if (scope == null || current == null) return SaveResult.NO_AREA;
        Scope target = scope(true);
        Area existing = find(target, name);
        if (existing == null && target.areas.size() >= MAX_AREAS) return SaveResult.FULL;
        current.name = name;
        if (existing != null) target.areas.set(target.areas.indexOf(existing), current);
        else target.areas.add(current);
        FurnaceSelectionHandler.setActiveName(name);
        currentChanged();
        return existing == null ? SaveResult.SAVED : SaveResult.REPLACED;
    }

    static Area use(int index) {
        Scope stored = scope(false);
        if (stored == null || index < 0 || index >= stored.areas.size()) return null;
        Area area = stored.areas.get(index).copy();
        FurnaceSelectionHandler.resetSelection();
        FurnaceSelectionHandler.restore(area);
        currentChanged();
        return area;
    }

    static RenameResult rename(int index, String requestedName) {
        Scope stored = scope(false);
        if (stored == null || index < 0 || index >= stored.areas.size()) return RenameResult.MISSING;
        String name = cleanName(requestedName);
        if (name == null) return RenameResult.INVALID_NAME;
        Area area = stored.areas.get(index);
        Area other = find(stored, name);
        if (other != null && other != area) return RenameResult.NAME_TAKEN;
        if (area.name.equals(FurnaceSelectionHandler.getActiveName())) FurnaceSelectionHandler.setActiveName(name);
        area.name = name;
        currentChanged();
        return RenameResult.RENAMED;
    }

    /** Deleting the active area keeps it as the (unnamed) current area. */
    static String delete(int index) {
        Scope stored = scope(false);
        if (stored == null || index < 0 || index >= stored.areas.size()) return null;
        Area removed = stored.areas.remove(index);
        if (removed.name.equals(FurnaceSelectionHandler.getActiveName())) FurnaceSelectionHandler.setActiveName(null);
        currentChanged();
        return removed.name;
    }

    static String cleanName(String name) {
        if (name == null) return null;
        String trimmed = name.strip();
        if (trimmed.isEmpty() || trimmed.length() > MAX_NAME_LENGTH) return null;
        for (int i = 0; i < trimmed.length(); i++) if (Character.isISOControl(trimmed.charAt(i))) return null;
        return trimmed;
    }

    private static Area find(Scope stored, String name) {
        for (Area area : stored.areas) if (area.name.equalsIgnoreCase(name)) return area;
        return null;
    }

    private static Scope scope(boolean create) {
        if (scope == null) return null;
        return create ? data.scopes.computeIfAbsent(scope, key -> new Scope()) : data.scopes.get(scope);
    }

    private static void persist() {
        data.validate();
        if (file == null || file.save(data)) {
            saveFailureReported = false;
            return;
        }
        var player = Minecraft.getInstance().player;
        if (!saveFailureReported && player != null) {
            saveFailureReported = true;
            PlayerFeedback.important(player, Component.translatable("message.furnacedistributor.areas_save_failed")
                    .withStyle(ChatFormatting.RED));
        }
    }

    private static int[] coordinates(BlockPos pos) {
        return new int[]{pos.getX(), pos.getY(), pos.getZ()};
    }

    private static BlockPos position(int[] coordinates) {
        return new BlockPos(coordinates[0], coordinates[1], coordinates[2]);
    }

    private SavedAreas() { }
}
