package com.thonyy.furnacedistributor.forge;

import com.thonyy.furnacedistributor.FurnaceDistributor;
import com.thonyy.furnacedistributor.forge.client.FurnaceDistributorForgeClient;
import com.thonyy.furnacedistributor.forge.compat.IronFurnacesIntegration;
import dev.architectury.platform.Platform;
import dev.architectury.platform.forge.EventBuses;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(FurnaceDistributor.MOD_ID)
public final class FurnaceDistributorForge {

    public FurnaceDistributorForge() {
        // Architectury needs the mod bus before anything registers (key mappings, networking).
        EventBuses.registerModEventBus(FurnaceDistributor.MOD_ID, FMLJavaModLoadingContext.get().getModEventBus());
        if (Platform.isModLoaded("ironfurnaces")) {
            IronFurnacesIntegration.register();
        }
        FurnaceDistributor.init();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> FurnaceDistributorForgeClient::init);
    }
}
