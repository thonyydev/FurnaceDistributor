package com.thonyy.furnacedistributor.forge.client;

import com.thonyy.furnacedistributor.client.DistributorSettingsScreen;
import com.thonyy.furnacedistributor.client.FurnaceDistributorClient;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

/** Client-only setup, reached from the mod constructor on the physical client. */
public final class FurnaceDistributorForgeClient {

    public static void init() {
        FurnaceDistributorClient.init();
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new DistributorSettingsScreen(parent)));
    }

    private FurnaceDistributorForgeClient() {
    }
}
