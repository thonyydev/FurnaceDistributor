package com.thonyy.furnacedistributor.logic;

import com.thonyy.furnacedistributor.feedback.PlayerFeedback;

import com.thonyy.furnacedistributor.config.ServerConfig;
import com.thonyy.furnacedistributor.furnace.FurnaceTarget;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;

import java.util.List;

public final class CollectionManager {

    public static void collect(
            ServerPlayer player,
            BlockPos pos1,
            BlockPos pos2
    ) {
        collect(player, pos1, pos2, null);
    }

    /** With a linked chest, outputs go there first; whatever does not fit goes to the player's inventory. */
    public static void collect(ServerPlayer player, BlockPos pos1, BlockPos pos2, BlockPos chestPos) {
        List<FurnaceTarget> furnaces =
                OperationGuard.find(player, pos1, pos2);

        if (furnaces == null) return;

        Container chest = null;
        if (chestPos != null) {
            chest = LinkedContainer.find(player, chestPos);
            if (chest == null) return;
        }

        if (furnaces.isEmpty()) {
            PlayerFeedback.actionBar(player, Component.translatable(
                                    "message.furnacedistributor.no_valid_furnaces"
                            )
                            .withStyle(ChatFormatting.RED));

            return;
        }

        int totalCollected = 0;
        int toChest = 0;
        int furnacesWithItems = 0;
        boolean hasRemainingItems = false;

        for (FurnaceTarget furnace : furnaces) {
            FurnaceTransfer.Collected result = FurnaceTransfer.collect(furnace, chest, player.getInventory());
            hasRemainingItems |= result.remaining();
            if (result.count() <= 0) continue;
            totalCollected += result.count();
            toChest += result.toContainer();
            furnacesWithItems++;
            if (ServerConfig.get().collectExperience) {
                // One ledger per furnace, shared by all processes; clear it only after a real extraction.
                furnace.access().awardExperience(furnace.entity(), player);
                furnace.entity().setChanged();
            }
        }

        if (chest != null) {
            chestFeedback(player, totalCollected, toChest, furnacesWithItems, hasRemainingItems);
        } else if (totalCollected == 0) {

            PlayerFeedback.actionBar(player, Component.translatable(
                                    hasRemainingItems
                                            ? "message.furnacedistributor.inventory_full"
                                            : "message.furnacedistributor.no_smelted_items"
                            )
                            .withStyle(ChatFormatting.YELLOW));

        } else {

            PlayerFeedback.actionBar(player, Component.translatable(
                                    hasRemainingItems ? "message.furnacedistributor.collected_items_partial"
                                            : "message.furnacedistributor.collected_items",
                                    totalCollected,
                                    furnacesWithItems
                            )
                            .withStyle(hasRemainingItems ? ChatFormatting.YELLOW : ChatFormatting.GREEN));
        }

        if (totalCollected > 0) player.inventoryMenu.broadcastChanges();
    }

    private static void chestFeedback(ServerPlayer player, int total, int toChest, int furnaces, boolean remaining) {
        if (total == 0) {
            PlayerFeedback.actionBar(player, Component.translatable(remaining
                    ? "message.furnacedistributor.chest_and_inventory_full"
                    : "message.furnacedistributor.no_smelted_items").withStyle(ChatFormatting.YELLOW));
            return;
        }
        // Count only what actually reached the chest; the inventory share is reported separately.
        MutableComponent feedback;
        if (toChest == 0) {
            feedback = Component.translatable("message.furnacedistributor.collected_items", total, furnaces)
                    .append(" · ").append(Component.translatable("message.furnacedistributor.chest_full"));
        } else {
            feedback = Component.translatable("message.furnacedistributor.collected_to_chest", toChest, furnaces);
            if (total > toChest) {
                feedback.append(" · ").append(Component.translatable("message.furnacedistributor.collected_overflow", total - toChest));
            }
        }
        if (remaining) feedback.append(" · ").append(Component.translatable("message.furnacedistributor.rest_in_furnaces"));
        PlayerFeedback.actionBar(player, feedback.withStyle(total > toChest || remaining ? ChatFormatting.YELLOW : ChatFormatting.GREEN));
    }

    private CollectionManager() {
    }
}
