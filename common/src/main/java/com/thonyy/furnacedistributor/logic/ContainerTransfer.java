package com.thonyy.furnacedistributor.logic;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** Moves items into a block container; writes copies through setItem so wrapped containers stay in sync. */
public final class ContainerTransfer {

    /** Shrinks {@code remaining} by the amount actually placed: existing stacks first, then empty slots. */
    public static int insert(Container container, ItemStack remaining) {
        int original = remaining.getCount();
        int size = container.getContainerSize();
        for (int slot = 0; slot < size && !remaining.isEmpty(); slot++) {
            ItemStack existing = container.getItem(slot);
            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, remaining)
                    || !container.canPlaceItem(slot, remaining)) continue;
            int limit = Math.min(existing.getMaxStackSize(), container.getMaxStackSize(existing));
            int moved = Math.min(remaining.getCount(), limit - existing.getCount());
            if (moved <= 0) continue;
            container.setItem(slot, existing.copyWithCount(existing.getCount() + moved));
            remaining.shrink(moved);
        }
        for (int slot = 0; slot < size && !remaining.isEmpty(); slot++) {
            if (!container.getItem(slot).isEmpty() || !container.canPlaceItem(slot, remaining)) continue;
            int moved = Math.min(remaining.getCount(),
                    Math.min(remaining.getMaxStackSize(), container.getMaxStackSize(remaining)));
            if (moved <= 0) continue;
            container.setItem(slot, remaining.copyWithCount(moved));
            remaining.shrink(moved);
        }
        int moved = original - remaining.getCount();
        if (moved > 0) container.setChanged();
        return moved;
    }

    private ContainerTransfer() { }
}
