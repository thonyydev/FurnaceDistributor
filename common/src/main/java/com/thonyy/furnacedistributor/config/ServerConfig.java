package com.thonyy.furnacedistributor.config;

import net.minecraft.util.Mth;
import dev.architectury.platform.Platform;

public final class ServerConfig {
    private static ServerConfig instance = new ServerConfig();
    public int maxDistance = 32;
    public int requestCooldownTicks = 5;
    public boolean smartDistribution = true;
    public boolean allowPartialDistribution = false;
    public boolean collectExperience = true;
    public boolean enableBulkDistribution = true;
    public int maxBulkSlots = 36;
    public boolean enableLinkedChests = true;

    public static void load() {
        instance = new ConfigFile<>(Platform.getConfigFolder().resolve("furnacedistributor-server.json"),
                ServerConfig.class, ServerConfig::validate).load(ServerConfig::new);
    }

    public void validate() {
        maxDistance = Mth.clamp(maxDistance, 8, 128);
        requestCooldownTicks = Mth.clamp(requestCooldownTicks, 0, 100);
        maxBulkSlots = Mth.clamp(maxBulkSlots, 1, 36);
    }

    public static ServerConfig get() { return instance; }
}
