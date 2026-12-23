package com.otectus.mcaguiplus.client;

import com.otectus.mcaguiplus.McaGuiPlusMod;
import com.otectus.mcaguiplus.client.compat.McaEditorAccess;
import com.otectus.mcaguiplus.client.data.PageCatalog;
import com.otectus.mcaguiplus.client.screen.PlusCombScreen;
import com.otectus.mcaguiplus.client.screen.PlusDestinyScreen;
import com.otectus.mcaguiplus.client.screen.PlusLimitedEditorScreen;
import com.otectus.mcaguiplus.client.screen.PlusNeedleScreen;
import com.otectus.mcaguiplus.client.screen.PlusVillagerEditorScreen;
import com.otectus.mcaguiplus.client.theme.GuiThemeLoader;
import com.otectus.mcaguiplus.config.McaGuiPlusConfig;
import net.conczin.mca.client.gui.CombScreen;
import net.conczin.mca.client.gui.DestinyScreen;
import net.conczin.mca.client.gui.LimitedVillagerEditorScreen;
import net.conczin.mca.client.gui.NeedleScreen;
import net.conczin.mca.client.gui.VillagerEditorScreen;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Client wiring: swaps MCA's editor screens for their MCA GUI+ subclasses as they open, and registers the theme and
 * page-icon resource listeners. Only MCA's exact classes are replaced, never another mod's subclass of them.
 */
public final class ClientHooks {
    private ClientHooks() {}

    public static void register(IEventBus modBus) {
        // LOW: mods that cancel or replace these screens first keep priority.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, ClientHooks::onScreenOpening);
        modBus.addListener(ClientHooks::onRegisterReloadListeners);
    }

    private static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new GuiThemeLoader());
        event.registerReloadListener(new PageCatalog());
    }

    private static void onScreenOpening(ScreenEvent.Opening event) {
        Screen next = event.getNewScreen();
        if (!(next instanceof VillagerEditorScreen editor) || !McaEditorAccess.canReplace()) {
            return;
        }
        try {
            Screen replacement = replacementFor(editor);
            if (replacement != null) {
                event.setNewScreen(replacement);
            }
        } catch (RuntimeException | LinkageError e) {
            McaGuiPlusMod.LOGGER.error("MCA GUI+: could not replace {}; MCA's own screen stays", next.getClass().getName(), e);
        }
    }

    @Nullable
    private static Screen replacementFor(VillagerEditorScreen editor) {
        Class<?> type = editor.getClass();
        UUID villager = McaEditorAccess.villagerUuid(editor);
        UUID player = McaEditorAccess.playerUuid(editor);
        if (villager == null || player == null) {
            return null;
        }
        if (type == VillagerEditorScreen.class && McaGuiPlusConfig.ENABLE_EDITOR.get()) {
            return new PlusVillagerEditorScreen(villager, player);
        }
        if (type == LimitedVillagerEditorScreen.class && McaGuiPlusConfig.ENABLE_LIMITED_EDITOR.get()) {
            return new PlusLimitedEditorScreen(villager, player);
        }
        if (type == DestinyScreen.class && McaGuiPlusConfig.ENABLE_DESTINY.get()) {
            return new PlusDestinyScreen(player, McaEditorAccess.destinyAllowsTeleport((DestinyScreen) editor));
        }
        if (type == CombScreen.class && McaGuiPlusConfig.ENABLE_COMB_AND_NEEDLE.get()) {
            return new PlusCombScreen(villager, player);
        }
        if (type == NeedleScreen.class && McaGuiPlusConfig.ENABLE_COMB_AND_NEEDLE.get()) {
            return new PlusNeedleScreen(villager, player);
        }
        return null;
    }
}
