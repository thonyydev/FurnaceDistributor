package com.thonyy.furnacedistributor.forge.tests;

import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

@Mod(IntegrationTestMod.ID)
public final class IntegrationTestMod {
    static final String ID = "furnacedistributor_tests";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    static final RegistryObject<Item> GENERATOR_FUEL = ITEMS.register("generator_fuel", () -> new Fuel(new Item.Properties()));
    static final RegistryObject<Item> REMAINDER_FUEL = ITEMS.register("remainder_fuel",
            () -> new Fuel(new Item.Properties().craftRemainder(Items.BUCKET)));

    /** Burns as long as coal, through Forge's item hook rather than the vanilla fuel map. */
    private static final class Fuel extends Item {
        Fuel(Properties properties) { super(properties); }
        @Override public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) { return 1600; }
    }

    public IntegrationTestMod() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        bus.addListener((RegisterGameTestsEvent event) -> event.register(IntegrationTestMod.class));
    }

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        List<TestFunction> tests = new ArrayList<>();
        add(tests, "bulk.equivalent32", BulkGameTests::fiveStacksAnd32Furnaces);
        add(tests, "bulk.mixedpartial", BulkGameTests::mixedMaterialsFuelAndPartial);
        add(tests, "bulk.livecomponents", BulkGameTests::liveInventoryAndComponents);
        add(tests, "bulk.fullandinsufficient", BulkGameTests::fullIncompatibleAndInsufficient);
        add(tests, "bulk.limitsandcooldown", BulkGameTests::slotLimitsAndCooldown);
        add(tests, "bulk.accessandchunks", BulkGameTests::areaAccessAndChunks);
        add(tests, "chest.collectoverflowandfull", ChestGameTests::collectIntoChestOverflowAndFull);
        add(tests, "chest.supplybalancesandkeepsextras", ChestGameTests::supplyFromChestBalancesAndKeepsExtras);
        add(tests, "chest.doublechestandlockedhalf", ChestGameTests::doubleChestAndLockedHalf);
        add(tests, "chest.rejectionschangenothing", ChestGameTests::rejectionsChangeNothing);
        add(tests, "vanillagametests.startupandvanilla128", VanillaGameTests::startupAndVanilla128);
        add(tests, "vanillagametests.blastsmokerandinvalidrecipes", VanillaGameTests::blastSmokerAndInvalidRecipes);
        add(tests, "vanillagametests.partialfullcomponentsandfuel", VanillaGameTests::partialFullComponentsAndFuel);
        add(tests, "vanillagametests.collectionfullpartialandxp", VanillaGameTests::collectionFullPartialAndXp);
        add(tests, "vanillagametests.distributionandcollectionsharecooldown", VanillaGameTests::distributionAndCollectionShareCooldown);
        add(tests, "vanillagametests.rangeandaccess", VanillaGameTests::rangeAndAccess);
        add(tests, "vanillagametests.unloadedchunksandvanillalock", VanillaGameTests::unloadedChunksAndVanillaLock);
        add(tests, "vanillagametests.distributionskippedsummary", VanillaGameTests::distributionSkippedSummary);
        add(tests, "vanillagametests.distribution64coalfeedback", VanillaGameTests::distribution64CoalFeedback);
        add(tests, "vanillagametests.distributionavailableitemsfeedback", VanillaGameTests::distributionAvailableItemsFeedback);
        add(tests, "vanillagametests.secondlockedfurnacerejectsdistributionandcollection", VanillaGameTests::secondLockedFurnaceRejectsDistributionAndCollection);
        if (ModList.get().isLoaded("ironfurnaces")) {
            add(tests, "bulk.ironallmodes", IronGameTests::bulkAllModesAndRemainderFuel);
            add(tests, "irongametests.normal128andmixed256", IronGameTests::normal128AndMixed256);
            add(tests, "irongametests.normaloccupiedcomponentsandaugments", IronGameTests::normalOccupiedComponentsAndAugments);
            add(tests, "irongametests.factoryactivetiersandcapacity", IronGameTests::factoryActiveTiersAndCapacity);
            add(tests, "irongametests.factorypartialandglobalbalance", IronGameTests::factoryPartialAndGlobalBalance);
            add(tests, "irongametests.factoryandvanillabalance", IronGameTests::factoryAndVanillaBalance);
            add(tests, "irongametests.factoryoutputsfullpartialcomponentsandxp", IronGameTests::factoryOutputsFullPartialComponentsAndXp);
            add(tests, "irongametests.xpdisabledandgeneratorexcluded", IronGameTests::xpDisabledAndGeneratorExcluded);
            add(tests, "irongametests.factoryprocessesrealrecipesandxp", IronGameTests::factoryProcessesRealRecipesAndXp);
            add(tests, "irongametests.everyregisteredfurnacetier", IronGameTests::everyRegisteredFurnaceTier);
            add(tests, "irongametests.lockedsecondfurnacepreservesfactoryinputsoutputsandxp", IronGameTests::lockedSecondFurnacePreservesFactoryInputsOutputsAndXp);
            add(tests, "generatorgametests.balanced192and100", GeneratorGameTests::balanced192And100);
            add(tests, "generatorgametests.partialandredistribution", GeneratorGameTests::partialAndRedistribution);
            add(tests, "generatorgametests.invalidandincompatiblefuel", GeneratorGameTests::invalidAndIncompatibleFuel);
            add(tests, "generatorgametests.componentsandlimits", GeneratorGameTests::componentsAndLimits);
            add(tests, "generatorgametests.moddedfuelandcraftingremainder", GeneratorGameTests::moddedFuelAndCraftingRemainder);
            add(tests, "generatorgametests.mixedallmodes", GeneratorGameTests::mixedAllModes);
            add(tests, "generatorgametests.dynamicmodetransitions", GeneratorGameTests::dynamicModeTransitions);
            add(tests, "generatorgametests.augmentchangesbetweenplanandwrite", GeneratorGameTests::augmentChangesBetweenPlanAndWrite);
            add(tests, "generatorgametests.smokingblastingandheaterrules", GeneratorGameTests::smokingBlastingAndHeaterRules);
            add(tests, "generatorgametests.changedstacksbetweenplanandwrite", GeneratorGameTests::changedStacksBetweenPlanAndWrite);
            add(tests, "generatorgametests.everyregisteredgeneratortier", GeneratorGameTests::everyRegisteredGeneratorTier);
            add(tests, "generatorgametests.generatoroperationguard", GeneratorGameTests::generatorOperationGuard);
            add(tests, "generatorgametests.realgeneratorproducesenergywithoutoutputorxp", GeneratorGameTests::realGeneratorProducesEnergyWithoutOutputOrXp);
        }
        return tests;
    }

    private static void add(List<TestFunction> tests, String name, Consumer<GameTestHelper> test) {
        tests.add(new TestFunction(ID, ID + "." + name, ID + ":empty", 200, 0L, true, test));
    }
}
