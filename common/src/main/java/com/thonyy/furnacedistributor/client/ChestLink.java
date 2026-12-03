package com.thonyy.furnacedistributor.client;

import com.thonyy.furnacedistributor.feedback.PlayerFeedback;
import com.thonyy.furnacedistributor.network.ChestSupplyPacket;
import com.thonyy.furnacedistributor.network.ModNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/** Client side of the linked chest: link/unlink with the crosshair, and request filling from it. */
public final class ChestLink {

    /** Optional link key: same as pressing R while looking at a chest. */
    public static void toggle(Minecraft mc) {
        BlockPos target = FurnaceSelectionHandler.getLookingAtPos(mc);
        if (!isLinkable(mc, target)) {
            actionBar(mc, Component.translatable("message.furnacedistributor.chest_look_at"), ChatFormatting.RED);
            return;
        }
        toggleAt(mc, target);
    }

    /** A container block that is not a supported furnace: chests, barrels, shulker boxes, hoppers... */
    public static boolean isLinkable(Minecraft mc, BlockPos pos) {
        return mc.level != null && pos != null && !SelectionPreview.isSupportedFurnace(mc, pos)
                && mc.level.getBlockEntity(pos) instanceof Container;
    }

    static boolean isLinked(Minecraft mc, BlockPos pos) {
        return pos != null && sameContainer(mc, pos, FurnaceSelectionHandler.getLinkedChest());
    }

    static void toggleAt(Minecraft mc, BlockPos target) {
        if (!FurnaceSelectionHandler.hasConfirmedArea() || FurnaceSelectionHandler.isInSelectionMode()) {
            actionBar(mc, Component.translatable("message.furnacedistributor.chest_needs_area"), ChatFormatting.YELLOW);
            return;
        }
        if (sameContainer(mc, target, FurnaceSelectionHandler.getLinkedChest())) {
            FurnaceSelectionHandler.setLinkedChest(null);
            SavedAreas.currentChanged();
            actionBar(mc, Component.translatable("message.furnacedistributor.chest_unlinked"), ChatFormatting.YELLOW);
            return;
        }
        FurnaceSelectionHandler.setLinkedChest(target);
        SavedAreas.currentChanged();
        FurnaceSelectionHandler.showConfirmedArea();
        actionBar(mc, Component.translatable("message.furnacedistributor.chest_linked",
                KeyBindings.COLLECT_KEY.getTranslatedKeyMessage(),
                KeyBindings.BULK_KEY.getTranslatedKeyMessage()), ChatFormatting.GREEN);
    }

    static void unlink(Minecraft mc) {
        if (FurnaceSelectionHandler.getLinkedChest() == null) return;
        FurnaceSelectionHandler.setLinkedChest(null);
        SavedAreas.currentChanged();
        actionBar(mc, Component.translatable("message.furnacedistributor.chest_unlinked"), ChatFormatting.YELLOW);
    }

    public static void supply(Minecraft mc) {
        if (!FurnaceSelectionHandler.hasConfirmedArea() || FurnaceSelectionHandler.isInSelectionMode()) {
            actionBar(mc, Component.translatable("message.furnacedistributor.no_saved_area"), ChatFormatting.YELLOW);
            return;
        }
        BlockPos chest = FurnaceSelectionHandler.getLinkedChest();
        if (chest == null) {
            actionBar(mc, Component.translatable("message.furnacedistributor.no_linked_chest",
                    KeyBindings.DISTRIBUTE_KEY.getTranslatedKeyMessage()), ChatFormatting.YELLOW);
            return;
        }
        FurnaceSelectionHandler.showConfirmedArea();
        ModNetworking.sendChestSupply(new ChestSupplyPacket(FurnaceSelectionHandler.getLastConfirmedFirstPos(),
                FurnaceSelectionHandler.getLastConfirmedSecondPos(), chest, mc.level.dimension().identifier()));
    }

    /** Both halves of a double chest count as the same linked container. */
    static boolean sameContainer(Minecraft mc, BlockPos target, BlockPos linked) {
        if (linked == null) return false;
        if (target.equals(linked)) return true;
        BlockState state = mc.level.getBlockState(target);
        return state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
                && target.relative(ChestBlock.getConnectedDirection(state)).equals(linked);
    }

    private static void actionBar(Minecraft mc, Component message, ChatFormatting color) {
        PlayerFeedback.actionBar(mc.player, message.copy().withStyle(color));
    }

    private ChestLink() { }
}
