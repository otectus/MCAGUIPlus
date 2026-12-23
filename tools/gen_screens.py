import os
import sys

"""
Synchronized screen scaffold verifier/generator for MCA GUI+ Forge 1.20.1 screens.

Defaults to dry-run check mode (refuses to overwrite files unless `--write` is explicitly passed)
so PlusDestinyScreen's DestinyPageContributor hooks can never be clobbered accidentally.

Usage:
  python3 tools/gen_screens.py src/main/java/com/otectus/mcaguiplus/client/screen          # dry-run drift check
  python3 tools/gen_screens.py src/main/java/com/otectus/mcaguiplus/client/screen --write  # write files
"""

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
{PAGES_METHODS}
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
{DESTINY_ACTIONS}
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
{DESTINY_LIFECYCLE}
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

DEFAULT_PAGES = '''
    @Override
    public String[] pages() {
        return getPages();
    }
'''

DESTINY_PAGES = '''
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
'''

DESTINY_ACTIONS = '''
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
'''

DESTINY_LIFECYCLE = '''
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
'''

REBUILD = '''
    /** MCA calls {@code super.setPage} here, which would bypass the skin; route it through the override instead. */
    @Override
    protected void rebuildCurrentPageFromData() {
        setPage(this.page);
    }
'''

SCREENS = [
    dict(NAME='PlusVillagerEditorScreen', SUPER='VillagerEditorScreen', SUPER_IMPORT='forge.net.conczin.mca.client.gui.VillagerEditorScreen',
         TYPE='EDITOR', CTOR_PARAMS='UUID villagerUuid, UUID playerUuid', SUPER_ARGS='villagerUuid, playerUuid', VUUID='villagerUuid',
         SUPER_SET_PAGE='        super.setPage(page);', PAGES_METHODS=DEFAULT_PAGES, DESTINY_ACTIONS='', DESTINY_LIFECYCLE='', EXTRA='',
         DOC="MCA GUI+ replacement for MCA's full villager editor."),
    dict(NAME='PlusLimitedEditorScreen', SUPER='LimitedVillagerEditorScreen', SUPER_IMPORT='forge.net.conczin.mca.client.gui.LimitedVillagerEditorScreen',
         TYPE='LIMITED', CTOR_PARAMS='UUID villagerUuid, UUID playerUuid', SUPER_ARGS='villagerUuid, playerUuid', VUUID='villagerUuid',
         SUPER_SET_PAGE="        // MCA's limited editor never clears its widgets, so a data refresh would stack a second name row.\n        clearWidgets();\n        super.setPage(page);",
         PAGES_METHODS=DEFAULT_PAGES, DESTINY_ACTIONS='', DESTINY_LIFECYCLE='', EXTRA='',
         DOC="MCA GUI+ replacement for MCA's limited player editor (name and model)."),
    dict(NAME='PlusDestinyScreen', SUPER='DestinyScreen', SUPER_IMPORT='forge.net.conczin.mca.client.gui.DestinyScreen',
         TYPE='DESTINY', CTOR_PARAMS='UUID playerUuid, boolean allowTeleportation', SUPER_ARGS='playerUuid, allowTeleportation', VUUID='playerUuid',
         SUPER_SET_PAGE='        super.setPage(page);', PAGES_METHODS=DESTINY_PAGES, DESTINY_ACTIONS=DESTINY_ACTIONS, DESTINY_LIFECYCLE=DESTINY_LIFECYCLE, EXTRA='',
         DOC="MCA GUI+ replacement for MCA's Destiny screen (character creation and starting location)."),
    dict(NAME='PlusCombScreen', SUPER='CombScreen', SUPER_IMPORT='forge.net.conczin.mca.client.gui.CombScreen',
         TYPE='COMB', CTOR_PARAMS='UUID villagerUuid, UUID playerUuid', SUPER_ARGS='villagerUuid, playerUuid', VUUID='villagerUuid',
         SUPER_SET_PAGE='        super.setPage(page);', PAGES_METHODS=DEFAULT_PAGES, DESTINY_ACTIONS='', DESTINY_LIFECYCLE='', EXTRA=REBUILD,
         DOC="MCA GUI+ replacement for MCA's comb (hairstyle picker)."),
    dict(NAME='PlusNeedleScreen', SUPER='NeedleScreen', SUPER_IMPORT='forge.net.conczin.mca.client.gui.NeedleScreen',
         TYPE='NEEDLE', CTOR_PARAMS='UUID villagerUuid, UUID playerUuid', SUPER_ARGS='villagerUuid, playerUuid', VUUID='villagerUuid',
         SUPER_SET_PAGE='        super.setPage(page);', PAGES_METHODS=DEFAULT_PAGES, DESTINY_ACTIONS='', DESTINY_LIFECYCLE='', EXTRA=REBUILD,
         DOC="MCA GUI+ replacement for MCA's needle and thread (clothing picker)."),
]


def main() -> int:
    args = [a for a in sys.argv[1:] if not a.startswith('--')]
    write_mode = '--write' in sys.argv[1:]
    if not args:
        print('Usage: python3 tools/gen_screens.py <out_dir> [--write]', file=sys.stderr)
        return 2
    out_dir = args[0]
    drifted = []
    for screen in SCREENS:
        src = TEMPLATE
        for key, value in screen.items():
            src = src.replace('{' + key + '}', value)
        target = os.path.join(out_dir, screen['NAME'] + '.java')
        existing = open(target, 'r', encoding='utf-8').read() if os.path.exists(target) else None
        if write_mode:
            with open(target, 'w', encoding='utf-8') as f:
                f.write(src)
            print('wrote', screen['NAME'])
        else:
            if existing != src:
                drifted.append(screen['NAME'])
                print('DRIFT:', screen['NAME'])
            else:
                print('ok:', screen['NAME'])
    if not write_mode and drifted:
        print('Dry-run check found drift (pass --write to regenerate):', ', '.join(drifted), file=sys.stderr)
        return 1
    return 0


if __name__ == '__main__':
    raise SystemExit(main())
