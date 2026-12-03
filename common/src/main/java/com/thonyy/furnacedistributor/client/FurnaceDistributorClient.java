package com.thonyy.furnacedistributor.client;

public final class FurnaceDistributorClient {

    public static void init() {
        ClientConfig.load();
        SavedAreas.load();
        KeyBindings.register();
        ClientEvents.register();
        SelectionHud.register();
    }

    private FurnaceDistributorClient() {
    }
}
