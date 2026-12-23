package com.otectus.mcaguiplus.client.api;

import com.otectus.mcaguiplus.client.screen.EditorLayout;
import forge.net.conczin.mca.client.gui.DestinyScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Set;

/**
 * Client-only extension point allowing a companion mod to contribute top-level pages, sheet content,
 * preview customization, and a resumable Accept gate to MCA GUI+'s {@link DestinyScreen}.
 * <p>
 * When no contributor is registered or active for a screen, MCA GUI+ behaves identically to its standalone defaults.
 */
public interface DestinyPageContributor {

    /**
     * Accept control state evaluated across all main editing pages while this contributor is active.
     *
     * @param enabled       whether the single Accept button is clickable
     * @param reason        optional inline/tooltip reason when disabled or waiting
     * @param problemPageId optional page id to highlight in the dock/rail when a required field is missing
     * @param busy          true while an asynchronous server commit is in flight
     */
    record AcceptState(boolean enabled, @Nullable Component reason, @Nullable String problemPageId, boolean busy) {
        public static final AcceptState READY = new AcceptState(true, null, null, false);

        public static AcceptState disabled(@Nullable Component reason, @Nullable String problemPageId) {
            return new AcceptState(false, reason, problemPageId, false);
        }

        public static AcceptState committing(@Nullable Component reason) {
            return new AcceptState(false, reason, null, true);
        }
    }

    /** One concise identity row folded into the top of the native Character Sheet on non-custom pages. */
    record SheetSummaryEntry(Component label, Component value, @Nullable Component detail) {
        public SheetSummaryEntry(Component label, Component value) {
            this(label, value, null);
        }
    }

    /** Custom stage draw callback invoked inside the preview stage's scissor region. */
    @FunctionalInterface
    interface PreviewRenderHook {
        void render(
                GuiGraphics graphics,
                Font font,
                EditorLayout.Rect stage,
                int floorY,
                float yawDegrees,
                float zoom,
                float headYawDegrees,
                float headPitchDegrees,
                int mouseX,
                int mouseY,
                float partialTick
        );
    }

    /**
     * Optional preview customization for the 3D stage. Any {@code null} field keeps MCA GUI+'s default value.
     *
     * @param subject              replacement entity to render on stage, or {@code null} for the default entity
     * @param ageBadge             optional top-right age badge (only used when {@code overrideAgeBadge} is true)
     * @param overrideAgeBadge     whether {@code ageBadge} replaces MCA GUI+'s default age badge
     * @param heightBadge          optional top-left height/scale badge override
     * @param rightBadge           optional top-right secondary badge (e.g. Wings, Ghosted)
     * @param hint                 optional bottom stage hint override (wrapped automatically)
     * @param scaleMultiplier      additional uniform visual scale applied once on top of the subject's bounds (1.0 = none)
     * @param customEntityRenderer when non-null, draws the 3D figure itself instead of {@code InventoryScreen.renderEntityInInventory}
     * @param postEntityOverlay    optional overlay rendered after the figure (depth cleared) inside the stage scissor
     */
    record DestinyPreviewSpec(
            @Nullable LivingEntity subject,
            @Nullable Component ageBadge,
            boolean overrideAgeBadge,
            @Nullable Component heightBadge,
            @Nullable Component rightBadge,
            @Nullable Component hint,
            float scaleMultiplier,
            @Nullable PreviewRenderHook customEntityRenderer,
            @Nullable PreviewRenderHook postEntityOverlay
    ) {
        public static DestinyPreviewSpec defaultWithHint(@Nullable Component hint) {
            return new DestinyPreviewSpec(null, null, false, null, null, hint, 1.0F, null, null);
        }
    }

    /** Returns true when this contributor participates in the given Destiny screen instance. */
    boolean isActive(DestinyScreen screen);

    /**
     * Transforms MCA's ordered page list for this Destiny screen. Called once per rebuild; dock tiles,
     * arrows, counter, and shortcuts derive from this single list.
     */
    default List<String> transformPages(DestinyScreen screen, List<String> nativePages) {
        return nativePages;
    }

    /**
     * Optional initial page id opened when Destiny finishes loading player data. Returning {@code null}
     * keeps MCA's default ({@code "general"}).
     */
    @Nullable
    default String initialPage(DestinyScreen screen, List<String> orderedPages) {
        return null;
    }

    /**
     * When true, the unified bottom action button displays "Next" and advances through pages until the final
     * step (e.g. {@code "traits"}), where it becomes "Accept" and displays any remaining validation warnings.
     */
    default boolean useNextUntilFinalPage(DestinyScreen screen) {
        return false;
    }

    /**
     * Optional set of page ids to highlight with an attention marker in the dock when Accept is blocked on the
     * final step (supplementing {@link AcceptState#problemPageId()}).
     */
    default Set<String> attentionPages(DestinyContext ctx, String pageId) {
        return Set.of();
    }

    /** Returns true if this contributor owns building and rendering {@code pageId}. */
    default boolean handlesPage(DestinyScreen screen, String pageId) {
        return false;
    }

