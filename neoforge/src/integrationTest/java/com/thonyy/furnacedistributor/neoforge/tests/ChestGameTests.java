package com.thonyy.furnacedistributor.neoforge.tests;

import com.thonyy.furnacedistributor.config.ServerConfig;
import com.thonyy.furnacedistributor.logic.CollectionManager;
import com.thonyy.furnacedistributor.logic.DistributionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;

import static com.thonyy.furnacedistributor.neoforge.tests.VanillaGameTests.*;

/** Linked chest on a real server: collection into it, filling from it, double chests and every rejection. */
public final class ChestGameTests {
    static final BlockPos CHEST = FIRST.offset(0, 0, 2);

    static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Blocks.CHEST);
        return helper.getBlockEntity(pos, ChestBlockEntity.class);
    }

    static String key(ServerPlayer player) {
        return ((TranslatableContents) lastFeedback(player).getContents()).getKey();
    }

    static void collectToChest(GameTestHelper helper, ServerPlayer player, int furnaces, BlockPos chest) {
        CollectionManager.collect(player, absolute(helper, 0), absolute(helper, furnaces - 1), helper.absolutePos(chest));
    }

    static void supply(GameTestHelper helper, ServerPlayer player, int furnaces, BlockPos chest) {
        DistributionManager.supplyFromContainer(player, absolute(helper, 0), absolute(helper, furnaces - 1),
                helper.absolutePos(chest), player.level().dimension().identifier());
    }

    static void lockContainer(GameTestHelper helper, BaseContainerBlockEntity container) {
        var predicate = net.minecraft.advancements.predicates.ItemPredicate.Builder.item()
                .of(helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ITEM), Items.TRIPWIRE_HOOK).build();
        container.applyComponents(net.minecraft.core.component.DataComponentMap.EMPTY,
                net.minecraft.core.component.DataComponentPatch.builder().set(DataComponents.LOCK, new net.minecraft.world.LockCode(predicate)).build());
    }

    public static void collectIntoChestOverflowAndFull(GameTestHelper helper) {
        var first = furnace(helper, 0, Blocks.FURNACE);
        var second = furnace(helper, 1, Blocks.SMOKER);
        first.setItem(2, new ItemStack(Items.IRON_INGOT, 10));
        second.setItem(2, new ItemStack(Items.COOKED_BEEF, 5));
        var chest = chest(helper, CHEST);
        chest.setItem(0, new ItemStack(Items.IRON_INGOT, 60));
        ServerPlayer player = player(helper, ItemStack.EMPTY);
        collectToChest(helper, player, 2, CHEST);
        helper.assertTrue(first.getItem(2).isEmpty() && second.getItem(2).isEmpty(), "outputs collected");
        helper.assertTrue(chest.getItem(0).getCount() == 64 && chest.getItem(1).is(Items.IRON_INGOT) && chest.getItem(1).getCount() == 6
                && chest.getItem(2).is(Items.COOKED_BEEF) && chest.getItem(2).getCount() == 5, "chest stacks merged, then filled");
        helper.assertTrue(player.getInventory().getNonEquipmentItems().stream().allMatch(ItemStack::isEmpty), "nothing went to the player");
        var text = (TranslatableContents) lastFeedback(player).getContents();
        helper.assertTrue(text.getKey().equals("message.furnacedistributor.collected_to_chest")
                && java.util.Arrays.equals(text.getArgs(), new Object[]{15, 2}), "chest feedback counts items and furnaces");

        // Chest full: outputs overflow into the player's inventory.
        for (int slot = 0; slot < chest.getContainerSize(); slot++) chest.setItem(slot, new ItemStack(Items.STONE, 64));
        first.setItem(2, new ItemStack(Items.IRON_INGOT, 7));
        collectToChest(helper, player, 1, CHEST);
        helper.assertTrue(first.getItem(2).isEmpty() && player.getInventory().getNonEquipmentItems().get(0).getCount() == 7,
                "overflow goes to the inventory");
        helper.assertTrue(key(player).equals("message.furnacedistributor.collected_items")
                && lastFeedback(player).getSiblings().stream().anyMatch(part -> part.getContents() instanceof TranslatableContents t
                && t.getKey().equals("message.furnacedistributor.chest_full")), "a full chest is reported");

        // Partly full: the chest count and the inventory share are reported separately.
        chest.setItem(4, new ItemStack(Items.IRON_INGOT, 60));
        first.setItem(2, new ItemStack(Items.IRON_INGOT, 9));
        collectToChest(helper, player, 1, CHEST);
        var split = (TranslatableContents) lastFeedback(player).getContents();
        helper.assertTrue(chest.getItem(4).getCount() == 64 && player.getInventory().getNonEquipmentItems().get(0).getCount() == 12
                && split.getKey().equals("message.furnacedistributor.collected_to_chest")
                && java.util.Arrays.equals(split.getArgs(), new Object[]{4, 1})
                && lastFeedback(player).getSiblings().stream().anyMatch(part -> part.getContents() instanceof TranslatableContents t
                && t.getKey().equals("message.furnacedistributor.collected_overflow")
                && java.util.Arrays.equals(t.getArgs(), new Object[]{5})), "split between chest and inventory");

        // Chest and inventory full: nothing moves, nothing is lost.
        for (int i = 0; i < player.getInventory().getNonEquipmentItems().size(); i++) {
            player.getInventory().getNonEquipmentItems().set(i, new ItemStack(Items.STONE, 64));
        }
        first.setItem(2, new ItemStack(Items.IRON_INGOT, 3));
        collectToChest(helper, player, 1, CHEST);
        helper.assertTrue(first.getItem(2).getCount() == 3, "output stays in the furnace");
        helper.assertTrue(key(player).equals("message.furnacedistributor.chest_and_inventory_full"), "full feedback");
        helper.succeed();
    }

    public static void supplyFromChestBalancesAndKeepsExtras(GameTestHelper helper) {
        var furnaces = new AbstractFurnaceBlockEntity[4];
        for (int i = 0; i < 4; i++) furnaces[i] = furnace(helper, i, Blocks.FURNACE);
        var chest = chest(helper, CHEST);
        chest.setItem(0, new ItemStack(Items.RAW_IRON, 40));
        chest.setItem(5, new ItemStack(Items.RAW_IRON, 24));
        chest.setItem(7, new ItemStack(Items.COAL, 16));
        chest.setItem(9, new ItemStack(Items.DIAMOND, 5));
        ServerPlayer player = player(helper, new ItemStack(Items.GOLD_INGOT, 3));
        supply(helper, player, 4, CHEST);
        for (var furnace : furnaces) {
            helper.assertTrue(furnace.getItem(0).is(Items.RAW_IRON) && furnace.getItem(0).getCount() == 16
                    && furnace.getItem(1).is(Items.COAL) && furnace.getItem(1).getCount() == 4, "inputs and fuel balanced");
        }
        helper.assertTrue(chest.getItem(0).isEmpty() && chest.getItem(5).isEmpty() && chest.getItem(7).isEmpty(), "used stacks debited");
        helper.assertTrue(chest.getItem(9).is(Items.DIAMOND) && chest.getItem(9).getCount() == 5, "items no furnace accepts stay");
        helper.assertTrue(player.getMainHandItem().getCount() == 3, "the player's items are never used");
        var text = (TranslatableContents) lastFeedback(player).getContents();
        helper.assertTrue(text.getKey().equals("message.furnacedistributor.supplied_from_chest")
                && java.util.Arrays.equals(text.getArgs(), new Object[]{80, 4, 4}), "supply feedback");
        supply(helper, player, 4, CHEST);
        helper.assertTrue(key(player).equals("message.furnacedistributor.chest_nothing_to_supply")
                && chest.getItem(9).getCount() == 5, "a second run cannot duplicate items");
        chest.setItem(9, ItemStack.EMPTY);
        supply(helper, player, 4, CHEST);
        helper.assertTrue(key(player).equals("message.furnacedistributor.chest_empty"), "empty chest feedback");
        helper.succeed();
    }

    public static void doubleChestAndLockedHalf(GameTestHelper helper) {
        var furnace = furnace(helper, 0, Blocks.FURNACE);
        BlockPos right = CHEST.relative(Direction.EAST);
        // Facing north, the LEFT half connects clockwise (east) to the RIGHT half.
        helper.setBlock(CHEST, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH)
                .setValue(ChestBlock.TYPE, ChestType.LEFT));
        helper.setBlock(right, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH)
                .setValue(ChestBlock.TYPE, ChestType.RIGHT));
        var other = helper.getBlockEntity(right, ChestBlockEntity.class);
        other.setItem(3, new ItemStack(Items.RAW_GOLD, 8));
        ServerPlayer player = player(helper, ItemStack.EMPTY);
        supply(helper, player, 1, CHEST);
        helper.assertTrue(furnace.getItem(0).is(Items.RAW_GOLD) && furnace.getItem(0).getCount() == 8 && other.getItem(3).isEmpty(),
                "linking either half uses the whole double chest");
        furnace.setItem(2, new ItemStack(Items.GOLD_INGOT, 8));
        lockContainer(helper, other);
        collectToChest(helper, player, 1, CHEST);
        helper.assertTrue(furnace.getItem(2).getCount() == 8, "a locked half blocks the whole double chest");
        helper.succeed();
    }

    public static void rejectionsChangeNothing(GameTestHelper helper) {
        var furnace = furnace(helper, 0, Blocks.FURNACE);
        furnace.setItem(2, new ItemStack(Items.IRON_INGOT, 4));
        var chest = chest(helper, CHEST);
        chest.setItem(0, new ItemStack(Items.RAW_IRON, 8));
        ServerPlayer player = player(helper, ItemStack.EMPTY);
        int maxDistance = ServerConfig.get().maxDistance;
        try {
            ServerConfig.get().enableLinkedChests = false;
            collectToChest(helper, player, 1, CHEST);
            helper.assertTrue(key(player).equals("message.furnacedistributor.chest_disabled"), "disabled by the server");
            ServerConfig.get().enableLinkedChests = true;

            ServerConfig.get().maxDistance = 8;
            BlockPos far = FIRST.offset(0, 0, 12);
            chest(helper, far).setItem(0, new ItemStack(Items.RAW_IRON, 8));
            supply(helper, player, 1, far);
            helper.assertTrue(key(player).equals("message.furnacedistributor.chest_too_far"), "chest out of range");
            ServerConfig.get().maxDistance = maxDistance;

            collectToChest(helper, player, 1, FIRST.offset(0, 0, 4));
            helper.assertTrue(key(player).equals("message.furnacedistributor.chest_unavailable"), "air is not a chest");
            furnace(helper, 3, Blocks.FURNACE);
            collectToChest(helper, player, 1, FIRST.offset(3, 0, 0));
            helper.assertTrue(key(player).equals("message.furnacedistributor.chest_unavailable"), "a furnace is not a linked chest");

            helper.assertTrue(furnace.getItem(2).getCount() == 4 && furnace.getItem(0).isEmpty()
                    && chest.getItem(0).getCount() == 8 && chest.getItem(1).isEmpty(), "rejections before the lock change nothing: "
                    + furnace.getItem(2) + " " + furnace.getItem(0) + " " + chest.getItem(0) + " " + chest.getItem(1));
            lockContainer(helper, chest);
            // Applying components also resets the chest's contents, so put the items back after locking.
            chest.setItem(0, new ItemStack(Items.RAW_IRON, 8));
            collectToChest(helper, player, 1, CHEST);
            helper.assertTrue(furnace.getItem(2).getCount() == 4 && chest.getItem(1).isEmpty(), "locked chest rejects collection: "
                    + furnace.getItem(2) + " " + chest.getItem(1) + " " + lastFeedback(player));
            supply(helper, player, 1, CHEST);
            helper.assertTrue(furnace.getItem(0).isEmpty() && chest.getItem(0).getCount() == 8, "locked chest rejects supply: "
                    + furnace.getItem(0) + " " + chest.getItem(0) + " " + lastFeedback(player));
            helper.assertTrue(player.getInventory().getNonEquipmentItems().stream().allMatch(ItemStack::isEmpty), "player untouched");
        } finally {
            ServerConfig.get().enableLinkedChests = true;
            ServerConfig.get().maxDistance = maxDistance;
        }
        helper.succeed();
    }

    private ChestGameTests() { }
}
