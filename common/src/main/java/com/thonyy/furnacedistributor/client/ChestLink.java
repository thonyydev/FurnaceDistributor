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

    public static void toggle(Minecraft mc) {
        if (!FurnaceSelectionHandler.hasConfirmedArea() || FurnaceSelectionHandler.isInSelectionMode()) {
            actionBar(mc, Component.translatable("message.furnacedistributor.chest_needs_area"), ChatFormatting.YELLOW);
            return;
        }
        BlockPos target = FurnaceSelectionHandler.getLookingAtPos(mc);
        if (target == null || SelectionPreview.isSupportedFurnace(mc, target)
                || !(mc.level.getBlockEntity(target) instanceof Container)) {
            actionBar(mc, Component.translatable("message.furnacedistributor.chest_look_at"), ChatFormatting.RED);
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
                KeyBindings.COLLECT_KEY.getTranslatedKeyMessage(), mc.options.keyShift.getTranslatedKeyMessage(),
                KeyBindings.BULK_KEY.getTranslatedKeyMessage()), ChatFormatting.GREEN);
    }

    public static void supply(Minecraft mc) {
        if (!FurnaceSelectionHandler.hasConfirmedArea() || FurnaceSelectionHandler.isInSelectionMode()) {
            actionBar(mc, Component.translatable("message.furnacedistributor.no_saved_area"), ChatFormatting.YELLOW);
            return;
        }
        BlockPos chest = FurnaceSelectionHandler.getLinkedChest();
        if (chest == null) {
            actionBar(mc, Component.translatable("message.furnacedistributor.no_linked_chest",
                    KeyBindings.LINK_CHEST_KEY.getTranslatedKeyMessage()), ChatFormatting.YELLOW);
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
