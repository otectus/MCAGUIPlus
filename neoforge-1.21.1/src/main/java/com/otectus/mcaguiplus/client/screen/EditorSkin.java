package com.otectus.mcaguiplus.client.screen;

import com.otectus.mcaguiplus.client.api.DestinyContext;
import com.otectus.mcaguiplus.client.api.DestinyPageContributor;
import com.otectus.mcaguiplus.client.api.DestinyPageRegistry;
import com.otectus.mcaguiplus.client.compat.McaEditorAccess;
import com.otectus.mcaguiplus.client.compat.TownsteadCompat;
import com.otectus.mcaguiplus.client.data.PageCatalog;
import com.otectus.mcaguiplus.client.theme.GuiTheme;
import com.otectus.mcaguiplus.client.theme.ThemeColor;
import com.otectus.mcaguiplus.config.McaGuiPlusConfig;
import net.conczin.mca.client.gui.DestinyScreen;
import net.conczin.mca.client.gui.widget.ClothingLockButtonWidget;
import net.conczin.mca.client.gui.widget.ToggleableTextureButtonWidget;
import net.conczin.mca.client.resources.EyeTextureLayers;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.entity.VillagerLike;
import net.conczin.mca.resources.data.skin.LayeredHair;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The MCA GUI+ presentation for MCA Reborn 7.8.5's editor screens on NeoForge 1.21.1.
 * Adapts to 7.8.5's unified appearance gallery ({@code clothing}, {@code hair}, {@code skin}, {@code eyes_catalog}),
 * multi-gender filter bars, {@code VillagerEditorAppearancePanelPolicy}, slim arm toggles, and MC 1.21.1's
 * 4-argument {@code renderBackground} / {@code mouseScrolled} signatures.
 */
public final class EditorSkin {
    private static final ResourceLocation MCA_BANNER = ResourceLocation.fromNamespaceAndPath("mca", "textures/banner.png");
    private static final String ALIAS_PREFIX = "mcaguiplus:";
    private static final int WELL_INSET = 5;

    record Frame(int w, int h) {
        int cx() { return w / 2; }
        int cy() { return h / 2; }
    }

    private static final Frame OFFSCREEN = new Frame(-400000, -400000);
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

    @Nullable private EditorLayout layout;
    @Nullable private Frame builtFrame;
    @Nullable private String arrangedPage;
    @Nullable private EditBox search;
    @Nullable private Button pickerDone;
    @Nullable private Button unifiedAccept;
    @Nullable private DestinyPageContributor.AcceptState lastAcceptState;
    private Set<String> lastAttentionPages = Set.of();
    @Nullable private Component characterPageTitle;
    private String[] orderedPages = new String[0];
    private boolean customPageActive;
    private boolean customSheetRendered;
    private boolean redirectInitialFromLoading;
    private boolean visualizationDirty = true;
    private boolean inSuperRender;
    private int frameDepth;
    private int realW;
    private int realH;
    private boolean rebuilding;
    private int lastMouseX;
    private int lastMouseY;
    private final DestinyContext destinyContext = new SkinDestinyContext();

    public EditorSkin(EditorHost host) {
        this.host = host;
    }

    public boolean inSuperRender() {
        return inSuperRender;
    }

    @Nullable
    private DestinyPageContributor activeContributor() {
        if (host.type() != EditorHost.Type.DESTINY) {
            return null;
        }
        return DestinyPageRegistry.activeFor((DestinyScreen) host.screen());
    }

    public String[] transformPages(String[] nativePages) {
        DestinyPageContributor contributor = activeContributor();
        if (contributor == null) {
            return nativePages;
        }
        List<String> transformed = contributor.transformPages((DestinyScreen) host.screen(), Arrays.asList(nativePages));
        if (transformed == null || transformed.isEmpty()) {
            return nativePages;
        }
        return transformed.toArray(String[]::new);
    }

    public void beforeVillagerDataLoaded(CompoundTag data, boolean wasLoading) {
        visualizationDirty = true;
        DestinyPageContributor contributor = activeContributor();
        if (contributor != null) {
            contributor.onVillagerDataLoaded((DestinyScreen) host.screen(), data);
            if (wasLoading) {
                redirectInitialFromLoading = true;
            }
        }
    }

    public void afterVillagerDataLoaded(CompoundTag data, boolean wasLoading) {
        visualizationDirty = true;
        redirectInitialFromLoading = false;
        refreshAcceptButtonState();
    }

    public void tick() {
        host.superTick();
        DestinyPageContributor contributor = activeContributor();
        if (contributor != null && layout != null && host.page() != null) {
            contributor.onScreenTick(destinyContext);
            refreshAcceptButtonState();
        }
    }

    public void removed() {
        DestinyPageContributor contributor = activeContributor();
        if (contributor != null) {
            contributor.onScreenRemoved((DestinyScreen) host.screen());
        }
        host.superRemoved();
    }

    /**
     * Pure final-step test for the unified Destiny Next/Accept button: derives dynamically from the ordered active
     * page list rather than hardcoding {@code "traits"}.
     */
    public static boolean isFinalStep(@Nullable String page, @Nullable String[] activePages, int selectedIndex) {
        if (activePages == null || activePages.length == 0) {
            return true;
        }
        if (selectedIndex >= 0 && selectedIndex < activePages.length) {
            return selectedIndex == activePages.length - 1;
        }
        if (page == null) {
            return false;
        }
        return page.equals(activePages[activePages.length - 1]);
    }

    private boolean isFinalStep(@Nullable String page) {
        String[] pages = orderedPages.length > 0 ? orderedPages : host.pages();
        return isFinalStep(page, pages, selectedPageIndex());
    }

    /** Only primary (left) clicks on a valid catalog cell select/equip an entry. */
    public static boolean shouldSelectCatalogEntry(int button, int hoveredIndex) {
        return button == 0 && hoveredIndex >= 0;
    }

