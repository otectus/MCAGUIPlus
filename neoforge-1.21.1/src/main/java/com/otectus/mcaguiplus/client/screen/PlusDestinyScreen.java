package com.otectus.mcaguiplus.client.screen;

import net.conczin.mca.client.gui.DestinyScreen;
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
 * MCA GUI+ replacement for MCA 7.8.x's Destiny screen (character creation, contributed pages, and starting location).
 */
public class PlusDestinyScreen extends DestinyScreen implements EditorHost {
    private final UUID mcaguiplus$villagerUuid;
    private final UUID mcaguiplus$playerUuid;
    private final EditorSkin skin;

    public PlusDestinyScreen(UUID playerUuid, boolean allowTeleportation) {
        super(playerUuid, allowTeleportation);
        this.mcaguiplus$villagerUuid = playerUuid;
        this.mcaguiplus$playerUuid = playerUuid;
        this.skin = new EditorSkin(this);
    }

    @Override
    public Type type() {
        return Type.DESTINY;
    }

    @Override
    public DestinyScreen screen() {
        return this;
    }

    @Override
    public UUID villagerUuid() {
        return mcaguiplus$villagerUuid;
    }

    @Override
    public UUID playerUuid() {
        return mcaguiplus$playerUuid;
    }

    @Override
    public String page() {
        return this.page;
    }

    @Override
    public void setPageField(String page) {
        this.page = page;
    }

    @Override
    public VillagerEntityMCA villager() {
        return this.villager;
    }

    @Override
    public VillagerEntityMCA visualization() {
        return this.villagerVisualization;
    }

    @Nullable
    @Override
    public CompoundTag villagerData() {
        return this.villagerData;
    }

    @Override
    protected String[] getPages() {
        String[] nativePages = super.getPages();
        return skin == null ? nativePages : skin.transformPages(nativePages);
    }

    @Override
    public String[] pages() {
        return getPages();
    }

    @Override
    public String[] nativePages() {
        return super.getPages();
    }

    @Override
    public void setVillagerData(CompoundTag villagerData) {
        boolean wasLoading = "loading".equals(this.page);
        if (skin != null) {
            skin.beforeVillagerDataLoaded(villagerData, wasLoading);
        }
        super.setVillagerData(villagerData);
        if (skin != null) {
            skin.afterVillagerDataLoaded(villagerData, wasLoading);
        }
    }

    @Override
    public boolean pageNav() {
        return shouldShowPageSelection();
    }

    @Override
    public boolean usePlayerModel() {
        return shouldUsePlayerModel();
    }

    @Override
    public VillagerLike.PlayerModel selectedPlayerModel() {
        return getSelectedPlayerModel();
    }

    @Override
    protected void setPage(String page) {
        if (skin == null) {
            super.setPage(page);
        } else {
            skin.setPage(page);
        }
    }

    @Override
    public void superSetPage(String page) {
        super.setPage(page);
    }

    @Override
    public void openPage(String page) {
        setPage(page);
    }

    @Override
    public void syncAndClose() {
        syncVillagerData();
        onClose();
    }

    @Override
    public void syncVillagerOnly() {
        syncVillagerData();
    }

    @Override
    public void enterNativeDestinyStep() {
        setPage("destiny");
    }

    @Override
    public void clearWidgetsForCustomPage() {
        clearWidgets();
    }

    @Override
    public void applyHairStyleTo(VillagerLike<?> villager, String styleId) {
        applyHairStyle(villager, styleId);
    }

    @Override
    public void triggerEventCallback(String event) {
        eventCallback(event);
    }

    @Override
    protected boolean shouldDrawEntity() {
        return skin == null && super.shouldDrawEntity();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (skin == null) {
            super.render(g, mouseX, mouseY, partialTick);
        } else {
            skin.render(g, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public void superRender(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (skin != null && skin.inSuperRender()) {
            return;
        }
        super.renderBackground(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void vanillaBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return skin == null ? super.mouseClicked(mouseX, mouseY, button) : skin.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean superMouseClicked(double mouseX, double mouseY, int button) {
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return skin == null ? super.mouseDragged(mouseX, mouseY, button, dragX, dragY) : skin.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean superMouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return skin == null ? super.mouseReleased(mouseX, mouseY, button) : skin.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean superMouseReleased(double mouseX, double mouseY, int button) {
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return skin == null ? super.mouseScrolled(mouseX, mouseY, scrollX, scrollY) : skin.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean superMouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return skin == null ? super.keyPressed(keyCode, scanCode, modifiers) : skin.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean superKeyPressed(int keyCode, int scanCode, int modifiers) {
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        return skin == null ? super.keyReleased(keyCode, scanCode, modifiers) : skin.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean superKeyReleased(int keyCode, int scanCode, int modifiers) {
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        return skin == null ? super.charTyped(codePoint, modifiers) : skin.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean superCharTyped(char codePoint, int modifiers) {
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void tick() {
        if (skin == null) {
            super.tick();
        } else {
            skin.tick();
        }
    }

    @Override
    public void superTick() {
        super.tick();
    }

    @Override
    public void removed() {
        if (skin == null) {
            super.removed();
        } else {
            skin.removed();
        }
    }

    @Override
    public void superRemoved() {
        super.removed();
    }

    @Override
    public <T extends AbstractWidget> T addChrome(T widget) {
        return addRenderableWidget(widget);
    }

    @Override
    public void removeChild(GuiEventListener widget) {
        removeWidget(widget);
    }

    @Override
    public List<? extends GuiEventListener> childList() {
        return children();
    }

    @Nullable
    @Override
    public GuiEventListener focused() {
        return getFocused();
    }

    @Override
    public void focus(@Nullable GuiEventListener listener) {
        setFocused(listener);
    }
}
