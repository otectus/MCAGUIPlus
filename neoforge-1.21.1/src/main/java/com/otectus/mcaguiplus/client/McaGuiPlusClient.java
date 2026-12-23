package com.otectus.mcaguiplus.client;

import com.otectus.mcaguiplus.McaGuiPlusMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/**
 * Client-only entrypoint; never loaded on a dedicated server.
 */
@Mod(value = McaGuiPlusMod.MOD_ID, dist = Dist.CLIENT)
public final class McaGuiPlusClient {
    public McaGuiPlusClient(IEventBus modBus, ModContainer container) {
        ClientHooks.register(modBus);
    }
}