    private boolean isNextStepMode(@Nullable DestinyPageContributor contributor, @Nullable String page) {
        return contributor != null
                && contributor.useNextUntilFinalPage((DestinyScreen) host.screen())
                && !isFinalStep(page);
    }

    private boolean hasAcceptBanner() {
        return layout != null && layout.kind == EditorLayout.Kind.MAIN
                && unifiedAccept != null && lastAcceptState != null
                && lastAcceptState.reason() != null
                && !lastAcceptState.reason().getString().isBlank();
    }

    private int acceptBannerHeight() {
        return Minecraft.getInstance().font.lineHeight + 5;
    }

    private EditorLayout.Rect effectiveSheetRect(EditorLayout l) {
        if (l.sheet.isEmpty() || l.sheetRow.isEmpty() || !hasAcceptBanner()) {
            return l.sheet;
        }
        int reserve = acceptBannerHeight() + 3;
        return new EditorLayout.Rect(l.sheet.x, l.sheet.y, l.sheet.w, Math.max(40, l.sheet.h - reserve));
    }

    private EditorLayout.Rect editorContentRect(EditorLayout l) {
        int left = l.editor.x + WELL_INSET + 2;
        int top = Math.max(l.editor.y + WELL_INSET + 2, l.contentTop);
        int width = Math.max(40, l.editor.w - (WELL_INSET + 2) * 2);
        int bottomLimit = l.editor.bottom() - WELL_INSET - 2;
        if (l.sheetRow.isEmpty() && hasAcceptBanner()) {
            bottomLimit -= acceptBannerHeight() + 2;
        }
        int height = Math.max(40, bottomLimit - top);
        return new EditorLayout.Rect(left, top, width, height);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Page planning
    // ------------------------------------------------------------------------------------------------------------

    public static boolean isPickerPage(@Nullable String page) {
        if (page == null) {
            return false;
        }
        if (page.equals("clothing") || page.equals("hair") || page.equals("skin") || page.equals("eyes_catalog")) {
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

    private Frame buildFrame(String page, EditorLayout l) {
        switch (l.kind) {
            case SELECTION -> {
                // Keep real viewport dimensions so MCA 7.8.5's dynamic VillagerEditorGalleryPolicy itemsPerPage
                // matches between filter() during setPage and CatalogOverlay during render/input.
                return new Frame(realWidth(), realHeight());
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
        preview.clearRenderFailure();
        visualizationDirty = true;
        DestinyPageContributor contributor = activeContributor();
        String targetPage = page;
        if (redirectInitialFromLoading && contributor != null && "general".equals(page)) {
            redirectInitialFromLoading = false;
            String[] pages = host.pages();
            String initial = contributor.initialPage((DestinyScreen) host.screen(), Arrays.asList(pages));
            if (initial != null && !initial.isBlank()) {
                targetPage = initial;
            }
        } else if (!"loading".equals(page)) {
            redirectInitialFromLoading = false;
        }

        if (contributor != null && contributor.handlesPage((DestinyScreen) host.screen(), targetPage)) {
            setContributedPage(contributor, targetPage);
            return;
        }

        customPageActive = false;
        customSheetRendered = false;
        EditorLayout l = layoutFor(targetPage);
        Frame f = buildFrame(targetPage, l);
        arrangedPage = null;
        final String requested = targetPage;
        EditorLayout previous = BUILDING_LAYOUT.get();
        BUILDING_LAYOUT.set(l);
        try {
            withFrame(f, () -> {
                host.superSetPage(requested);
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
            return;
        }
        String now = host.page();
        if (now == null) {
            return;
        }
        if (!now.equals(requested)) {
            if (now.equals(arrangedPage)) {
                return;
            }
            EditorLayout nl = layoutFor(now);
            Frame nf = buildFrame(now, nl);
            if (!nf.equals(f) && !rebuilding) {
                rebuilding = true;
                try {
                    host.openPage(now);
                } finally {
                    rebuilding = false;
                }
                return;
            }
            l = nl;
            f = nf;
        }
        orderedPages = host.pages();
        layout = l;
        builtFrame = f;
        arrange(now, l, f);
        arrangedPage = now;
    }

    private void setContributedPage(DestinyPageContributor contributor, String page) {
        orderedPages = host.pages();
        host.setPageField(page);
        host.clearWidgetsForCustomPage();
        for (GuiEventListener old : new ArrayList<>(chrome)) {
            host.removeChild(old);
        }
        chrome.clear();
        search = null;
        pickerDone = null;
        unifiedAccept = null;
        characterPageTitle = null;
        customPageActive = true;
        customSheetRendered = false;

        EditorLayout l = layoutFor(page);
        Frame f = buildFrame(page, l);
        layout = l;
        builtFrame = f;
        arrangedPage = page;

        installUnifiedAccept(contributor, l, List.of());
        refreshAcceptButtonState();
        addChrome(page, l);
        contributor.buildPage(destinyContext, page, editorContentRect(l));
    }

    private void arrange(String page, EditorLayout l, Frame f) {
        for (GuiEventListener old : new ArrayList<>(chrome)) {
            host.removeChild(old);
        }
        chrome.clear();
        search = null;
        pickerDone = null;
        unifiedAccept = null;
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
        refreshAcceptButtonState();
        addChrome(page, l);
    }

    private void arrangeMain(String page, EditorLayout l, Frame f, List<AbstractWidget> widgets) {
        DestinyPageContributor contributor = activeContributor();
        boolean useUnifiedAccept = contributor != null && !"loading".equals(page) && !"presets".equals(page);
        AbstractWidget done = null;
        AbstractWidget presets = null;
        AbstractWidget export = null;
        List<AbstractWidget> strays = new ArrayList<>();
        for (AbstractWidget w : widgets) {
            String key = key(w);
            String literal = literal(w);
            if (key != null && key.startsWith("gui.villager_editor.page.")) {
                host.removeChild(w);
            } else if (isMcaPreviewControl(w, literal) && w.getX() < f.cx()) {
                host.removeChild(w);
            } else if ("gui.done".equals(key) || "gui.button.accept".equals(key)) {
                if (useUnifiedAccept) {
                    host.removeChild(w);
                } else {
                    done = w;
                }
            } else if ("gui.mca.presets".equals(key)) {
                presets = w;
            } else if ("gui.mca.export_skin".equals(key) || "gui.mca.quick_export".equals(key)) {
                export = w;
            } else if (w.getX() + w.getWidth() <= l.contentX - 2 && w.getX() >= f.cx() - EditorLayout.CONTENT_W - 10) {
                strays.add(w);
            }
        }

        if (done == null && !useUnifiedAccept && host.type() == EditorHost.Type.LIMITED) {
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
        if (useUnifiedAccept) {
            installUnifiedAccept(contributor, l, row);
        } else {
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
        }

        if (!l.stage.isEmpty()) {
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

    private void installUnifiedAccept(DestinyPageContributor contributor, EditorLayout l, List<AbstractWidget> existingRow) {
        Button accept = Button.builder(Component.translatable("gui.button.accept"), b -> onUnifiedAccept(contributor)).build();
        unifiedAccept = host.addChrome(accept);
        chrome.add(unifiedAccept);
        List<AbstractWidget> row = new ArrayList<>(existingRow);
        if (!l.sheetRow.isEmpty()) {
            place(unifiedAccept, l.sheetRow);
        } else {
            row.add(unifiedAccept);
        }
        for (int i = 0; i < row.size(); i++) {
            place(row.get(i), EditorLayout.slot(l.editorRow, i, row.size()));
        }
    }

    private void onUnifiedAccept(DestinyPageContributor contributor) {
        String page = host.page();
        if (isNextStepMode(contributor, page)) {
            refreshAcceptButtonState();
            if (unifiedAccept == null || !unifiedAccept.active) {
                return;
            }
            stepPage(1);
            return;
        }
        refreshAcceptButtonState();
        if (unifiedAccept == null || !unifiedAccept.active) {
            return;
        }
        Runnable resumeNative = () -> {
            host.syncVillagerOnly();
            host.enterNativeDestinyStep();
        };
        if (!contributor.interceptAccept(destinyContext, resumeNative)) {
            resumeNative.run();
        }
        refreshAcceptButtonState();
    }

    private void refreshAcceptButtonState() {
        DestinyPageContributor contributor = activeContributor();
        String page = host.page();
        if (contributor == null || unifiedAccept == null || page == null) {
            lastAcceptState = null;
            lastAttentionPages = Set.of();
            return;
        }
        DestinyPageContributor.AcceptState rawState = contributor.evaluateAccept(destinyContext, page);
        if (rawState == null) {
            rawState = DestinyPageContributor.AcceptState.READY;
        }
        boolean nextMode = isNextStepMode(contributor, page);
        DestinyPageContributor.AcceptState state;
        Set<String> nextAttention = new LinkedHashSet<>();

        if (nextMode) {
            if (rawState.busy()) {
                state = rawState;
            } else if (rawState.enabled() && rawState.reason() != null && !rawState.reason().getString().isBlank()) {
                state = rawState;
                if (rawState.problemPageId() != null && !rawState.problemPageId().isBlank()) {
                    nextAttention.add(rawState.problemPageId());
                }
            } else {
                state = DestinyPageContributor.AcceptState.READY;
            }
        } else {
            state = rawState;
            if (state.enabled()) {
                Component name = safeScreenName();
                if (name.getString().isBlank()) {
                    state = DestinyPageContributor.AcceptState.disabled(
                            Component.translatable("gui.mcaguiplus.accept.name_required"), "general");
                }
            }
            if (!state.enabled() || (state.reason() != null && !state.reason().getString().isBlank())) {
                if (state.problemPageId() != null && !state.problemPageId().isBlank()) {
                    nextAttention.add(state.problemPageId());
                }
                Set<String> extra = contributor.attentionPages(destinyContext, page);
                if (extra != null) {
                    for (String p : extra) {
                        if (p != null && !p.isBlank()) {
                            nextAttention.add(p);
                        }
                    }
                }
            }
        }

        boolean hadBanner = hasAcceptBanner();
        Set<String> immutableAttention = Set.copyOf(nextAttention);
        boolean attentionChanged = !lastAttentionPages.equals(immutableAttention);
        lastAcceptState = state;
        lastAttentionPages = immutableAttention;

        unifiedAccept.active = state.enabled();
        if (state.busy()) {
            unifiedAccept.setMessage(Component.translatable("gui.mcaguiplus.accept.committing"));
        } else if (nextMode) {
            unifiedAccept.setMessage(Component.translatable("gui.mcaguiplus.button.next"));
        } else {
            unifiedAccept.setMessage(Component.translatable("gui.button.accept"));
        }

        if (state.reason() != null && !state.reason().getString().isBlank()) {
            unifiedAccept.setTooltip(Tooltip.create(state.reason()));
        } else {
            unifiedAccept.setTooltip(null);
        }
        if (attentionChanged && layout != null && layout.kind == EditorLayout.Kind.MAIN && !layout.tiles.isEmpty()) {
            boolean hasTiles = false;
            for (GuiEventListener child : chrome) {
                if (child instanceof PageTile) {
                    hasTiles = true;
                    break;
                }
            }
            if (hasTiles) {
                rebuildDockTilesOnly(page, layout);
            }
        }
        if (hadBanner != hasAcceptBanner() && customPageActive && layout != null && layout.sheetRow.isEmpty() && !rebuilding) {
            rebuilding = true;
            try {
                host.openPage(page);
            } finally {
                rebuilding = false;
            }
        }
    }

    private void rebuildDockTilesOnly(String page, EditorLayout l) {
        for (GuiEventListener old : new ArrayList<>(chrome)) {
            if (old instanceof PageTile) {
                host.removeChild(old);
                chrome.remove(old);
            }
        }
        addDockTiles(page, l);
    }

    private static boolean isMcaPreviewControl(AbstractWidget w, @Nullable String literal) {
        if (w instanceof ToggleableTextureButtonWidget) {
            return true;
        }
        return w.getWidth() <= 32 && ("-".equals(literal) || "+".equals(literal) || "<".equals(literal) || ">".equals(literal));
    }

    private static boolean isGenderFilterKey(@Nullable String key) {
        return "gui.villager_editor.all".equals(key)
                || "gui.villager_editor.neutral".equals(key)
                || "gui.villager_editor.female".equals(key)
                || "gui.villager_editor.male".equals(key)
                || "gui.villager_editor.masculine".equals(key)
                || "gui.villager_editor.feminine".equals(key);
    }

    private void arrangePicker(String page, EditorLayout l, Frame f, List<AbstractWidget> widgets) {
        List<AbstractWidget> previewRow = new ArrayList<>();
        List<AbstractWidget> genderFilters = new ArrayList<>();
        AbstractWidget lock = null;
        AbstractWidget prev = McaEditorAccess.previousSelectionPageButton(host.screen());
        AbstractWidget next = McaEditorAccess.nextSelectionPageButton(host.screen());
        AbstractWidget counter = McaEditorAccess.pageButtonWidget(host.screen());
        AbstractWidget done = null;
        AbstractWidget library = null;
        AbstractWidget advanced = null;

        for (AbstractWidget w : widgets) {
            String key = key(w);
            String literal = literal(w);
            if (w instanceof EditBox box && ("gui.villager_editor.search".equals(key) || search == null)) {
                search = box;
            } else if (isGenderFilterKey(key)) {
                genderFilters.add(w);
            } else if (w instanceof ClothingLockButtonWidget) {
                lock = w;
            } else if (w instanceof CycleButton<?> && key != null && key.startsWith("gui.villager_editor.view")) {
                // CatalogOverlay auto-fits the grid to every screen size; remove MCA's internal view cycle button.
                host.removeChild(w);
            } else if (w == prev || "<<".equals(literal)) {
                prev = w;
            } else if (w == next || ">>".equals(literal)) {
                next = w;
            } else if (w == counter) {
                // Matched directly via MCA's pageButtonWidget field.
            } else if ("gui.button.done".equals(key) || "gui.button.back".equals(key)) {
                done = w;
                if (w instanceof Button button) {
                    pickerDone = button;
                }
            } else if ("gui.button.library".equals(key)) {
                library = w;
            } else if ("gui.villager_editor.advancedHair".equals(key)) {
                advanced = w;
            } else if (isMcaPreviewControl(w, literal)) {
                previewRow.add(w);
            } else if (counter == null && w instanceof Button && literal != null
                    && (literal.isEmpty() || literal.matches("\\d+\\s*/\\s*\\d+"))) {
                counter = w;
            }
        }

        if (!genderFilters.isEmpty() && !l.genderBar.isEmpty()) {
            genderFilters.sort(Comparator.comparingInt(AbstractWidget::getX));
            for (int i = 0; i < genderFilters.size(); i++) {
                place(genderFilters.get(i), EditorLayout.compactSlot(l.genderBar, i, genderFilters.size()));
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
        if (!l.stageRow.isEmpty()) {
            for (AbstractWidget w : previewRow) {
                host.removeChild(w);
            }
        } else {
            previewRow.sort(Comparator.comparingInt(AbstractWidget::getX));
            for (AbstractWidget w : previewRow) {
                place(w, new EditorLayout.Rect(x, foot.y, bw, 20));
                x += bw + 2;
            }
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
        int counterW = tight ? 48 : 68;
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
        addDockTiles(page, l);
        if (!l.leftArrow.isEmpty()) {
            chrome.add(host.addChrome(new GlyphButton(l.leftArrow.x, l.leftArrow.y, l.leftArrow.w, l.leftArrow.h,
                    "glyph_left", Component.translatable("gui.mcaguiplus.nav.previous"), b -> stepPage(-1))));
            chrome.add(host.addChrome(new GlyphButton(l.rightArrow.x, l.rightArrow.y, l.rightArrow.w, l.rightArrow.h,
                    "glyph_right", Component.translatable("gui.mcaguiplus.nav.next"), b -> stepPage(1))));
        }
    }

    private void addDockTiles(String page, EditorLayout l) {
        String[] pages = orderedPages.length > 0 ? orderedPages : host.pages();
        DestinyPageContributor contributor = activeContributor();
        for (int i = 0; i < pages.length; i++) {
            EditorLayout.Rect r = l.tile(i, pages.length);
            if (r.isEmpty() || (!l.dockMode && r.bottom() > l.tiles.bottom())) {
                continue;
            }
            String p = pages[i];
            boolean selected = p.equals(page) || McaEditorAccess.isMainPageSelected(host.screen(), p, page);
            boolean attention = lastAttentionPages.contains(p);
            Component titleOverride = contributor != null ? contributor.pageTitle((DestinyScreen) host.screen(), p) : null;
            Component descOverride = contributor != null ? contributor.pageDescription((DestinyScreen) host.screen(), p) : null;
            ItemStack iconOverride = contributor != null ? contributor.pageIcon((DestinyScreen) host.screen(), p) : null;
            chrome.add(host.addChrome(new PageTile(r.x, r.y, r.w, r.h, p, selected, attention,
                    titleOverride, descOverride, iconOverride, this::openPage)));
        }
    }

    private void openPage(String p) {
        preview.noteEdit();
        host.openPage(p);
    }

    private int selectedPageIndex() {
        String[] pages = orderedPages.length > 0 ? orderedPages : host.pages();
        String page = host.page();
        for (int i = 0; i < pages.length; i++) {
            if (pages[i].equals(page) || McaEditorAccess.isMainPageSelected(host.screen(), pages[i], page)) {
                return i;
            }
        }
        return -1;
    }

    private void stepPage(int delta) {
        String[] pages = orderedPages.length > 0 ? orderedPages : host.pages();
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
        return w.getMessage().getContents() instanceof PlainTextContents pc ? pc.text() : null;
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
            host.superRender(g, mouseX, mouseY, partialTick);
            return;
        }
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        Font font = Minecraft.getInstance().font;
        GuiTheme theme = GuiTheme.get();

        // Draw themed background or vanillaBackground ONCE (Plus*Screen#renderBackground suppresses the second
        // invocation inside super.render to prevent MC 1.21.1's "Can only blur once per frame" crash).
        if (!theme.draw(g, "background", 0, 0, s.width, s.height)) {
            host.vanillaBackground(g, mouseX, mouseY, partialTick);
        }
        renderHeader(g, font, l, page);
        DestinyPageContributor contributor = activeContributor();
        if (!l.dock.isEmpty()) {
            GuiRenderUtils.sprite(g, "dock", l.dock);
            if (l.kind == EditorLayout.Kind.MAIN) {
                int i = selectedPageIndex();
                int n = (orderedPages.length > 0 ? orderedPages : host.pages()).length;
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

        customSheetRendered = false;
        switch (l.kind) {
            case SELECTION -> {
                List<String> selection = catalog.prepare(host.screen(), host.villager(), page, l.catalog);
                int hovered = catalog.indexAt(mouseX, mouseY);
                McaEditorAccess.setHoveredSelection(host.screen(), hovered);
                renderPickerStage(g, font, l, page, selection, hovered, mouseX, mouseY);
                GuiRenderUtils.sprite(g, "catalog", l.catalog);
                if (l.dock.isEmpty()) {
                    GuiRenderUtils.sprite(g, "dock", l.footer.x - 3, l.footer.y - 3, l.footer.w + 6, l.footer.h + 6);
                }
                if (search != null) {
                    theme.draw(g, search.isFocused() ? "field_focused" : "field", l.search.x, l.search.y, l.search.w, l.search.h);
                }
                catalog.renderUnder(g, font, l.catalog, hovered);
                renderCatalogEntries(g, page, selection, mouseX, mouseY, hovered);
            }
            case NARRATIVE -> {
                GuiRenderUtils.sprite(g, "narrative", l.narrative);
                GuiRenderUtils.sprite(g, "narrative_well", l.narrative.inset(WELL_INSET));
                renderStage(g, font, l, page, contributor, mouseX, mouseY, partialTick);
            }
            default -> {
                renderStage(g, font, l, page, contributor, mouseX, mouseY, partialTick);
                renderEditorPanel(g, font, l, page, contributor);
                if (customPageActive && contributor != null) {
                    contributor.renderPage(destinyContext, page, g, editorContentRect(l), mouseX, mouseY, partialTick);
                }
                if (!l.sheet.isEmpty() && !"loading".equals(page)) {
                    EditorLayout.Rect sheetArea = effectiveSheetRect(l);
                    if (contributor != null && contributor.renderCustomSheet(destinyContext, page, g, sheetArea, mouseX, mouseY)) {
                        customSheetRendered = true;
                    } else {
                        sheet.render(g, font, sheetArea, sheetData(contributor, page), mouseX, mouseY);
                    }
                } else if (!l.sheet.isEmpty()) {
                    GuiRenderUtils.sprite(g, "sheet", effectiveSheetRect(l));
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

        if (customPageActive && contributor != null) {
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 250.0F);
            contributor.renderPageOverlay(destinyContext, page, g, editorContentRect(l), mouseX, mouseY);
            g.pose().popPose();
        }
        if (contributor != null && hasAcceptBanner() && lastAcceptState != null) {
            renderAcceptReasonBanner(g, font, l, lastAcceptState);
        }

        if (l.kind == EditorLayout.Kind.SELECTION) {
            catalog.renderOver(g, font);
        } else if (!l.sheet.isEmpty()) {
            if (customSheetRendered && contributor != null) {
                contributor.renderCustomSheetTooltip(destinyContext, page, g, mouseX, mouseY, s.width);
            } else {
                sheet.renderTooltip(g, font, mouseX, mouseY, s.width);
            }
        }
    }

    private void renderAcceptReasonBanner(GuiGraphics g, Font font, EditorLayout l, DestinyPageContributor.AcceptState state) {
        if (state.reason() == null || unifiedAccept == null) {
            return;
        }
        int barX = unifiedAccept.getX();
        int barW = unifiedAccept.getWidth();
        int barH = acceptBannerHeight();
        int barY = !l.sheetRow.isEmpty() ? unifiedAccept.getY() - barH - 2 : l.editor.bottom() - WELL_INSET - barH;
        if (barW < 50) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 220.0F);
        int bg = state.busy() ? 0xD8202634 : 0xD83A1B1B;
        int border = state.busy() ? 0xFF6B8CC7 : 0xFFCC6A5A;
        g.fill(barX, barY, barX + barW, barY + barH, bg);
        g.fill(barX, barY, barX + barW, barY + 1, border);
        g.fill(barX, barY + barH - 1, barX + barW, barY + barH, border);
        g.fill(barX, barY, barX + 1, barY + barH, border);
        g.fill(barX + barW - 1, barY, barX + barW, barY + barH, border);
        var line = GuiRenderUtils.truncate(font, state.reason(), barW - 8);
        int color = state.busy() ? 0xFFD9E6FF : 0xFFFFD6CE;
        g.drawString(font, line, barX + 4, barY + 2, color, GuiTheme.get().textShadow());
        g.pose().popPose();
    }

    @Nullable
    private String renderAlias(String page) {
        if (customPageActive) {
            return ALIAS_PREFIX + "custom";
        }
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
                g.blit(MCA_BANNER, l.header.right() - bw - 6, l.header.y + 3, bw, bh, 0.0F, 0.0F, 1024, 512, 1024, 512);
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

    private void renderEditorPanel(GuiGraphics g, Font font, EditorLayout l, String page, @Nullable DestinyPageContributor contributor) {
        GuiRenderUtils.sprite(g, "editor", l.editor);
        int wellTop = Math.max(l.editor.y + WELL_INSET, l.contentTop - 3);
        GuiRenderUtils.sprite(g, "editor_well", l.editor.x + WELL_INSET, wellTop, l.editor.w - WELL_INSET * 2, l.editor.bottom() - WELL_INSET - wellTop);
        if (l.editorTitle) {
            int x = l.editor.x + EditorLayout.EDITOR_PAD_X;
            int y = l.editor.y + EditorLayout.EDITOR_PAD_Y;
            int w = l.editor.w - EditorLayout.EDITOR_PAD_X * 2;
            String main = mainPage();
            String iconKey = main != null ? main : page;
            ItemStack customIcon = contributor != null ? contributor.pageIcon((DestinyScreen) host.screen(), iconKey) : null;
            GuiRenderUtils.renderIcon(g, (customIcon != null && !customIcon.isEmpty()) ? customIcon : PageCatalog.icon(iconKey), x, y + 1);
            Component t = editorPanelTitle(page, contributor).copy().withStyle(ChatFormatting.BOLD);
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

    private Component editorPanelTitle(String page, @Nullable DestinyPageContributor contributor) {
        if (contributor != null) {
            Component custom = contributor.pageTitle((DestinyScreen) host.screen(), page);
            if (custom != null) {
                return custom;
            }
        }
        return pageTitle(page);
    }

    private void renderStage(GuiGraphics g, Font font, EditorLayout l, String page, @Nullable DestinyPageContributor contributor,
                             int mouseX, int mouseY, float partialTick) {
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
            LivingEntity mcaMain = McaEditorAccess.mainPreviewEntity(host.screen());
            VillagerLike.PlayerModel model = safeModel();
            if (mcaMain != null) {
                subject = mcaMain;
            } else {
                boolean useModel = false;
                try {
                    useModel = host.usePlayerModel();
                } catch (RuntimeException ignored) {
                }
                if ((useModel || (model != VillagerLike.PlayerModel.VILLAGER && ("destiny".equals(page) || "story".equals(page))))
                        && mc.player != null) {
                    subject = mc.player;
                }
            }
            if (model != VillagerLike.PlayerModel.VILLAGER && host.type() != EditorHost.Type.LIMITED) {
                hint = Component.translatable("gui.villager_editor.model_hint");
            }
        }
        DestinyPageContributor.DestinyPreviewSpec spec = null;
        if (contributor != null && compare == null) {
            spec = contributor.customizePreview(destinyContext, page, subject, hint);
        }
        preview.render(g, font, l.stage, subject, compare, labels, ageBadge, hint, spec, mouseX, mouseY, partialTick);
    }

    private void renderPickerStage(GuiGraphics g, Font font, EditorLayout l, String page,
                                   List<String> selection, int hovered, int mouseX, int mouseY) {
        if (l.stage.isEmpty()) {
            return;
        }
        VillagerEntityMCA villager = host.villager();
        LivingEntity subject = villager;
        Component badge = villager.getAgeState().getName();
        Component hint = Component.translatable("gui.mcaguiplus.preview.hover_hint");
        boolean trying = hovered >= 0 && hovered < selection.size();
        String hoverId = trying ? selection.get(hovered) : null;
        preview.noteContext(page + ":" + (hoverId == null ? "" : hoverId));
        if (trying) {
            VillagerEntityMCA vis = host.visualization();
            ensureVisualizationSynced(vis, page);
            wear(vis, page, hoverId);
            subject = vis;
            badge = Component.translatable("gui.mcaguiplus.preview.trying");
            hint = Component.literal(PageCatalog.prettify(hoverId));
            try {
                preview.render(g, font, l.stage, subject, null, null, badge, hint, mouseX, mouseY);
            } finally {
                restoreAppearance(vis, villager, page);
            }
            return;
        }
        preview.render(g, font, l.stage, subject, null, null, badge, hint, mouseX, mouseY);
    }

    private void ensureVisualizationSynced(VillagerEntityMCA vis, String page) {
        if (!visualizationDirty) {
            return;
        }
        resetVisualization(vis, page);
        visualizationDirty = false;
    }

    private void resetVisualization(VillagerEntityMCA vis, String page) {
        VillagerEntityMCA villager = host.villager();
        CompoundTag data = new CompoundTag();
        villager.addAdditionalSaveData(data);
        vis.readAdditionalSaveDataForEditor(data);
        vis.setAge(villager.getAge());
        vis.refreshDimensions();
        if ("eyes_catalog".equals(page)) {
            vis.setEyeDye(EyeTextureLayers.getStaticEyeColor(villager, false));
            vis.setEyeLeftDye(EyeTextureLayers.getStaticEyeColor(villager, true));
        }
    }

    private void wear(VillagerEntityMCA vis, String page, String id) {
        switch (page) {
            case "clothing" -> vis.setClothes(id);
            case "skin" -> vis.setSkin(id);
            case "hair" -> host.applyHairStyleTo(vis, id);
            case "eyes_catalog" -> {
                ResourceLocation eyeId = ResourceLocation.tryParse(id);
                if (eyeId != null) {
                    vis.setEyeTexture(eyeId);
                }
            }
            default -> {
                LayeredHair.Category category = McaEditorAccess.layeredCategory(host.screen());
                if (category != null) {
                    vis.setHair("");
                    vis.setLayeredHair(category, id);
                }
            }
        }
    }

    private void restoreAppearance(VillagerEntityMCA vis, VillagerEntityMCA villager, String page) {
        switch (page) {
            case "clothing" -> vis.setClothes(villager.getClothes());
            case "skin" -> vis.setSkin(villager.getSkin());
            case "eyes_catalog" -> vis.setEyeTexture(villager.getEyeTexture());
            case "hair" -> {
                vis.setHairStyleId(villager.getHairStyleId());
                for (LayeredHair.Category category : LayeredHair.Category.values()) {
                    vis.setLayeredHair(category, villager.getLayeredHair(category));
                }
            }
            default -> {
                vis.setHairStyleId(villager.getHairStyleId());
                LayeredHair.Category category = McaEditorAccess.layeredCategory(host.screen());
                if (category != null) {
                    vis.setLayeredHair(category, villager.getLayeredHair(category));
                }
            }
        }
    }

    private void renderCatalogEntries(GuiGraphics graphics, String page, List<String> entries,
                                      int mouseX, int mouseY, int hovered) {
        VillagerEntityMCA vis = host.visualization();
        ensureVisualizationSynced(vis, page);
        boolean layered = page.startsWith("hair_");
        LayeredHair.Category layer = layered ? McaEditorAccess.layeredCategory(host.screen()) : null;
        float rotation = layer == LayeredHair.Category.BACK ? 180.0F : 0.0F;
        try {
            for (CatalogOverlay.Cell cell : catalog.visibleCells()) {
                if (cell.index() < 0 || cell.index() >= entries.size()) {
                    continue;
                }
                EditorLayout.Rect r = cell.rect().inset(2);
                wear(vis, page, entries.get(cell.index()));
                preview.renderCatalogCell(graphics, r, vis, rotation, mouseX, mouseY, layered, cell.index() == hovered);
            }
        } finally {
            restoreAppearance(vis, host.villager(), page);
        }
    }

    private void selectCatalogEntry(String page, String id) {
        VillagerEntityMCA villager = host.villager();
        visualizationDirty = true;
        switch (page) {
            case "clothing" -> {
                villager.setClothes(id);
                villager.setClothingLocked(true);
                host.openPage("clothing_style");
                host.triggerEventCallback("clothing");
            }
            case "hair" -> {
                host.applyHairStyleTo(villager, id);
                host.openPage("hair_style");
                host.triggerEventCallback("hair");
            }
            case "skin" -> {
                villager.setSkin(id);
                host.openPage("body");
                host.triggerEventCallback("skin");
            }
            case "eyes_catalog" -> {
                ResourceLocation eyeId = ResourceLocation.tryParse(id);
                if (eyeId != null) {
                    villager.setEyeTexture(eyeId);
                }
                host.openPage("eyes");
            }
            default -> {
                LayeredHair.Category category = McaEditorAccess.layeredCategory(host.screen());
                if (category != null) {
                    villager.setHair("");
                    villager.setLayeredHair(category, id);
                    host.openPage("hair_advanced");
                    host.triggerEventCallback(page);
                }
            }
        }
    }

    private VillagerLike.PlayerModel safeModel() {
        try {
            return host.selectedPlayerModel();
        } catch (RuntimeException e) {
            return VillagerLike.PlayerModel.VILLAGER;
        }
    }

    private Component safeScreenName() {
        Component name;
        try {
            name = host.screen().getName();
        } catch (RuntimeException e) {
            name = Component.empty();
        }
        return name == null ? Component.empty() : name;
    }

    private CharacterSheet.Data sheetData(@Nullable DestinyPageContributor contributor, String page) {
        List<DestinyPageContributor.SheetSummaryEntry> summary = contributor != null
                ? contributor.sheetIdentitySummary(destinyContext, page)
                : List.of();
        return new CharacterSheet.Data(safeScreenName(), host.villager(), host.editingSelf(),
                host.villagerData(), safeModel(), summary == null ? List.of() : summary);
    }

    @Nullable
    private String mainPage() {
        int i = selectedPageIndex();
        String[] pages = orderedPages.length > 0 ? orderedPages : host.pages();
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
                    DestinyPageContributor contributor = activeContributor();
                    if (contributor != null && contributor.handlesPage((DestinyScreen) host.screen(), page)) {
                        return Component.translatable("gui.mcaguiplus.title.destiny");
                    }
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
        String page = host.page();
        if (l == null || built == null || page == null) {
            return host.superMouseClicked(mouseX, mouseY, button);
        }
        DestinyPageContributor contributor = activeContributor();
        if (customPageActive && contributor != null && contributor.mouseClicked(destinyContext, page, mouseX, mouseY, button)) {
            return true;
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
        if (l.kind == EditorLayout.Kind.SELECTION) {
            if (overChild(mouseX, mouseY)) {
                McaEditorAccess.setHoveredSelection(host.screen(), -1);
                visualizationDirty = true;
                return withFrame(eventFrame(l, built), () -> host.superMouseClicked(mouseX, mouseY, button));
            }
            List<String> selection = catalog.prepare(host.screen(), host.villager(), page, l.catalog);
            int hovered = catalog.indexAt(mouseX, mouseY);
            if (!shouldSelectCatalogEntry(button, hovered) || hovered >= selection.size()) {
                McaEditorAccess.setHoveredSelection(host.screen(), -1);
                return false;
            }
            McaEditorAccess.setHoveredSelection(host.screen(), hovered);
            selectCatalogEntry(page, selection.get(hovered));
            return true;
        }
        if (!l.sheet.isEmpty() && l.sheet.contains(mouseX, mouseY)) {
            if (customSheetRendered && contributor != null) {
                if (contributor.sheetMouseClicked(destinyContext, page, mouseX, mouseY, button)) {
                    return true;
                }
            } else if (sheet.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        if (!l.editor.isEmpty() && l.editor.contains(mouseX, mouseY)) {
            preview.noteEdit();
        }
        return withFrame(eventFrame(l, built), () -> host.superMouseClicked(mouseX, mouseY, button));
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        EditorLayout l = layout;
        Frame built = builtFrame;
        String page = host.page();
        if (l == null || built == null || page == null) {
            return host.superMouseDragged(mouseX, mouseY, button, dragX, dragY);
        }
        DestinyPageContributor contributor = activeContributor();
        if (button == 0 && preview.dragging()) {
            return preview.drag(mouseX);
        }
        if (customSheetRendered && contributor != null && contributor.sheetMouseDragged(destinyContext, page, mouseX, mouseY, button, dragX, dragY)) {
            return true;
        }
        if (!customSheetRendered && sheet.mouseDragged(mouseY)) {
            return true;
        }
        if (customPageActive && contributor != null && contributor.mouseDragged(destinyContext, page, mouseX, mouseY, button, dragX, dragY)) {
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
        String page = host.page();
        if (l == null || built == null || page == null) {
            return host.superMouseReleased(mouseX, mouseY, button);
        }
        DestinyPageContributor contributor = activeContributor();
        if (contributor != null) {
            if (customSheetRendered) {
                contributor.sheetMouseReleased(destinyContext, page, mouseX, mouseY, button);
            }
            if (customPageActive && contributor.mouseReleased(destinyContext, page, mouseX, mouseY, button)) {
                return true;
            }
        }
        return withFrame(eventFrame(l, built), () -> host.superMouseReleased(mouseX, mouseY, button));
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        EditorLayout l = layout;
        Frame built = builtFrame;
        String page = host.page();
        if (l == null || built == null || page == null) {
            return host.superMouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        DestinyPageContributor contributor = activeContributor();
        if (stageActive(l) && l.stage.contains(mouseX, mouseY) && !overChild(mouseX, mouseY)) {
            preview.zoomBy(scrollY);
            return true;
        }
        if (!l.sheet.isEmpty() && l.sheet.contains(mouseX, mouseY)) {
            if (customSheetRendered && contributor != null) {
                return contributor.sheetMouseScrolled(destinyContext, page, mouseX, mouseY, scrollY, l.sheet);
            }
            return sheet.mouseScrolled(mouseX, mouseY, scrollY, l.sheet);
        }
        if (customPageActive && contributor != null && l.editor.contains(mouseX, mouseY)) {
            return contributor.mouseScrolled(destinyContext, page, mouseX, mouseY, scrollY);
        }
        return withFrame(eventFrame(l, built), () -> host.superMouseScrolled(mouseX, mouseY, scrollX, scrollY));
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        EditorLayout l = layout;
        Frame built = builtFrame;
        String page = host.page();
        if (l == null || built == null || page == null) {
            return host.superKeyPressed(keyCode, scanCode, modifiers);
        }
        DestinyPageContributor contributor = activeContributor();
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && contributor != null
                && contributor.closeTransientControl(destinyContext, page)) {
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && pickerDone != null && pickerDone.active) {
            pickerDone.onPress();
            return true;
        }
        if (customPageActive && contributor != null
                && contributor.keyPressed(destinyContext, page, keyCode, scanCode, modifiers)) {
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
        DestinyPageContributor contributor = activeContributor();
        String page = host.page();
        if (customPageActive && contributor != null && page != null
                && contributor.keyReleased(destinyContext, page, keyCode, scanCode, modifiers)) {
            return true;
        }
        return host.superKeyReleased(keyCode, scanCode, modifiers);
    }

    public boolean charTyped(char codePoint, int modifiers) {
        DestinyPageContributor contributor = activeContributor();
        String page = host.page();
        if (customPageActive && contributor != null && page != null
                && contributor.charTyped(destinyContext, page, codePoint, modifiers)) {
            return true;
        }
        return host.superCharTyped(codePoint, modifiers);
    }

    private final class SkinDestinyContext implements DestinyContext {
        @Override
        public DestinyScreen screen() {
            return (DestinyScreen) host.screen();
        }

        @Override
        public UUID playerUuid() {
            return host.playerUuid();
        }

        @Override
        public VillagerEntityMCA villager() {
            return host.villager();
        }

        @Override
        public VillagerEntityMCA visualization() {
            return host.visualization();
        }

        @Nullable
        @Override
        public CompoundTag villagerData() {
            return host.villagerData();
        }

        @Override
        public boolean editingSelf() {
            return host.editingSelf();
        }

        @Override
        public boolean usePlayerModel() {
            try {
                return host.usePlayerModel();
            } catch (RuntimeException ignored) {
                return false;
            }
        }

        @Override
        public VillagerLike.PlayerModel selectedPlayerModel() {
            return safeModel();
        }

        @Override
        public String currentPage() {
            String p = host.page();
            return p == null ? "" : p;
        }

        @Override
        public List<String> orderedPages() {
            return Arrays.asList(orderedPages.length > 0 ? orderedPages : host.pages());
        }

        @Override
        public EditorLayout layout() {
            return layout != null ? layout : layoutFor(currentPage());
        }

        @Override
        public EditorLayout.Rect editorContentRect() {
            return EditorSkin.this.editorContentRect(layout());
        }

        @Override
        public EditorLayout.Rect stageRect() {
            return layout().stage;
        }

        @Override
        public EditorLayout.Rect sheetRect() {
            return effectiveSheetRect(layout());
        }

        @Override
        public boolean sheetVisible() {
            return !layout().sheet.isEmpty();
        }

        @Override
        public GuiTheme theme() {
            return GuiTheme.get();
        }

        @Override
        public Font font() {
            return Minecraft.getInstance().font;
        }

        @Override
        public void openPage(String pageId) {
            host.openPage(pageId);
        }

        @Override
        public void rebuildCurrentPage() {
            String p = host.page();
            if (p != null) {
                host.openPage(p);
            }
        }

        @Override
        public void noteEdit() {
            preview.noteEdit();
        }

        @Override
        public void resetPreviewCamera() {
            preview.reset();
        }

        @Override
        public <T extends AbstractWidget> T addPageWidget(T widget) {
            return host.addChrome(widget);
        }

        @Override
        public void removePageWidget(GuiEventListener widget) {
            host.removeChild(widget);
        }

        @Nullable
        @Override
        public GuiEventListener focusedWidget() {
            return host.focused();
        }

        @Override
        public void focusWidget(@Nullable GuiEventListener listener) {
            host.focus(listener);
        }

        @Override
        public void refreshAcceptState() {
            refreshAcceptButtonState();
        }

        @Override
        public void syncVillagerData() {
            host.syncVillagerOnly();
        }

        @Override
        public void enterNativeDestinyStep() {
            host.enterNativeDestinyStep();
        }
    }

    @Nullable
    public EditorLayout layout() {
        return layout;
    }

    @Nullable
    String arrangedPage() {
        return arrangedPage;
    }
}
