package com.otectus.mcaguiplus.client.screen;

import forge.net.conczin.mca.client.gui.VillagerEditorScreen;
import forge.net.conczin.mca.entity.VillagerEntityMCA;
import forge.net.conczin.mca.entity.VillagerLike;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.nbt.CompoundTag;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * What {@link EditorSkin} needs from one of MCA's editor screens: its protected state and the superclass
 * implementations the skin wraps. Each MCA GUI+ subclass implements this by delegating to {@code super}, so MCA's
 * and Townstead's code (including mixins into those methods) keeps running unchanged.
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

    /** Temporarily sets the page for layout queries and native decorations without triggering a rebuild. */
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

    /** Opens a page through the screen's own (overridden) {@code setPage}, as MCA's page tabs do. */
    void openPage(String page);

    /** Saves the edit to the server and closes, as MCA's Done button does. */
    void syncAndClose();

    /** Saves the edit to the server without closing the screen. */
    default void syncVillagerOnly() {
        syncAndClose();
    }

    /** Transitions Destiny to its native story/starting-location step. */
    default void enterNativeDestinyStep() {
        openPage("destiny");
    }

    /** Clears all screen widgets before a contributed page adds its own. */
    default void clearWidgetsForCustomPage() {}

    /** Native (untransformed) pages reported by MCA before any contributor transform. */
    default String[] nativePages() {
        return pages();
    }

    /** MCA's own hairstyle application (a style may set several hair layers). */
    void applyHairStyleTo(VillagerLike<?> villager, String styleId);

    void superRender(GuiGraphics g, int mouseX, int mouseY, float partialTick);

    void vanillaBackground(GuiGraphics g);

    boolean superMouseClicked(double mouseX, double mouseY, int button);

    boolean superMouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY);

    boolean superMouseReleased(double mouseX, double mouseY, int button);

    boolean superMouseScrolled(double mouseX, double mouseY, double delta);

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
