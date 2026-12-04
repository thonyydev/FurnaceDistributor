package com.thonyy.furnacedistributor.forge;

import com.thonyy.furnacedistributor.FurnaceDistributor;
import com.thonyy.furnacedistributor.forge.compat.IronFurnacesIntegration;
import dev.architectury.platform.Platform;
import net.neoforged.fml.common.Mod;

@Mod(FurnaceDistributor.MOD_ID)
public final class FurnaceDistributorForge {

    public FurnaceDistributorForge() {
        if (Platform.isModLoaded("ironfurnaces")) {
            IronFurnacesIntegration.register();
        }
        FurnaceDistributor.init();
    }
}
