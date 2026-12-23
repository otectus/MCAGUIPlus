package com.otectus.mcaguiplus.client.screen;

import net.conczin.mca.client.gui.VillagerEditorScreen;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.entity.VillagerLike;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Bridge between {@link EditorSkin} and each MCA 7.8.x editor screen subclass.
 */
public interface EditorHost {
    enum Type { EDITOR, LIMITED, DESTINY, COMB, NEEDLE }

    Type type();

    VillagerEditorScreen screen();

    UUID villagerUuid();

    UUID playerUuid();

    default boolean editingSelf() {
        return villagerUuid().equals(playerUuid());
    }

    String page();

    void setPageField(String page);

    VillagerEntityMCA villager();

    VillagerEntityMCA visualization();

    @Nullable
    CompoundTag villagerData();

    String[] pages();

    boolean pageNav();

    boolean usePlayerModel();

    VillagerLike.PlayerModel selectedPlayerModel();

    void superSetPage(String page);

    void openPage(String page);

    void syncAndClose();

    default void syncVillagerOnly() {
        syncAndClose();
    }

    default void enterNativeDestinyStep() {
        openPage("destiny");
    }

    default void clearWidgetsForCustomPage() {}

    default String[] nativePages() {
        return pages();
    }

    void applyHairStyleTo(VillagerLike<?> villager, String styleId);

    void triggerEventCallback(String event);

    void superRender(GuiGraphics g, int mouseX, int mouseY, float partialTick);

    void vanillaBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick);

    boolean superMouseClicked(double mouseX, double mouseY, int button);

    boolean superMouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY);

    boolean superMouseReleased(double mouseX, double mouseY, int button);

    boolean superMouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY);

    boolean superKeyPressed(int keyCode, int scanCode, int modifiers);

    boolean superKeyReleased(int keyCode, int scanCode, int modifiers);

    default boolean superCharTyped(char codePoint, int modifiers) {
        return false;
    }

    default void superTick() {}

    default void superRemoved() {}

    <T extends AbstractWidget> T addChrome(T widget);

    void removeChild(GuiEventListener widget);

    List<? extends GuiEventListener> childList();

    @Nullable
    GuiEventListener focused();

    void focus(@Nullable GuiEventListener listener);
}
