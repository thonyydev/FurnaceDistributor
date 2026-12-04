package com.thonyy.furnacedistributor.logic;

import com.thonyy.furnacedistributor.config.ServerConfig;
import com.thonyy.furnacedistributor.furnace.FurnaceAccessRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/** Server-side validation of a player's linked chest; null means rejected, with feedback already sent. */
public final class LinkedContainer {

    public static Container find(ServerPlayer player, BlockPos pos) {
        if (!ServerConfig.get().enableLinkedChests) {
            OperationGuard.error(player, "chest_disabled");
            return null;
        }
        ServerLevel level = player.serverLevel();
        if (!loaded(level, pos)) {
            OperationGuard.error(player, "chest_unavailable");
            return null;
        }
        int maxDistance = ServerConfig.get().maxDistance;
        if (!FurnaceArea.bounds(pos, pos).isWithinDistance(player.getX(), player.getY(), player.getZ(), maxDistance)) {
            OperationGuard.error(player, "chest_too_far", maxDistance);
            return null;
        }
        BlockState state = level.getBlockState(pos);
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity == null || FurnaceAccessRegistry.find(entity) != null) {
            OperationGuard.error(player, "chest_unavailable");
            return null;
        }
        Container container;
        if (state.getBlock() instanceof ChestBlock chest) {
            // A double chest is one inventory: both halves must be loaded, accessible and unlocked.
            if (state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
                if (!loaded(level, other)) {
                    OperationGuard.error(player, "chest_unavailable");
                    return null;
                }
                if (!accessible(player, level, other)) return null;
            }
            container = ChestBlock.getContainer(chest, state, level, pos, true);
        } else {
            container = entity instanceof Container direct ? direct : null;
        }
        if (container == null) {
            OperationGuard.error(player, "chest_unavailable");
            return null;
        }
        if (!accessible(player, level, pos)) return null;
        return container;
    }

    private static boolean loaded(ServerLevel level, BlockPos pos) {
        return level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }

    private static boolean accessible(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!level.mayInteract(player, pos)) {
            OperationGuard.error(player, "area_protected");
            return false;
        }
        // canOpen sends vanilla's own "locked" feedback when the key is missing.
        return !(level.getBlockEntity(pos) instanceof BaseContainerBlockEntity base) || base.canOpen(player);
    }

    private LinkedContainer() { }
}
