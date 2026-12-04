package com.otectus.mcaguiplus;

import com.otectus.mcaguiplus.client.ClientHooks;
import com.otectus.mcaguiplus.config.McaGuiPlusConfig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Purely client-side overhaul of MCA Reborn's villager editor screens.
 */
@Mod(McaGuiPlusMod.MOD_ID)
public class McaGuiPlusMod {
    public static final String MOD_ID = "mcaguiplus";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public McaGuiPlusMod() {
        ModLoadingContext.get().registerExtensionPoint(
                IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(
                        () -> IExtensionPoint.DisplayTest.IGNORESERVERONLY,
                        (remote, isServer) -> true
                )
        );
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, McaGuiPlusConfig.SPEC);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientHooks::register);
    }
}
