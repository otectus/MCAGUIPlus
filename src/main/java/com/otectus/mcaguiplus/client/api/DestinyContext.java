package com.otectus.mcaguiplus.client.api;

import com.otectus.mcaguiplus.client.screen.EditorLayout;
import com.otectus.mcaguiplus.client.theme.GuiTheme;
import forge.net.conczin.mca.client.gui.DestinyScreen;
import forge.net.conczin.mca.entity.VillagerEntityMCA;
import forge.net.conczin.mca.entity.VillagerLike;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.nbt.CompoundTag;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Runtime view of an active MCA GUI+ {@link DestinyScreen} passed to a {@link DestinyPageContributor}.
 */
public interface DestinyContext {

    DestinyScreen screen();

    UUID playerUuid();

    VillagerEntityMCA villager();

    VillagerEntityMCA visualization();

    @Nullable
    CompoundTag villagerData();

    boolean editingSelf();

    boolean usePlayerModel();

    VillagerLike.PlayerModel selectedPlayerModel();

    String currentPage();

    List<String> orderedPages();

    EditorLayout layout();

    /** Usable inner rectangle of the center editor well below the editor title/divider. */
    EditorLayout.Rect editorContentRect();

    EditorLayout.Rect stageRect();

    EditorLayout.Rect sheetRect();

    boolean sheetVisible();

    GuiTheme theme();

    Font font();

    /** Navigates to another page id through the screen's page pipeline. */
    void openPage(String pageId);

    /** Rebuilds the current page (widgets and layout) without changing page id. */
    void rebuildCurrentPage();

    /** Notifies the preview camera that an edit occurred (pauses idle spin and faces front). */
    void noteEdit();

    void resetPreviewCamera();

    <T extends AbstractWidget> T addPageWidget(T widget);

    void removePageWidget(GuiEventListener widget);

    @Nullable
    GuiEventListener focusedWidget();

    void focusWidget(@Nullable GuiEventListener listener);

    /** Re-evaluates and updates the single Accept button's enabled state, tooltip, and inline status. */
    void refreshAcceptState();

    /** Syncs the current editor villager data to MCA's server handler without navigating. */
    void syncVillagerData();

    /** Transitions the Destiny screen into MCA's native story / starting-location step. */
    void enterNativeDestinyStep();
}
