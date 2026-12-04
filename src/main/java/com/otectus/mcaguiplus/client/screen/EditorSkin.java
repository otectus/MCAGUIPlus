package com.otectus.mcaguiplus.client.screen;

import com.otectus.mcaguiplus.client.compat.McaEditorAccess;
import com.otectus.mcaguiplus.client.compat.TownsteadCompat;
import com.otectus.mcaguiplus.client.data.PageCatalog;
import com.otectus.mcaguiplus.client.theme.GuiTheme;
import com.otectus.mcaguiplus.client.theme.ThemeColor;
import com.otectus.mcaguiplus.config.McaGuiPlusConfig;
import forge.net.conczin.mca.client.gui.widget.ClothingLockButtonWidget;
import forge.net.conczin.mca.client.gui.widget.ToggleableTextureButtonWidget;
import forge.net.conczin.mca.entity.VillagerEntityMCA;
import forge.net.conczin.mca.entity.VillagerLike;
import forge.net.conczin.mca.resources.data.skin.LayeredHair;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.LiteralContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The MCA GUI+ presentation for one of MCA's editor screens.
 * <p>
 * <b>How MCA's pages are kept intact.</b> Every page is still built by MCA's own {@code setPage} (and every mixin
 * other mods inject into it, notably Townstead's). Those builders place widgets relative to {@code width/2} and
 * {@code height/2}, so while they run the screen reports a <i>virtual frame</i>: a size whose centre puts MCA's
 * 175 px control column inside the editor panel. The dock and stage replace MCA's main navigation and preview.
 * Picker entries use the same responsive cell for their background, model, hover and click. MCA retains ownership
 * of filtering, paging, appearance changes and server synchronization.
 */
public final class EditorSkin {
    private static final ResourceLocation MCA_BANNER = new ResourceLocation("mca", "textures/banner.png");
    private static final String ALIAS_PREFIX = "mcaguiplus:";
    /** Inset of the dark well behind MCA's column from the panel edge (clears 4-6 px theme frames). */
    private static final int WELL_INSET = 5;
    record Frame(int w, int h) {
        int cx() { return w / 2; }
        int cy() { return h / 2; }
    }

    private static final Frame OFFSCREEN = new Frame(-400000, -400000);

    // Townstead constructs its own widgets. Expose the panel bottom only during its synchronous page build.
    private static final ThreadLocal<EditorLayout> BUILDING_LAYOUT = new ThreadLocal<>();

    public static int pageHeight(int nativeHeight) {
        EditorLayout layout = BUILDING_LAYOUT.get();
        return layout == null ? nativeHeight : availableHeight(layout.contentTop, nativeHeight);
    }

    public static int availableHeight(int top, int nativeHeight) {
        EditorLayout layout = BUILDING_LAYOUT.get();
        return layout == null || layout.kind != EditorLayout.Kind.MAIN
                ? nativeHeight : Math.max(1, layout.contentBottom - top);
    }

    private final EditorHost host;
    private final EditorPreview preview = new EditorPreview();
    private final CharacterSheet sheet = new CharacterSheet();
    private final CatalogOverlay catalog = new CatalogOverlay();
    private final Set<GuiEventListener> chrome = Collections.newSetFromMap(new IdentityHashMap<>());

    @Nullable
    private EditorLayout layout;
    @Nullable
    private Frame builtFrame;
    @Nullable
    private String arrangedPage;
    @Nullable
    private EditBox search;
    @Nullable
    private Button pickerDone;
    @Nullable
    private Component characterPageTitle;
    private boolean inSuperRender;
    private int frameDepth;
    private int realW;
    private int realH;
    private boolean rebuilding;
    private int lastMouseX;
    private int lastMouseY;

    public EditorSkin(EditorHost host) {
        this.host = host;
    }

    public boolean inSuperRender() {
        return inSuperRender;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Page planning
    // ------------------------------------------------------------------------------------------------------------

    static boolean isPickerPage(String page) {
        if (page == null) {
            return false;
        }
        if (page.equals("clothing") || page.equals("hair") || page.equals("skin")) {
            return true;
        }
        return page.startsWith("hair_") && LayeredHair.Category.byNameOrNull(page.substring("hair_".length())) != null;
    }

    private EditorLayout.Kind kindOf(String page) {
        if (isPickerPage(page)) {
            return EditorLayout.Kind.SELECTION;
        }
        if (host.type() == EditorHost.Type.DESTINY && ("destiny".equals(page) || "story".equals(page))) {
            return EditorLayout.Kind.NARRATIVE;
        }
        return EditorLayout.Kind.MAIN;
    }

    private EditorLayout layoutFor(String page) {
        EditorLayout.Kind kind = kindOf(page);
        boolean extra = kind == EditorLayout.Kind.SELECTION && ("clothing".equals(page) || "hair".equals(page));
        return EditorLayout.compute(realWidth(), realHeight(), kind, hasNavigation(page), McaGuiPlusConfig.SHOW_CHARACTER_SHEET.get(), extra);
    }

    /** MCA consults its page field. Query for the destination before MCA consumes the previous page. */
    private boolean hasNavigation(String destination) {
        String previous = host.page();
        host.setPageField(destination);
        try {
            return host.pageNav() && host.pages().length > 0;
        } catch (RuntimeException e) {
            return false;
        } finally {
            host.setPageField(previous);
        }
    }

    /** The frame MCA builds a page in. */
    private Frame buildFrame(String page, EditorLayout l) {
        switch (l.kind) {
            case SELECTION -> {
                return new Frame(l.catalog.cx() * 2, l.catalog.cy() * 2);
            }
            case NARRATIVE -> {
                int cy = "story".equals(page) ? l.narrative.cy() : l.narrative.cy() - 20;
                return new Frame(l.narrative.cx() * 2, cy * 2);
            }
            default -> {
                if (host.type() == EditorHost.Type.DESTINY && "general".equals(page)) {
                    return new Frame((l.contentX + EditorLayout.CONTENT_W / 2) * 2, (l.contentTop + 40) * 2);
                }
                if (host.type() == EditorHost.Type.LIMITED) {
                    return new Frame(l.contentX * 2, (l.contentTop + 62) * 2);
                }
                return new Frame(l.contentX * 2, (l.contentTop + 80) * 2);
            }
        }
    }

    /** The frame MCA draws in: the build frame, except main pages centre Townstead's particle box on the stage. */
    private Frame renderFrame(String page, EditorLayout l, Frame built) {
        if (l.kind == EditorLayout.Kind.NARRATIVE || l.stage.isEmpty()) {
            return built;
        }
        if (host.type() == EditorHost.Type.LIMITED || host.type() == EditorHost.Type.DESTINY && "general".equals(page)) {
            return built;
        }
        if ("presets".equals(page) || "loading".equals(page)) {
            return built;
        }
        return new Frame((l.stage.cx() + EditorLayout.CONTENT_W / 2) * 2, l.stage.cy() * 2);
    }

    private Frame eventFrame(EditorLayout l, Frame built) {
        return l.kind == EditorLayout.Kind.SELECTION ? built : OFFSCREEN;
    }

    private <T> T withFrame(Frame f, Supplier<T> body) {
        Screen s = host.screen();
        int ow = s.width;
        int oh = s.height;
        if (frameDepth == 0) {
            realW = ow;
            realH = oh;
        }
        frameDepth++;
        s.width = f.w();
        s.height = f.h();
        try {
            return body.get();
        } finally {
            frameDepth--;
            s.width = ow;
            s.height = oh;
        }
    }

    /**
     * The screen's true size. Page changes can start while a virtual frame is applied (a dock tile, arrow or MCA tab
     * is clicked during the event frame), and laying out against the frame would build the page for a bogus window.
     */
    private int realWidth() {
        return frameDepth > 0 ? realW : host.screen().width;
    }

    private int realHeight() {
        return frameDepth > 0 ? realH : host.screen().height;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Building
    // ------------------------------------------------------------------------------------------------------------

    public void setPage(String page) {
        EditorLayout l = layoutFor(page);
        Frame f = buildFrame(page, l);
        arrangedPage = null;
        EditorLayout previous = BUILDING_LAYOUT.get();
        BUILDING_LAYOUT.set(l);
        try {
            withFrame(f, () -> {
                host.superSetPage(page);
                return null;
            });
        } finally {
            if (previous == null) {
                BUILDING_LAYOUT.remove();
            } else {
                BUILDING_LAYOUT.set(previous);
            }
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != host.screen()) {
            return; // the page closed the screen (Destiny without teleport, Comb/Needle done)
        }
        String now = host.page();
        if (now == null) {
            return;
        }
        if (!now.equals(page)) {
            if (now.equals(arrangedPage)) {
                return; // a nested setPage (Townstead, Destiny's single location) already arranged the final page
            }
            EditorLayout nl = layoutFor(now);
            Frame nf = buildFrame(now, nl);
            if (!nf.equals(f) && !rebuilding) {
                // A subclass redirected to a page of another kind (Comb/Needle open their picker): rebuild it in its frame.
                rebuilding = true;
                try {
                    host.openPage(now);
                } finally {
                    rebuilding = false;
                }
                return;
            }
            l = nl;
        }
        layout = l;
        builtFrame = f;
        arrange(now, l, f);
        arrangedPage = now;
    }

    private void arrange(String page, EditorLayout l, Frame f) {
        for (GuiEventListener old : new ArrayList<>(chrome)) {
            host.removeChild(old);
        }
        chrome.clear();
        search = null;
        pickerDone = null;
        characterPageTitle = TownsteadCompat.characterPageTitle(host.villager(), page);

        List<AbstractWidget> widgets = new ArrayList<>();
        for (GuiEventListener child : host.childList()) {
            if (child instanceof AbstractWidget w) {
                widgets.add(w);
            }
        }
        switch (l.kind) {
            case SELECTION -> arrangePicker(page, l, f, widgets);
            case NARRATIVE -> {}
            default -> arrangeMain(page, l, f, widgets);
        }
        addChrome(page, l);
    }

    private void arrangeMain(String page, EditorLayout l, Frame f, List<AbstractWidget> widgets) {
        AbstractWidget done = null;
        AbstractWidget presets = null;
        AbstractWidget export = null;
        List<AbstractWidget> strays = new ArrayList<>();
        for (AbstractWidget w : widgets) {
            String key = key(w);
            String literal = literal(w);
            if (key != null && key.startsWith("gui.villager_editor.page.") && w.getY() == f.cy() - 105) {
                host.removeChild(w); // replaced by the dock
            } else if (w.getY() == f.cy() + 75 && w.getX() < f.cx() && w.getWidth() <= 32
                    && (w instanceof ToggleableTextureButtonWidget || "-".equals(literal) || "+".equals(literal)
                    || "<".equals(literal) || ">".equals(literal))) {
                host.removeChild(w); // MCA's preview row; the stage has its own controls
            } else if ("gui.done".equals(key) || "gui.button.accept".equals(key)) {
                done = w;
            } else if ("gui.mca.presets".equals(key)) {
                presets = w;
            } else if ("gui.mca.export_skin".equals(key) || "gui.mca.quick_export".equals(key)) {
                export = w;
            } else if (w.getX() + w.getWidth() <= l.contentX - 2 && w.getX() >= f.cx() - EditorLayout.CONTENT_W - 10) {
                strays.add(w); // something added to MCA's old preview column (Townstead's UUID line)
            }
        }

        if (done == null && host.type() == EditorHost.Type.LIMITED) {
            done = host.addChrome(Button.builder(Component.translatable("gui.done"), b -> host.syncAndClose()).build());
            chrome.add(done);
        }
        List<AbstractWidget> row = new ArrayList<>();
        if (presets != null) {
            row.add(presets);
        }
        if (export != null && export.visible) {
            row.add(export);
        }
        if (done != null) {
            if (!l.sheetRow.isEmpty()) {
                place(done, l.sheetRow);
            } else {
                row.add(done);
            }
        }
        for (int i = 0; i < row.size(); i++) {
            place(row.get(i), EditorLayout.slot(l.editorRow, i, row.size()));
        }

        if (!l.stage.isEmpty()) {
            // Stack them under the stage badges, above the figure's head, in MCA's order.
            int y = l.stage.y + 22;
            strays.sort(Comparator.comparingInt(AbstractWidget::getY));
            for (AbstractWidget w : strays) {
                int ww = Math.min(w.getWidth(), l.stage.w - 8);
                w.setX(l.stage.cx() - ww / 2);
                w.setY(y);
                w.setWidth(ww);
                y += w.getHeight() + 2;
            }
        }
    }

    private void arrangePicker(String page, EditorLayout l, Frame f, List<AbstractWidget> widgets) {
        List<AbstractWidget> previewRow = new ArrayList<>();
        AbstractWidget lock = null;
        AbstractWidget prev = null;
        AbstractWidget next = null;
        AbstractWidget counter = null;
        AbstractWidget done = null;
        AbstractWidget library = null;
        AbstractWidget advanced = null;
        int pagingY = f.cy() + 85;
        for (AbstractWidget w : widgets) {
            String key = key(w);
            String literal = literal(w);
            if (w instanceof EditBox box && ("gui.villager_editor.search".equals(key) || w.getY() == f.cy() - 100)) {
                search = box;
            } else if ("gui.villager_editor.masculine".equals(key)) {
                place(w, l.genderA);
            } else if ("gui.villager_editor.feminine".equals(key)) {
                place(w, l.genderB);
            } else if (w instanceof ClothingLockButtonWidget) {
                lock = w;
            } else if (w.getY() == f.cy() - 78 && w.getWidth() <= 32) {
                previewRow.add(w);
            } else if (w.getY() == pagingY && "<<".equals(literal)) {
                prev = w;
            } else if (w.getY() == pagingY && ">>".equals(literal)) {
                next = w;
            } else if (w.getY() == pagingY && w.getX() == f.cx() - 30) {
                counter = w;
            } else if ("gui.button.done".equals(key)) {
                done = w;
                if (w instanceof Button button) {
                    pickerDone = button;
                }
            } else if ("gui.button.library".equals(key)) {
                library = w;
            } else if ("gui.villager_editor.advancedHair".equals(key)) {
                advanced = w;
            }
        }

        if (search != null) {
            EditorLayout.Rect r = l.search;
            search.setBordered(false);
            search.setX(r.x + 4);
            search.setY(r.y + (r.h - 8) / 2);
            search.setWidth(Math.max(8, r.w - 8));
            search.setHeight(9);
            search.setTextColor(GuiTheme.get().color(ThemeColor.FIELD_TEXT));
            search.setHint(Component.translatable("gui.mcaguiplus.search.hint").withStyle(s -> s.withColor(GuiTheme.get().color(ThemeColor.FIELD_HINT) & 0xFFFFFF)));
        }
        AbstractWidget header = advanced != null ? advanced : library;
        AbstractWidget footerExtra = advanced != null ? library : null;
        if (header != null && !l.extraBtn.isEmpty()) {
            place(header, l.extraBtn);
        } else if (header != null) {
            footerExtra = header;
        }

        EditorLayout.Rect foot = l.footer;
        boolean tight = foot.w < 430;
        int bw = tight ? 18 : 22;
        int x = foot.x;
        previewRow.sort(Comparator.comparingInt(AbstractWidget::getX));
        for (AbstractWidget w : previewRow) {
            place(w, new EditorLayout.Rect(x, foot.y, bw, 20));
            x += bw + 2;
        }
        if (lock != null) {
            x += 2;
            place(lock, new EditorLayout.Rect(x, foot.y, 20, 20));
            x += 22;
        }
        int rightEdge = foot.right();
        int doneW = tight ? 52 : 64;
        if (done != null) {
            place(done, new EditorLayout.Rect(rightEdge - doneW, foot.y, doneW, 20));
            rightEdge -= doneW + 3;
        }
        if (footerExtra != null) {
            place(footerExtra, new EditorLayout.Rect(rightEdge - doneW, foot.y, doneW, 20));
            rightEdge -= doneW + 3;
        }
        int arrowW = tight ? 20 : 26;
        int counterW = tight ? 44 : 60;
        int pagingW = arrowW * 2 + counterW + 4;
        int px = Math.max(x + 6, Math.min(foot.cx() - pagingW / 2, rightEdge - 6 - pagingW));
        if (prev != null) {
            place(prev, new EditorLayout.Rect(px, foot.y, arrowW, 20));
        }
        if (counter != null) {
            place(counter, new EditorLayout.Rect(px + arrowW + 2, foot.y, counterW, 20));
        }
        if (next != null) {
            place(next, new EditorLayout.Rect(px + arrowW + counterW + 4, foot.y, arrowW, 20));
        }
    }

    private void addChrome(String page, EditorLayout l) {
        if (!l.stageRow.isEmpty()) {
            Button spin = Button.builder(spinLabel(), b -> {
                        preview.toggleSpin();
                        b.setMessage(spinLabel());
                    })
                    .tooltip(Tooltip.create(Component.translatable("gui.mcaguiplus.preview.spin.tooltip")))
                    .build();
            Button follow = Button.builder(followLabel(), b -> {
                        preview.toggleFollow();
                        b.setMessage(followLabel());
                    })
                    .tooltip(Tooltip.create(Component.translatable("gui.mcaguiplus.preview.follow.tooltip")))
                    .build();
            Button reset = Button.builder(Component.translatable("gui.mcaguiplus.preview.reset"), b -> preview.reset())
                    .tooltip(Tooltip.create(Component.translatable("gui.mcaguiplus.preview.reset.tooltip")))
                    .build();
            AbstractWidget[] row = {spin, follow, reset};
            for (int i = 0; i < row.length; i++) {
                place(row[i], EditorLayout.slot(l.stageRow, i, row.length));
                chrome.add(host.addChrome(row[i]));
            }
        }
        if (l.kind != EditorLayout.Kind.MAIN || l.tiles.isEmpty()) {
            return;
        }
        String[] pages = host.pages();
        for (int i = 0; i < pages.length; i++) {
            EditorLayout.Rect r = l.tile(i, pages.length);
            if (r.isEmpty() || (!l.dockMode && r.bottom() > l.tiles.bottom())) {
                continue;
            }
            String p = pages[i];
            boolean selected = McaEditorAccess.isMainPageSelected(host.screen(), p, page);
            chrome.add(host.addChrome(new PageTile(r.x, r.y, r.w, r.h, p, selected, this::openPage)));
        }
        if (!l.leftArrow.isEmpty()) {
            chrome.add(host.addChrome(new GlyphButton(l.leftArrow.x, l.leftArrow.y, l.leftArrow.w, l.leftArrow.h,
                    "glyph_left", Component.translatable("gui.mcaguiplus.nav.previous"), b -> stepPage(-1))));
            chrome.add(host.addChrome(new GlyphButton(l.rightArrow.x, l.rightArrow.y, l.rightArrow.w, l.rightArrow.h,
                    "glyph_right", Component.translatable("gui.mcaguiplus.nav.next"), b -> stepPage(1))));
        }
    }

    private void openPage(String p) {
        preview.noteEdit();
        host.openPage(p);
    }

    private int selectedPageIndex() {
        String[] pages = host.pages();
        String page = host.page();
        for (int i = 0; i < pages.length; i++) {
            if (McaEditorAccess.isMainPageSelected(host.screen(), pages[i], page)) {
                return i;
            }
        }
        return -1;
    }

    private void stepPage(int delta) {
        String[] pages = host.pages();
        if (pages.length == 0) {
            return;
        }
        int i = selectedPageIndex();
        int next = i < 0 ? 0 : Math.floorMod(i + delta, pages.length);
        host.openPage(pages[next]);
    }

    private static void place(AbstractWidget w, EditorLayout.Rect r) {
        if (r.isEmpty()) {
            return;
        }
        w.setX(r.x);
        w.setY(r.y);
        w.setWidth(r.w);
        w.setHeight(r.h);
    }

    private Component spinLabel() {
        return Component.translatable(preview.spin() ? "gui.mcaguiplus.preview.spin.on" : "gui.mcaguiplus.preview.spin.off");
    }

    private Component followLabel() {
        return Component.translatable(preview.followMouse() ? "gui.mcaguiplus.preview.follow.on" : "gui.mcaguiplus.preview.follow.off");
    }

    @Nullable
    private static String key(AbstractWidget w) {
        return w.getMessage().getContents() instanceof TranslatableContents tc ? tc.getKey() : null;
    }

    @Nullable
    private static String literal(AbstractWidget w) {
        return w.getMessage().getContents() instanceof LiteralContents lc ? lc.text() : null;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------------------------------------------------

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        EditorLayout l = layout;
        Frame built = builtFrame;
        String page = host.page();
        Screen s = host.screen();
        if (l == null || built == null || page == null || l.screenW != Math.max(320, s.width) || l.screenH != Math.max(200, s.height)) {
            host.vanillaBackground(g);
            host.superRender(g, mouseX, mouseY, partialTick);
            return;
        }
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        Font font = Minecraft.getInstance().font;
        GuiTheme theme = GuiTheme.get();

        if (!theme.draw(g, "background", 0, 0, s.width, s.height)) {
            host.vanillaBackground(g);
        }
        renderHeader(g, font, l, page);
        if (!l.dock.isEmpty()) {
            GuiRenderUtils.sprite(g, "dock", l.dock);
            if (l.kind == EditorLayout.Kind.MAIN) {
                int i = selectedPageIndex();
                int n = host.pages().length;
                if (n > 0 && i >= 0) {
                    String counter = (i + 1) + " / " + n;
                    int right = l.dock.right() - 10;
                    GuiRenderUtils.text(g, font, counter, right - font.width(counter), l.dock.cy() - font.lineHeight / 2 + 1, ThemeColor.COUNTER);
                }
            }
        }
        if (!l.rail.isEmpty()) {
            GuiRenderUtils.sprite(g, "rail", l.rail);
        }

        switch (l.kind) {
            case SELECTION -> {
                catalog.prepare(host.screen(), host.villager(), page, l.catalog);
                int hovered = catalog.indexAt(mouseX, mouseY);
                McaEditorAccess.setHoveredSelection(host.screen(), hovered);
                renderPickerStage(g, font, l, page, mouseX, mouseY);
                GuiRenderUtils.sprite(g, "catalog", l.catalog);
                if (l.dock.isEmpty()) {
                    // Short windows: the picker controls sit in a footer; back it so the HUD hotbar does not show through.
                    GuiRenderUtils.sprite(g, "dock", l.footer.x - 3, l.footer.y - 3, l.footer.w + 6, l.footer.h + 6);
                }
                if (search != null) {
                    theme.draw(g, search.isFocused() ? "field_focused" : "field", l.search.x, l.search.y, l.search.w, l.search.h);
                }
                catalog.renderUnder(g, font, l.catalog, hovered);
                renderCatalogEntries(g, page, mouseX, mouseY, hovered);
            }
            case NARRATIVE -> {
                GuiRenderUtils.sprite(g, "narrative", l.narrative);
                GuiRenderUtils.sprite(g, "narrative_well", l.narrative.inset(WELL_INSET));
                renderStage(g, font, l, page, mouseX, mouseY);
            }
            default -> {
                renderStage(g, font, l, page, mouseX, mouseY);
                renderEditorPanel(g, font, l, page);
                if (!l.sheet.isEmpty() && !"loading".equals(page)) {
                    sheet.render(g, font, l.sheet, sheetData(), mouseX, mouseY);
                } else if (!l.sheet.isEmpty()) {
                    GuiRenderUtils.sprite(g, "sheet", l.sheet);
                }
            }
        }

        String alias = renderAlias(page);
        Frame rf = renderFrame(page, l, built);
        inSuperRender = true;
        if (alias != null) {
            host.setPageField(alias);
        }
        try {
            withFrame(rf, () -> {
                host.superRender(g, mouseX, mouseY, partialTick);
                return null;
            });
        } finally {
            if (alias != null && alias.equals(host.page())) {
                host.setPageField(page);
            }
            inSuperRender = false;
        }

        if (l.kind == EditorLayout.Kind.SELECTION) {
            catalog.renderOver(g);
        } else if (!l.sheet.isEmpty()) {
            sheet.renderTooltip(g, font, mouseX, mouseY, s.width);
        }
    }

    /** A stand-in page name while MCA draws, hiding decorations this layout replaces (Destiny banner, loading text). */
    @Nullable
    private String renderAlias(String page) {
        if (isPickerPage(page)) {
            return ALIAS_PREFIX + "catalog";
        }
        if ("loading".equals(page)) {
            return ALIAS_PREFIX + "loading";
        }
        if (host.type() == EditorHost.Type.DESTINY && "general".equals(page)) {
            return ALIAS_PREFIX + "destiny_general";
        }
        return null;
    }

    private void renderHeader(GuiGraphics g, Font font, EditorLayout l, String page) {
        GuiRenderUtils.sprite(g, "header", l.header);
        Component title = pageTitle(page).copy().withStyle(ChatFormatting.BOLD);
        Component subtitle = subtitle();
        int ty = l.title.y + (l.title.h - font.lineHeight) / 2 + 1;
        int maxW = l.title.w;
        boolean banner = host.type() == EditorHost.Type.DESTINY && l.kind != EditorLayout.Kind.SELECTION && l.header.h >= 22;
        if (banner) {
            int bh = l.header.h - 6;
            int bw = bh * 2;
            if (l.header.w - maxW >= bw + 8 || maxW > bw + 120) {
                g.blit(MCA_BANNER, l.header.right() - bw - 6, l.header.y + 3, bw, bh, 0, 0, 1024, 512, 1024, 512);
                maxW = Math.min(maxW, l.header.right() - bw - 12 - l.title.x);
            }
        }
        int titleW = font.width(title);
        GuiRenderUtils.text(g, font, GuiRenderUtils.truncate(font, title, maxW), l.title.x, ty, ThemeColor.TITLE);
        int subX = l.title.x + titleW + 10;
        if (!subtitle.getString().isEmpty() && subX + 30 < l.title.x + maxW) {
            GuiRenderUtils.text(g, font, GuiRenderUtils.truncate(font, subtitle, l.title.x + maxW - subX), subX, ty, ThemeColor.SUBTITLE);
        }
    }

    private void renderEditorPanel(GuiGraphics g, Font font, EditorLayout l, String page) {
        GuiRenderUtils.sprite(g, "editor", l.editor);
        // MCA and its add-ons draw white text in this column (they expect a dark backdrop), so it sits in a dark well.
        int wellTop = Math.max(l.editor.y + WELL_INSET, l.contentTop - 3);
        GuiRenderUtils.sprite(g, "editor_well", l.editor.x + WELL_INSET, wellTop, l.editor.w - WELL_INSET * 2, l.editor.bottom() - WELL_INSET - wellTop);
        if (l.editorTitle) {
            int x = l.editor.x + EditorLayout.EDITOR_PAD_X;
            int y = l.editor.y + EditorLayout.EDITOR_PAD_Y;
            int w = l.editor.w - EditorLayout.EDITOR_PAD_X * 2;
            String main = mainPage();
            GuiRenderUtils.renderIcon(g, PageCatalog.icon(main != null ? main : page), x, y + 1);
            Component t = pageTitle(page).copy().withStyle(ChatFormatting.BOLD);
            GuiRenderUtils.text(g, font, GuiRenderUtils.truncate(font, t, w - 22), x + 20, y + 5, ThemeColor.HEADING);
            GuiRenderUtils.sprite(g, "divider", x, y + 19, w, GuiTheme.get().spriteHeight("divider", 2));
        }
        if ("loading".equals(page)) {
            Component t = Component.translatable("gui.loading");
            GuiRenderUtils.centeredText(g, font, t, l.editor.cx(), l.editor.cy() - font.lineHeight / 2, ThemeColor.TEXT_MUTED);
        }
        if (host.type() == EditorHost.Type.DESTINY && "general".equals(page)) {
            Component q = Component.translatable("gui.destiny.whoareyou");
            g.pose().pushPose();
            g.pose().translate(l.contentX + EditorLayout.CONTENT_W / 2.0F, l.contentTop + 10, 0.0F);
            g.pose().scale(1.5F, 1.5F, 1.0F);
            GuiTheme theme = GuiTheme.get();
            g.drawString(font, q, -font.width(q) / 2, 0, theme.color(ThemeColor.DESTINY_TITLE), theme.textShadow());
            g.pose().popPose();
        }
    }

    private void renderStage(GuiGraphics g, Font font, EditorLayout l, String page, int mouseX, int mouseY) {
        if (l.stage.isEmpty()) {
            return;
        }
        if ("loading".equals(page)) {
            preview.render(g, font, l.stage, null, null, null, null, null, mouseX, mouseY);
            return;
        }
        LivingEntity subject = host.villager();
        LivingEntity compare = null;
        Component[] labels = null;
        Component ageBadge = host.villager().getAgeState().getName();
        Component hint = null;
        Minecraft mc = Minecraft.getInstance();
        if ("presets".equals(page) && McaEditorAccess.hasPresetPreview(host.screen())) {
            compare = host.visualization();
            labels = new Component[]{Component.translatable("gui.mca.presets.original"), Component.translatable("gui.mca.presets.preview")};
        } else if (host.editingSelf()) {
            ageBadge = null;
            boolean useModel = false;
            try {
                useModel = host.usePlayerModel();
            } catch (RuntimeException ignored) {
            }
            if (useModel && mc.player != null) {
                subject = mc.player;
            }
            VillagerLike.PlayerModel model = safeModel();
            if (model != VillagerLike.PlayerModel.VILLAGER && host.type() != EditorHost.Type.LIMITED) {
                hint = Component.translatable("gui.villager_editor.model_hint");
            }
        }
        preview.render(g, font, l.stage, subject, compare, labels, ageBadge, hint, mouseX, mouseY);
    }

    /**
     * Picker pages: the stage shows the villager wearing the hovered entry (MCA's own preview entity, reset from the
     * villager first, exactly as MCA prepares each grid cell), or the villager as is when nothing is hovered.
     */
    private void renderPickerStage(GuiGraphics g, Font font, EditorLayout l, String page, int mouseX, int mouseY) {
        if (l.stage.isEmpty()) {
            return;
        }
        VillagerEntityMCA villager = host.villager();
        LivingEntity subject = villager;
        Component badge = villager.getAgeState().getName();
        Component hint = Component.translatable("gui.mcaguiplus.preview.hover_hint");
        int hovered = McaEditorAccess.hoveredSelection(host.screen());
        List<String> selection = McaEditorAccess.filteredSelection(host.screen());
        if (hovered >= 0 && hovered < selection.size()) {
            String id = selection.get(hovered);
            VillagerEntityMCA vis = host.visualization();
            resetVisualization(vis);
            wear(vis, page, id);
            subject = vis;
            badge = Component.translatable("gui.mcaguiplus.preview.trying");
            hint = Component.literal(PageCatalog.prettify(id));
        }
        preview.render(g, font, l.stage, subject, null, null, badge, hint, mouseX, mouseY);
    }

    private void resetVisualization(VillagerEntityMCA vis) {
        VillagerEntityMCA villager = host.villager();
        CompoundTag data = new CompoundTag();
        villager.addAdditionalSaveData(data);
        vis.readAdditionalSaveDataForEditor(data);
        vis.setAge(villager.getAge());
        vis.refreshDimensions();
    }

    private void wear(VillagerEntityMCA vis, String page, String id) {
        switch (page) {
            case "clothing" -> vis.setClothes(id);
            case "skin" -> vis.setSkin(id);
            case "hair" -> host.applyHairStyleTo(vis, id);
            default -> {
                vis.setHair("");
                vis.setLayeredHair(McaEditorAccess.layeredCategory(host.screen()), id);
            }
        }
    }

    private void renderCatalogEntries(GuiGraphics graphics, String page, int mouseX, int mouseY, int hovered) {
        VillagerEntityMCA vis = host.visualization();
        resetVisualization(vis);
        List<String> entries = McaEditorAccess.filteredSelection(host.screen());
        boolean layered = page.startsWith("hair_");
        float rotation = layered && McaEditorAccess.layeredCategory(host.screen()) == LayeredHair.Category.BACK ? 180 : 0;
        for (CatalogOverlay.Cell cell : catalog.visibleCells()) {
            EditorLayout.Rect r = cell.rect().inset(2);
            wear(vis, page, entries.get(cell.index()));
            int size = Math.max(1, Math.min(r.w, Math.round(r.h * (layered ? 0.38F : 0.44F))));
            if (cell.index() == hovered) {
                size += 3;
            }
            McaEditorAccess.renderPreview(host.screen(), graphics, r.x, r.y, r.right(), r.bottom(),
                    size, mouseX, mouseY, vis, rotation);
        }
    }

    private VillagerLike.PlayerModel safeModel() {
        try {
            return host.selectedPlayerModel();
        } catch (RuntimeException e) {
            return VillagerLike.PlayerModel.VILLAGER;
        }
    }

    private CharacterSheet.Data sheetData() {
        Component name;
        try {
            name = host.screen().getName();
        } catch (RuntimeException e) {
            name = Component.empty();
        }
        return new CharacterSheet.Data(name == null ? Component.empty() : name, host.villager(), host.editingSelf(),
                host.villagerData(), safeModel());
    }

    @Nullable
    private String mainPage() {
        int i = selectedPageIndex();
        String[] pages = host.pages();
        return i >= 0 && i < pages.length ? pages[i] : null;
    }

    private Component pageTitle(String page) {
        Language lang = Language.getInstance();
        if (isPickerPage(page)) {
            if (page.startsWith("hair_")) {
                String layer = "gui.villager_editor.hair_layer_display." + page.substring(5);
                Component name = lang.has(layer) ? Component.translatable(layer) : Component.literal(PageCatalog.prettify(page.substring(5)));
                return Component.translatable("gui.mcaguiplus.title.pick.layer", name);
            }
            return Component.translatable("gui.mcaguiplus.title.pick." + page);
        }
        if (host.type() == EditorHost.Type.DESTINY) {
            switch (page) {
                case "general" -> {
                    return Component.translatable("gui.mcaguiplus.title.destiny");
                }
                case "destiny" -> {
                    return Component.translatable("gui.destiny.journey");
                }
                case "story" -> {
                    return Component.translatable("gui.mcaguiplus.title.story");
                }
                default -> {
                }
            }
        }
        switch (page) {
            case "presets" -> {
                return Component.translatable("gui.mca.presets");
            }
            case "loading" -> {
                return Component.translatable("gui.loading");
            }
            case "hair_advanced" -> {
                return Component.translatable("gui.villager_editor.advancedHair");
            }
            default -> {
            }
        }
        if (characterPageTitle != null) {
            return characterPageTitle;
        }
        String sub = "gui.villager_editor.subpage." + page;
        if (!"body".equals(page) && lang.has(sub)) {
            String main = mainPage();
            Component parent = PageCatalog.title(main != null ? main : "body");
            return Component.translatable("gui.mcaguiplus.title.subpage", parent, Component.translatable(sub));
        }
        return PageCatalog.title(page);
    }

    private Component subtitle() {
        return switch (host.type()) {
            case DESTINY -> Component.translatable("gui.mcaguiplus.subtitle.destiny");
            case COMB -> Component.translatable("item.mca.comb");
            case NEEDLE -> Component.translatable("item.mca.needle_and_thread");
            case LIMITED -> Component.translatable("gui.mcaguiplus.subtitle.self");
            default -> {
                MutableComponent base = Component.translatable(host.editingSelf() ? "gui.mcaguiplus.subtitle.self" : "gui.villager_editor.title");
                Component name = Component.empty();
                try {
                    name = host.screen().getName();
                } catch (RuntimeException ignored) {
                }
                if (name != null && !name.getString().isBlank() && !host.editingSelf()) {
                    yield Component.translatable("gui.mcaguiplus.subtitle.named", base, name);
                }
                yield base;
            }
        };
    }

    // ------------------------------------------------------------------------------------------------------------
    // Input
    // ------------------------------------------------------------------------------------------------------------

    private boolean overChild(double mouseX, double mouseY) {
        for (GuiEventListener c : host.childList()) {
            if (c.isMouseOver(mouseX, mouseY)) {
                return true;
            }
        }
        return false;
    }

    private boolean stageActive(EditorLayout l) {
        return !l.stage.isEmpty();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        EditorLayout l = layout;
        Frame built = builtFrame;
        if (l == null || built == null) {
            return host.superMouseClicked(mouseX, mouseY, button);
        }
        if (l.kind == EditorLayout.Kind.SELECTION) {
            catalog.prepare(host.screen(), host.villager(), host.page(), l.catalog);
            McaEditorAccess.setHoveredSelection(host.screen(), catalog.indexAt(mouseX, mouseY));
        }
        if (search != null && search.isFocused() && !search.isMouseOver(mouseX, mouseY)
                && !l.search.contains(mouseX, mouseY)) {
            search.setFocused(false);
            if (host.focused() == search) {
                host.focus(null);
            }
        }
        if (search != null && l.search.contains(mouseX, mouseY) && !search.isMouseOver(mouseX, mouseY)) {
            host.focus(search);
            search.setFocused(true);
            return true;
        }
        if (stageActive(l) && button == 0 && l.stage.contains(mouseX, mouseY) && !overChild(mouseX, mouseY)) {
            return preview.startDrag(mouseX);
        }
        if (!l.sheet.isEmpty() && sheet.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (!l.editor.isEmpty() && l.editor.contains(mouseX, mouseY)) {
            preview.noteEdit();
        }
        return withFrame(eventFrame(l, built), () -> host.superMouseClicked(mouseX, mouseY, button));
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        EditorLayout l = layout;
        Frame built = builtFrame;
        if (l == null || built == null) {
            return host.superMouseDragged(mouseX, mouseY, button, dragX, dragY);
        }
        if (button == 0 && preview.dragging()) {
            return preview.drag(mouseX);
        }
        if (sheet.mouseDragged(mouseY)) {
            return true;
        }
        if (!l.editor.isEmpty() && l.editor.contains(mouseX, mouseY)) {
            preview.noteEdit();
        }
        return withFrame(eventFrame(l, built), () -> host.superMouseDragged(mouseX, mouseY, button, dragX, dragY));
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            preview.endDrag();
            sheet.mouseReleased();
        }
        EditorLayout l = layout;
        Frame built = builtFrame;
        if (l == null || built == null) {
            return host.superMouseReleased(mouseX, mouseY, button);
        }
        return withFrame(eventFrame(l, built), () -> host.superMouseReleased(mouseX, mouseY, button));
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        EditorLayout l = layout;
        Frame built = builtFrame;
        if (l == null || built == null) {
            return host.superMouseScrolled(mouseX, mouseY, delta);
        }
        if (stageActive(l) && l.stage.contains(mouseX, mouseY) && !overChild(mouseX, mouseY)) {
            preview.zoomBy(delta);
            return true;
        }
        if (!l.sheet.isEmpty() && sheet.mouseScrolled(mouseX, mouseY, delta, l.sheet)) {
            return true;
        }
        return withFrame(eventFrame(l, built), () -> host.superMouseScrolled(mouseX, mouseY, delta));
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        EditorLayout l = layout;
        Frame built = builtFrame;
        if (l == null || built == null) {
            return host.superKeyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && pickerDone != null && pickerDone.active) {
            pickerDone.onPress();
            return true;
        }
        boolean typing = host.focused() instanceof EditBox;
        if (l.kind == EditorLayout.Kind.SELECTION && search != null
                && ((keyCode == GLFW.GLFW_KEY_F && Screen.hasControlDown()) || (keyCode == GLFW.GLFW_KEY_SLASH && !typing))) {
            host.focus(search);
            search.setFocused(true);
            return true;
        }
        if (!typing && stageActive(l) && l.kind != EditorLayout.Kind.SELECTION) {
            if (keyCode == GLFW.GLFW_KEY_A || keyCode == GLFW.GLFW_KEY_LEFT) {
                preview.setKeyRotation(true, true);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_D || keyCode == GLFW.GLFW_KEY_RIGHT) {
                preview.setKeyRotation(false, true);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_R && l.stage.contains(lastMouseX, lastMouseY)) {
                preview.reset();
                return true;
            }
            if (l.kind == EditorLayout.Kind.MAIN && !l.tiles.isEmpty()
                    && (keyCode == GLFW.GLFW_KEY_PAGE_UP || keyCode == GLFW.GLFW_KEY_PAGE_DOWN)) {
                stepPage(keyCode == GLFW.GLFW_KEY_PAGE_UP ? -1 : 1);
                return true;
            }
        }
        return withFrame(eventFrame(l, built), () -> host.superKeyPressed(keyCode, scanCode, modifiers));
    }

    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_A || keyCode == GLFW.GLFW_KEY_LEFT) {
            preview.setKeyRotation(true, false);
        } else if (keyCode == GLFW.GLFW_KEY_D || keyCode == GLFW.GLFW_KEY_RIGHT) {
            preview.setKeyRotation(false, false);
        }
        return host.superKeyReleased(keyCode, scanCode, modifiers);
    }

    /** Test/diagnostic view of the current arrangement. */
    @Nullable
    public EditorLayout layout() {
        return layout;
    }

    @Nullable
    String arrangedPage() {
        return arrangedPage;
    }
}
