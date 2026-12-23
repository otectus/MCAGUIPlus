package com.otectus.mcaguiplus.client.api;

import com.otectus.mcaguiplus.client.screen.EditorLayout;
import net.conczin.mca.client.gui.DestinyScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * Client-only extension point allowing a companion mod to contribute top-level pages, sheet content,
 * preview customization, and a resumable Accept gate to MCA GUI+'s {@link DestinyScreen}.
 */
public interface DestinyPageContributor {

    record AcceptState(boolean enabled, @Nullable Component reason, @Nullable String problemPageId, boolean busy) {
        public static final AcceptState READY = new AcceptState(true, null, null, false);

        public static AcceptState disabled(@Nullable Component reason, @Nullable String problemPageId) {
            return new AcceptState(false, reason, problemPageId, false);
        }

        public static AcceptState committing(@Nullable Component reason) {
            return new AcceptState(false, reason, null, true);
        }
    }

    record SheetSummaryEntry(Component label, Component value, @Nullable Component detail) {
        public SheetSummaryEntry(Component label, Component value) {
            this(label, value, null);
        }
    }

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

    boolean isActive(DestinyScreen screen);

    default List<String> transformPages(DestinyScreen screen, List<String> nativePages) {
        return nativePages;
    }

    @Nullable
    default String initialPage(DestinyScreen screen, List<String> orderedPages) {
        return null;
    }

    default boolean useNextUntilFinalPage(DestinyScreen screen) {
        return false;
    }

    default Set<String> attentionPages(DestinyContext ctx, String pageId) {
        return Set.of();
    }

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

    default void onVillagerDataLoaded(DestinyScreen screen, CompoundTag data) {}

    default void onScreenTick(DestinyContext ctx) {}

    default void onScreenRemoved(DestinyScreen screen) {}

    default void buildPage(DestinyContext ctx, String pageId, EditorLayout.Rect contentArea) {}

    default void renderPage(DestinyContext ctx, String pageId, GuiGraphics g, EditorLayout.Rect contentArea,
                            int mouseX, int mouseY, float partialTick) {}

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

    default boolean closeTransientControl(DestinyContext ctx, String pageId) {
        return false;
    }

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

    default List<SheetSummaryEntry> sheetIdentitySummary(DestinyContext ctx, String pageId) {
        return List.of();
    }

    @Nullable
    default DestinyPreviewSpec customizePreview(DestinyContext ctx, String pageId, LivingEntity defaultSubject,
                                                @Nullable Component defaultHint) {
        return null;
    }

    default AcceptState evaluateAccept(DestinyContext ctx, String pageId) {
        return AcceptState.READY;
    }

    default boolean interceptAccept(DestinyContext ctx, Runnable resumeNativeAccept) {
        return false;
    }
}
