import os, sys
OUT = sys.argv[1]
TEMPLATE = '''package com.otectus.mcaguiplus.client.screen;

import {SUPER_IMPORT};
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
 * {DOC}
 * <p>
 * Generated from tools/gen_screens.py: every MCA GUI+ screen is a thin subclass of the MCA screen it replaces
 * (so {@code instanceof} checks in MCA and other mods still match) that hands layout, drawing and input to
 * {@link EditorSkin}.
 */
public class {NAME} extends {SUPER} implements EditorHost {
    private final UUID mcaguiplus$villagerUuid;
    private final UUID mcaguiplus$playerUuid;
    /** Null while MCA's constructor runs (it opens the loading page before subclass fields exist). */
    private final EditorSkin skin;

    public {NAME}({CTOR_PARAMS}) {
        super({SUPER_ARGS});
        this.mcaguiplus$villagerUuid = {VUUID};
        this.mcaguiplus$playerUuid = playerUuid;
        this.skin = new EditorSkin(this);
    }

    @Override
    public Type type() {
        return Type.{TYPE};
    }

    @Override
    public {SUPER} screen() {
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
    public String[] pages() {
        return getPages();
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
{SUPER_SET_PAGE}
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
    public void applyHairStyleTo(VillagerLike<?> villager, String styleId) {
        applyHairStyle(villager, styleId);
    }
{EXTRA}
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
    public void renderBackground(GuiGraphics g) {
        if (skin != null && skin.inSuperRender()) {
            return; // MCA's render starts with a background; the skin has already drawn its own
        }
        super.renderBackground(g);
    }

    @Override
    public void vanillaBackground(GuiGraphics g) {
        super.renderBackground(g);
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
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return skin == null ? super.mouseScrolled(mouseX, mouseY, delta) : skin.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean superMouseScrolled(double mouseX, double mouseY, double delta) {
        return super.mouseScrolled(mouseX, mouseY, delta);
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
'''

REBUILD = '''
    /** MCA calls {@code super.setPage} here, which would bypass the skin; route it through the override instead. */
    @Override
    protected void rebuildCurrentPageFromData() {
        setPage(this.page);
    }
'''

screens = [
    dict(NAME='PlusVillagerEditorScreen', SUPER='VillagerEditorScreen', SUPER_IMPORT='forge.net.conczin.mca.client.gui.VillagerEditorScreen',
         TYPE='EDITOR', CTOR_PARAMS='UUID villagerUuid, UUID playerUuid', SUPER_ARGS='villagerUuid, playerUuid', VUUID='villagerUuid',
         SUPER_SET_PAGE='        super.setPage(page);', EXTRA='',
         DOC="MCA GUI+ replacement for MCA's full villager editor."),
    dict(NAME='PlusLimitedEditorScreen', SUPER='LimitedVillagerEditorScreen', SUPER_IMPORT='forge.net.conczin.mca.client.gui.LimitedVillagerEditorScreen',
         TYPE='LIMITED', CTOR_PARAMS='UUID villagerUuid, UUID playerUuid', SUPER_ARGS='villagerUuid, playerUuid', VUUID='villagerUuid',
         SUPER_SET_PAGE="        // MCA's limited editor never clears its widgets, so a data refresh would stack a second name row.\n        clearWidgets();\n        super.setPage(page);", EXTRA='',
         DOC="MCA GUI+ replacement for MCA's limited player editor (name and model)."),
    dict(NAME='PlusDestinyScreen', SUPER='DestinyScreen', SUPER_IMPORT='forge.net.conczin.mca.client.gui.DestinyScreen',
         TYPE='DESTINY', CTOR_PARAMS='UUID playerUuid, boolean allowTeleportation', SUPER_ARGS='playerUuid, allowTeleportation', VUUID='playerUuid',
         SUPER_SET_PAGE='        super.setPage(page);', EXTRA='',
         DOC="MCA GUI+ replacement for MCA's Destiny screen (character creation and starting location)."),
    dict(NAME='PlusCombScreen', SUPER='CombScreen', SUPER_IMPORT='forge.net.conczin.mca.client.gui.CombScreen',
         TYPE='COMB', CTOR_PARAMS='UUID villagerUuid, UUID playerUuid', SUPER_ARGS='villagerUuid, playerUuid', VUUID='villagerUuid',
         SUPER_SET_PAGE='        super.setPage(page);', EXTRA=REBUILD,
         DOC="MCA GUI+ replacement for MCA's comb (hairstyle picker)."),
    dict(NAME='PlusNeedleScreen', SUPER='NeedleScreen', SUPER_IMPORT='forge.net.conczin.mca.client.gui.NeedleScreen',
         TYPE='NEEDLE', CTOR_PARAMS='UUID villagerUuid, UUID playerUuid', SUPER_ARGS='villagerUuid, playerUuid', VUUID='villagerUuid',
         SUPER_SET_PAGE='        super.setPage(page);', EXTRA=REBUILD,
         DOC="MCA GUI+ replacement for MCA's needle and thread (clothing picker)."),
]
for s in screens:
    src = TEMPLATE
    for k, v in s.items():
        src = src.replace('{' + k + '}', v)
    with open(os.path.join(OUT, s['NAME'] + '.java'), 'w') as f:
        f.write(src)
    print('wrote', s['NAME'])
