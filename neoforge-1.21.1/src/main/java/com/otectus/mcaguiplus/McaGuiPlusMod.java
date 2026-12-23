package com.otectus.mcaguiplus;

import com.otectus.mcaguiplus.config.McaGuiPlusConfig;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Purely client-side overhaul of MCA Reborn's villager editor screens.
 * All client-only classes live behind {@code @Mod(value = MOD_ID, dist = Dist.CLIENT)} so dropping this JAR onto
 * a NeoForge dedicated server boots cleanly with zero client classloading.
 */
@Mod(McaGuiPlusMod.MOD_ID)
public class McaGuiPlusMod {
    public static final String MOD_ID = "mcaguiplus";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public McaGuiPlusMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, McaGuiPlusConfig.SPEC);
    }
}
