package com.otectus.mcaguiplus.devclient;

import com.otectus.mcaguiplus.McaGuiPlusMod;
import com.otectus.mcaguiplus.client.compat.McaEditorAccess;
import com.otectus.mcaguiplus.client.compat.TownsteadCompat;
import com.otectus.mcaguiplus.client.screen.CatalogOverlay;
import com.otectus.mcaguiplus.client.screen.EditorLayout;
import com.otectus.mcaguiplus.client.screen.EditorHost;
import com.otectus.mcaguiplus.client.screen.GlyphButton;
import com.otectus.mcaguiplus.client.screen.PageTile;
import forge.net.conczin.mca.client.gui.CombScreen;
import forge.net.conczin.mca.client.gui.DestinyScreen;
import forge.net.conczin.mca.client.gui.LimitedVillagerEditorScreen;
import forge.net.conczin.mca.client.gui.NeedleScreen;
import forge.net.conczin.mca.client.gui.VillagerEditorScreen;
import forge.net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Verification-only capture tour (the devclient source set ships only in the -PwithDevCapture test jar). Inert unless
 * the JVM runs with {@code -Dmcaguiplus.dev.capture=<dir>}: it creates a creative world, summons an MCA villager, opens
 * every MCA editor screen MCA GUI+ replaces, steps through their pages at each GUI scale in
 * {@code -Dmcaguiplus.dev.scales} (default 2,3,4), saves the game's framebuffer to {@code <dir>/screenshots}, then quits.
 * With {@code -Dmcaguiplus.dev.packs=<id,id>} it enables those resource packs and repeats a shorter tour.
 */
@Mod.EventBusSubscriber(modid = McaGuiPlusMod.MOD_ID, value = Dist.CLIENT)
public final class DevCaptureHook {
    private static final String DIR = System.getProperty("mcaguiplus.dev.capture");
    private static final String SCALES = System.getProperty("mcaguiplus.dev.scales", "2,3,4");
    private static final String PACKS = System.getProperty("mcaguiplus.dev.packs");

    private static boolean worldRequested;
    private static boolean scripted;
    private static int settleTicks = -1;
    private static final List<Runnable> steps = new ArrayList<>();
    private static int stepIndex;
    private static int waitTicks;
    private static Object lastScreen;
    private static UUID villager;
    private static int creationTicks;
    private static int chooserCount;
    private static int worldFrames;
    private static Screen submittedChooser;