    @Nullable
    default Component pageTitle(DestinyScreen screen, String pageId) {
        return null;
    }

    @Nullable
    default Component pageDescription(DestinyScreen screen, String pageId) {
        return null;
    }

    @Nullable
    default ItemStack pageIcon(DestinyScreen screen, String pageId) {
        return null;
    }

    /** Called whenever MCA loads/reloads player data onto the Destiny screen. */
    default void onVillagerDataLoaded(DestinyScreen screen, CompoundTag data) {}

    /** Called once per client tick while the Destiny screen is open. */
    default void onScreenTick(DestinyContext ctx) {}

    /** Called when the Destiny screen is removed/closed so preview or session resources can be released. */
    default void onScreenRemoved(DestinyScreen screen) {}

    /** Populates interactive widgets for a contributed page inside {@code contentArea}. */
    default void buildPage(DestinyContext ctx, String pageId, EditorLayout.Rect contentArea) {}

    /** Renders contributed page content inside the editor panel well (before widgets). */
    default void renderPage(DestinyContext ctx, String pageId, GuiGraphics g, EditorLayout.Rect contentArea,
                            int mouseX, int mouseY, float partialTick) {}

    /** Renders floating page overlays (dropdown popups, tooltips) above widgets. */
    default void renderPageOverlay(DestinyContext ctx, String pageId, GuiGraphics g, EditorLayout.Rect contentArea,
                                   int mouseX, int mouseY) {}

    default boolean mouseClicked(DestinyContext ctx, String pageId, double mouseX, double mouseY, int button) {
        return false;
    }

    default boolean mouseDragged(DestinyContext ctx, String pageId, double mouseX, double mouseY, int button,
                                 double dragX, double dragY) {
        return false;
    }

    default boolean mouseReleased(DestinyContext ctx, String pageId, double mouseX, double mouseY, int button) {
        return false;
    }

    default boolean mouseScrolled(DestinyContext ctx, String pageId, double mouseX, double mouseY, double delta) {
        return false;
    }

    default boolean keyPressed(DestinyContext ctx, String pageId, int keyCode, int scanCode, int modifiers) {
        return false;
    }

    default boolean keyReleased(DestinyContext ctx, String pageId, int keyCode, int scanCode, int modifiers) {
        return false;
    }

    default boolean charTyped(DestinyContext ctx, String pageId, char codePoint, int modifiers) {
        return false;
    }

    /**
     * Attempts to close an active transient control (e.g. open dropdown, inline detail view, focused search)
     * when the user presses Escape. Returning true consumes Escape.
     */
    default boolean closeTransientControl(DestinyContext ctx, String pageId) {
        return false;
    }

    /**
     * Renders custom content in the right-hand sheet panel for {@code pageId}.
     * Return true if the contributor painted the sheet; return false to render MCA GUI+'s standard sheet.
     */
    default boolean renderCustomSheet(DestinyContext ctx, String pageId, GuiGraphics g, EditorLayout.Rect sheetArea,
                                      int mouseX, int mouseY) {
        return false;
    }

    default void renderCustomSheetTooltip(DestinyContext ctx, String pageId, GuiGraphics g, int mouseX, int mouseY,
                                          int screenW) {}

    default boolean sheetMouseClicked(DestinyContext ctx, String pageId, double mouseX, double mouseY, int button) {
        return false;
    }

    default boolean sheetMouseDragged(DestinyContext ctx, String pageId, double mouseX, double mouseY, int button,
                                      double dragX, double dragY) {
        return false;
    }

    default boolean sheetMouseReleased(DestinyContext ctx, String pageId, double mouseX, double mouseY, int button) {
        return false;
    }

    default boolean sheetMouseScrolled(DestinyContext ctx, String pageId, double mouseX, double mouseY, double delta,
                                       EditorLayout.Rect sheetArea) {
        return false;
    }

    /**
     * Optional concise identity summary folded into the top of MCA GUI+'s native Character Sheet on non-custom pages.
     */
    default List<SheetSummaryEntry> sheetIdentitySummary(DestinyContext ctx, String pageId) {
        return List.of();
    }

    /**
     * Optional stage preview override for any main editing page. Return {@code null} for default rendering.
     */
    @Nullable
    default DestinyPreviewSpec customizePreview(DestinyContext ctx, String pageId, LivingEntity defaultSubject,
                                                @Nullable Component defaultHint) {
        return null;
    }

    /** Evaluates whether the single Accept button should be enabled on the current page. */
    default AcceptState evaluateAccept(DestinyContext ctx, String pageId) {
        return AcceptState.READY;
    }

    /**
     * Intercepts the single Accept button click. Return {@code true} if the contributor has taken ownership of
     * the click (e.g. performing server validation/commit before invoking {@code resumeNativeAccept}); return
     * {@code false} to run {@code resumeNativeAccept} immediately.
     */
    default boolean interceptAccept(DestinyContext ctx, Runnable resumeNativeAccept) {
        return false;
    }
}