    private DevCaptureHook() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (DIR == null || event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != lastScreen) {
            lastScreen = mc.screen;
            McaGuiPlusMod.LOGGER.info("[dev capture] screen -> {}", mc.screen == null ? "none" : mc.screen.getClass().getName());
        }
        if (!worldRequested && mc.screen instanceof TitleScreen) {
            worldRequested = true;
            String name = "mcagp_capture_" + System.currentTimeMillis();
            mc.createWorldOpenFlows().createFreshLevel(name,
                    new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(20261203L, false, false),
                    WorldPresets::createNormalWorldDimensions);
            return;
        }
        if (mc.player == null || mc.level == null) {
            return;
        }
        if ("creation".equals(System.getProperty("mcaguiplus.dev.tour"))) {
            checkCreation(mc);
            return;
        }
        if (settleTicks < 0) {
            settleTicks = 120;
        }
        if (settleTicks > 0) {
            if (settleTicks == 100) {
                if (mc.screen != null && !(mc.screen instanceof VillagerEditorScreen)) {
                    mc.setScreen(null);
                }
                command(mc, "time set noon");
                command(mc, "gamerule doDaylightCycle false");
                command(mc, "weather clear");
                command(mc, "summon mca:female_villager ~2 ~ ~2");
            }
            settleTicks--;
            return;
        }
        if (!scripted) {
            scripted = true;
            villager = findVillager(mc);
            McaGuiPlusMod.LOGGER.info("[dev capture] villager {}", villager);
            buildScript(mc);
            waitTicks = 20;
        }
        if (waitTicks-- > 0) {
            return;
        }
        if (stepIndex < steps.size()) {
            try {
                steps.get(stepIndex++).run();
            } catch (Throwable t) {
                McaGuiPlusMod.LOGGER.error("[dev capture] step {} failed", stepIndex - 1, t);
            }
        }
    }

    @SubscribeEvent
    public static void countWorldFrames(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END && chooserCount > 0 && Minecraft.getInstance().screen == null
                && "creation".equals(System.getProperty("mcaguiplus.dev.tour"))) worldFrames++;
    }

    /** Submit the real pack's choices and let the game's normal join packets open Destiny. */
    private static void checkCreation(Minecraft mc) {
        if (scripted) return;
        if (++creationTicks > 1200) {
            McaGuiPlusMod.LOGGER.error("[dev capture] creation timed out after {} choosers on {}", chooserCount, mc.screen);
            mc.stop();
        } else if (mc.screen instanceof EditorHost host && "general".equals(host.page())) {
            var tile = mc.screen.children().stream().filter(w -> w instanceof PageTile t && "origins".equals(t.pageId()))
                    .map(PageTile.class::cast).findFirst();
            tile.ifPresent(t -> host.screen().mouseClicked(t.getX() + t.getWidth() / 2.0, t.getY() + t.getHeight() / 2.0, 0));
            boolean roots = "origins".equals(host.page()) && host.screen().children().stream().anyMatch(
                    w -> w instanceof AbstractWidget widget && "townstead.origin.tab_genes".equals(key(widget)));
            scripted = true;
            McaGuiPlusMod.LOGGER.info("[dev capture] reached Destiny after {} choosers with {} world frames; Roots={}",
                    chooserCount, worldFrames, roots);
            if (host.type() != EditorHost.Type.DESTINY || chooserCount < 3 || worldFrames != 0 || !roots) {
                McaGuiPlusMod.LOGGER.error("[dev capture] character creation handoff failed");
            }
            mc.stop();
        } else if (mc.screen != null && mc.screen != submittedChooser
                && mc.screen.getClass().getSimpleName().equals("OriginsPlusChooseScreen") && creationTicks % 16 == 0) {
            submittedChooser = mc.screen;
            chooserCount++;
            invokeDeclared(mc.screen, mc.screen.getClass(), "confirmSelection");
        }
    }

    /** Clicks through real widgets (dock tiles, arrows, MCA's own tabs and buttons) the way a player does. */
    private static void buildClickScript(Minecraft mc) {
        UUID self = mc.player.getUUID();
        for (int scale : new int[]{2, 4}) {
            String p = "click_s" + scale + "_";
            steps.add(() -> setScale(mc, scale));
            if (villager != null) {
                open(mc, () -> new VillagerEditorScreen(villager, self), 60);
                shot(mc, p + "00_initial");
                click(mc, w -> scale == 2 ? w instanceof GlyphButton && w.getX() > mc.screen.width / 2
                        : w instanceof PageTile t && "body".equals(t.pageId()), "right arrow or rail tile");
                shot(mc, p + "01_after_right_arrow");
                click(mc, w -> scale == 2 ? w instanceof GlyphButton && w.getX() < mc.screen.width / 2
                        : w instanceof PageTile t && "general".equals(t.pageId()), "left arrow or rail tile");
                shot(mc, p + "02_after_left_arrow");
                click(mc, w -> w instanceof PageTile t && "traits".equals(t.pageId()), "traits tile");
                shot(mc, p + "03_traits_tile");
                click(mc, w -> w instanceof PageTile t && "body".equals(t.pageId()), "body tile");
                shot(mc, p + "04_body_tile");
                click(mc, w -> "gui.villager_editor.selectSkin".equals(key(w)), "select skin");
                shot(mc, p + "06_skin_picker");
                click(mc, w -> "gui.button.done".equals(key(w)), "picker done");
                checkReturn(mc, "body");
                shot(mc, p + "07_back_from_picker");
                for (String[] picker : new String[][]{{"hair_style", "selectHair", "hair"},
                        {"clothing_style", "selectClothing", "clothing"}}) {
                    page(mc, picker[0]);
                    click(mc, w -> ("gui.villager_editor." + picker[1]).equals(key(w)), picker[1]);
                    shot(mc, p + picker[2]);
                    chooseCatalogEntry(mc, picker[2]);
                    checkReturn(mc, picker[0]);
                }
                page(mc, "hair_bangs");
                shot(mc, p + "bangs");
                steps.add(() -> mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE, 0, 0));
                checkReturn(mc, "hair_advanced");
                if (TownsteadCompat.loaded()) {
                    click(mc, w -> w instanceof PageTile t && "origins".equals(t.pageId()), "Roots tile");
                    click(mc, w -> "townstead.origin.tab_genes".equals(key(w)), "Genes tab");
                    shot(mc, p + "root_genes");
                    click(mc, w -> "townstead.origin.tab_origin".equals(key(w)), "Roots summary");
                    shot(mc, p + "roots");
                    if (Boolean.getBoolean("mcaguiplus.dev.browseRoots")) {
                        click(mc, w -> "townstead.root.browse.open".equals(key(w)), "Browse Roots");
                        shot(mc, p + "browse_roots");
                        click(mc, w -> "gui.back".equals(key(w)), "Back to Roots");
                        checkReturn(mc, "origins");
                        verifyRootChange(mc, self, p);
                    }
                }
                click(mc, w -> "gui.mca.presets".equals(key(w)), "presets");
                shot(mc, p + "08_presets");
                click(mc, w -> "gui.button.back".equals(key(w)), "presets back");
                shot(mc, p + "09_presets_back");
                click(mc, w -> scale == 2 ? w instanceof GlyphButton && w.getX() > mc.screen.width / 2
                        : w instanceof PageTile t && "general".equals(t.pageId()), "right arrow again or rail tile");
                shot(mc, p + "10_after_right_arrow_again");
            }
            open(mc, () -> new DestinyScreen(self, true), 60);
            click(mc, w -> scale == 2 ? w instanceof GlyphButton && w.getX() > mc.screen.width / 2
                        : w instanceof PageTile t && "body".equals(t.pageId()), "destiny right arrow or rail tile");
            shot(mc, p + "11_destiny_right_arrow");
            click(mc, w -> w instanceof PageTile t && "body".equals(t.pageId()), "Destiny Character");
            click(mc, w -> "gui.villager_editor.selectSkin".equals(key(w)), "Destiny Select Skin");
            click(mc, w -> "gui.button.done".equals(key(w)), "Destiny picker Done");
            checkReturn(mc, "body");
            if (villager != null) {
                open(mc, () -> new CombScreen(villager, self), 60);
                shot(mc, p + "comb");
                click(mc, w -> "gui.button.done".equals(key(w)), "Comb Done");
                open(mc, () -> new NeedleScreen(villager, self), 60);
                shot(mc, p + "needle");
                chooseCatalogEntry(mc, "clothing");
            }
            steps.add(() -> {
                mc.setScreen(null);
                waitTicks = 10;
            });
        }
        steps.add(mc::stop);
    }

    /** In a fixture with multiple selectable Roots, verify Townstead's preview, commit and server reload. */
    private static void verifyRootChange(Minecraft mc, UUID self, String prefix) {
        String[] beforeAndAfter = new String[2];
        steps.add(() -> beforeAndAfter[0] = rootId(mc));
        click(mc, w -> "townstead.root.random".equals(key(w)), "Random Root");
        steps.add(() -> {
            beforeAndAfter[1] = rootId(mc);
            if (beforeAndAfter[1].equals(beforeAndAfter[0])) {
                throw new AssertionError("Root preview did not change");
            }
        });
        click(mc, w -> "townstead.origin.apply".equals(key(w)), "Apply Root");
        click(mc, w -> "gui.done".equals(key(w)), "Save villager");
        open(mc, () -> new VillagerEditorScreen(villager, self), 60);
        steps.add(() -> {
            if (!rootId(mc).equals(beforeAndAfter[1])) {
                throw new AssertionError("Applied Root did not survive reopening the editor");
            }
            McaGuiPlusMod.LOGGER.info("[dev capture] verified saved Root {}", beforeAndAfter[1]);
        });
        shot(mc, prefix + "applied_root");
    }

    private static String rootId(Minecraft mc) {
        EditorHost host = (EditorHost) mc.screen;
        var info = TownsteadCompat.rootInfo(host.villager());
        if (info == null) {
            throw new AssertionError("Root identity missing from the character sheet");
        }
        return info.id();
    }

    private static void chooseCatalogEntry(Minecraft mc, String page) {
        steps.add(() -> {
            if (!(mc.screen instanceof EditorHost host) || !page.equals(host.page())) {
                throw new AssertionError("Expected picker " + page);
            }
            var layout = EditorLayout.compute(mc.screen.width, mc.screen.height, EditorLayout.Kind.SELECTION,
                    false, true, true);
            var cells = CatalogOverlay.cells(layout.catalog, false, McaEditorAccess.filteredSelection(host.screen()).size(),
                    McaEditorAccess.selectionPage(host.screen()), McaEditorAccess.itemsPerPage(host.screen()));
            var rect = cells.get(cells.size() - 1).rect();
            host.screen().mouseClicked(rect.cx(), rect.cy(), 0);
            host.screen().mouseReleased(rect.cx(), rect.cy(), 0);
            waitTicks = 25;
        });
    }

    private static void checkReturn(Minecraft mc, String page) {
        steps.add(() -> {
            if (!(mc.screen instanceof EditorHost host) || !page.equals(host.page())) {
                throw new AssertionError("Expected return to " + page);
            }
            EditorLayout layout = EditorLayout.compute(mc.screen.width, mc.screen.height, EditorLayout.Kind.MAIN,
                    true, true, false);
            String[] pages = host.pages();
            for (int i = 0; i < pages.length; i++) {
                final String id = pages[i];
                var tile = layout.tile(i, pages.length);
                if (mc.screen.children().stream().noneMatch(w -> w instanceof PageTile t && id.equals(t.pageId())
                        && t.getX() == tile.x && t.getY() == tile.y)) {
                    throw new AssertionError("Missing or misplaced navigation tile " + id + " on " + page);
                }
            }
            McaGuiPlusMod.LOGGER.info("[dev capture] verified {} navigation tiles on return to {}", pages.length, page);
        });
    }

    private static String key(AbstractWidget w) {
        return w.getMessage().getContents() instanceof TranslatableContents tc ? tc.getKey() : null;
    }

    private static void click(Minecraft mc, Predicate<AbstractWidget> which, String what) {
        steps.add(() -> {
            if (mc.screen == null) {
                McaGuiPlusMod.LOGGER.warn("[dev capture] click {}: no screen", what);
                return;
            }
            for (GuiEventListener child : List.copyOf(mc.screen.children())) {
                if (child instanceof AbstractWidget w && w.visible && w.active && which.test(w)) {
                    double x = w.getX() + w.getWidth() / 2.0;
                    double y = w.getY() + w.getHeight() / 2.0;
                    boolean handled = mc.screen.mouseClicked(x, y, 0);
                    if (mc.screen != null) {
                        mc.screen.mouseReleased(x, y, 0);
                    }
                    McaGuiPlusMod.LOGGER.info("[dev capture] click {} at {},{} handled={} page={}", what, (int) x, (int) y, handled,
                            mc.screen instanceof EditorHost h ? h.page() : "-");
                    waitTicks = 25;
                    return;
                }
            }
            McaGuiPlusMod.LOGGER.warn("[dev capture] click {}: no matching widget", what);
        });
    }

    private static void checkReadingArea(Minecraft mc, int scale, String view) {
        steps.add(() -> {
            var layout = EditorLayout.compute(mc.screen.width, mc.screen.height, EditorLayout.Kind.MAIN, true, true, false);
            int bottom = layout.contentBottom;
            AbstractWidget pane = null;
            for (var child : mc.screen.children()) {
                if (!(child instanceof AbstractWidget w) || !w.visible) {
                    continue;
                }
                if (w.getX() >= layout.contentX && w.getX() < layout.contentX + EditorLayout.CONTENT_W
                        && w.getY() > layout.contentTop + 22 && w.getY() < layout.contentBottom) {
                    bottom = Math.min(bottom, w.getY() - 2);
                }
                if (w.getY() == layout.contentTop + 22 && w.getHeight() > 20) {
                    pane = w;
                }
            }
            if (pane == null || pane.getY() + pane.getHeight() != bottom) {
                throw new AssertionError(view + " pane did not reach its footer at " + bottom);
            }
            McaGuiPlusMod.LOGGER.info("[dev capture] {} viewport at scale {} is {} GUI pixels tall", view, scale, pane.getHeight());
        });
        shot(mc, "height_s" + scale + "_" + view);
    }

    /** The multi-Root fixture supplies custom gene tabs after the built-in Character tabs. */
    private static void checkGeneColumn(Minecraft mc, int scale) {
        steps.add(() -> {
            AbstractWidget strip = mc.screen.children().stream()
                    .filter(w -> w.getClass().getSimpleName().equals("CharacterTabStrip"))
                    .map(AbstractWidget.class::cast).findFirst().orElseThrow();
            double x = strip.getX() + strip.getWidth() - 14;
            double y = strip.getY() + strip.getHeight() / 2;
            for (int i = 0; i < 60; i++) {
                mc.screen.mouseScrolled(x, y, -1);
            }
            mc.screen.mouseClicked(x, y, 0);
            mc.screen.mouseReleased(x, y, 0);
            EditorLayout l = EditorLayout.compute(mc.screen.width, mc.screen.height, EditorLayout.Kind.MAIN, true, true, false);
            GuiEventListener column = mc.screen.children().stream()
                    .filter(w -> w.getClass().getSimpleName().equals("ControlColumn")).findFirst().orElseThrow();
            if (!column.isMouseOver(l.contentX + 1, l.contentBottom - 1)
                    || column.isMouseOver(l.contentX + 1, l.contentBottom)) {
                throw new AssertionError("Gene column hit area does not end at the panel bottom");
            }
        });
        shot(mc, "height_s" + scale + "_gene_column");
    }

    private static void buildScript(Minecraft mc) {
        if ("height".equals(System.getProperty("mcaguiplus.dev.tour"))) {
            for (int scale : new int[]{2, 4}) {
                steps.add(() -> setScale(mc, scale));
                open(mc, () -> new VillagerEditorScreen(villager, mc.player.getUUID()), 60);
                page(mc, "origins");
                checkReadingArea(mc, scale, "roots");
                click(mc, w -> "townstead.origin.tab_genes".equals(key(w)), "Genes tab");
                checkReadingArea(mc, scale, "genes");
                page(mc, "aspects");
                checkReadingArea(mc, scale, "aspects");
                if (Boolean.getBoolean("mcaguiplus.dev.geneColumn")) {
                    page(mc, "body");
                    checkGeneColumn(mc, scale);
                }
            }
            steps.add(mc::stop);
            return;
        }
        if ("clicks".equals(System.getProperty("mcaguiplus.dev.tour"))) {
            buildClickScript(mc);
            return;
        }
        UUID self = mc.player.getUUID();
        String[] scales = SCALES.split(",");
        for (String scaleText : scales) {
            int scale = Integer.parseInt(scaleText.trim());
            String p = "s" + scale + "_";
            steps.add(() -> setScale(mc, scale));
            if (villager != null) {
                open(mc, () -> new VillagerEditorScreen(villager, self), 60);
                shot(mc, p + "villager_general");
                for (String page : new String[]{"body", "clothing_style", "hair_style", "eyes", "personality", "traits", "debug",
                        "presets", "hair_advanced", "clothing", "hair", "skin", "hair_bangs"}) {
                    page(mc, page);
                    shot(mc, p + "villager_" + page);
                }
                page(mc, "general");
            }
            open(mc, () -> new VillagerEditorScreen(self, self), 60);
            shot(mc, p + "self_general");
            page(mc, "body");
            shot(mc, p + "self_body");
            open(mc, () -> new LimitedVillagerEditorScreen(self, self), 50);
            shot(mc, p + "limited");
            open(mc, () -> new DestinyScreen(self, true), 60);
            shot(mc, p + "destiny_general");
            page(mc, "body");
            shot(mc, p + "destiny_body");
            page(mc, "destiny");
            shot(mc, p + "destiny_locations");
            steps.add(() -> {
                invokeDeclared(mc.screen, DestinyScreen.class, "selectStory", "minecraft:village_plains");
                waitTicks = 20;
            });
            shot(mc, p + "destiny_story");
            if (villager != null) {
                open(mc, () -> new CombScreen(villager, self), 60);
                shot(mc, p + "comb");
                open(mc, () -> new NeedleScreen(villager, self), 60);
                shot(mc, p + "needle");
            }
            steps.add(() -> {
                mc.setScreen(null);
                waitTicks = 10;
            });
        }
        if (PACKS != null) {
            steps.add(() -> {
                var repo = mc.getResourcePackRepository();
                List<String> selected = new ArrayList<>(repo.getSelectedIds());
                for (String id : PACKS.split(",")) {
                    if (!selected.contains(id)) {
                        selected.add(id);
                    }
                }
                repo.setSelected(selected);
                mc.options.updateResourcePacks(repo);
                waitTicks = 240;
            });
            for (int scale : new int[]{2, 4}) {
                String p = "pack_s" + scale + "_";
                steps.add(() -> setScale(mc, scale));
                if (villager != null) {
                    open(mc, () -> new VillagerEditorScreen(villager, self), 60);
                    shot(mc, p + "villager_general");
                    for (String page : new String[]{"body", "hair_style", "traits", "origins", "clothing", "hair_bangs"}) {
                        page(mc, page);
                        shot(mc, p + "villager_" + page);
                    }
                }
                open(mc, () -> new DestinyScreen(self, true), 60);
                shot(mc, p + "destiny_general");
                page(mc, "destiny");
                shot(mc, p + "destiny_locations");
            }
        }
        steps.add(() -> {
            mc.setScreen(null);
            waitTicks = 10;
        });
        steps.add(mc::stop);
    }

    private static void open(Minecraft mc, Supplier<Screen> screen, int wait) {
        steps.add(() -> {
            mc.setScreen(screen.get());
            waitTicks = wait;
        });
    }

    private static void page(Minecraft mc, String page) {
        steps.add(() -> {
            if (mc.screen instanceof EditorHost host) {
                host.openPage(page);
            } else {
                McaGuiPlusMod.LOGGER.warn("[dev capture] {} is not an MCA GUI+ screen", mc.screen);
            }
            waitTicks = 25;
        });
    }

    private static void shot(Minecraft mc, String name) {
        steps.add(() -> {
            String page = mc.screen instanceof EditorHost host ? host.page() : "-";
            McaGuiPlusMod.LOGGER.info("[dev capture] shot {} ({} page={})", name, mc.screen == null ? "none" : mc.screen.getClass().getSimpleName(), page);
            File captureDir = new File(DIR);
            captureDir.mkdirs();
            Screenshot.grab(captureDir, name + ".png", mc.getMainRenderTarget(),
                    msg -> McaGuiPlusMod.LOGGER.info("[dev capture] {}", msg.getString()));
            waitTicks = 4;
        });
    }

    private static void setScale(Minecraft mc, int scale) {
        mc.options.guiScale().set(scale);
        mc.resizeDisplay();
        waitTicks = 20;
    }

    private static void command(Minecraft mc, String command) {
        if (mc.player != null) {
            mc.player.connection.sendCommand(command);
        }
    }

    private static UUID findVillager(Minecraft mc) {
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof VillagerEntityMCA) {
                return e.getUUID();
            }
        }
        return null;
    }

    private static void invokeDeclared(Object target, Class<?> owner, String name, Object... args) {
        try {
            for (Method m : owner.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                    m.setAccessible(true);
                    m.invoke(target, args);
                    return;
                }
            }
            McaGuiPlusMod.LOGGER.warn("[dev capture] {}.{} not found", owner.getSimpleName(), name);
        } catch (Exception e) {
            McaGuiPlusMod.LOGGER.error("[dev capture] {} failed", name, e);
        }
    }
}
