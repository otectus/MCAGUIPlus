package com.otectus.mcaguiplus.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.otectus.mcaguiplus.McaGuiPlusMod;
import com.otectus.mcaguiplus.client.api.DestinyPageContributor;
import com.otectus.mcaguiplus.client.compat.TownsteadCompat;
import com.otectus.mcaguiplus.client.theme.GuiTheme;
import com.otectus.mcaguiplus.client.theme.ThemeColor;
import com.otectus.mcaguiplus.config.McaGuiPlusConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The editor's 3D preview stage: a themed well with a pedestal and the edited villager (or the player, when the
 * player model is selected), drawn through the game's entity renderer the way MCA's own preview is, so MCA bodies,
 * clothing, hair layers and Townstead race attachments all appear.
 * <p>
 * Camera: drag to turn, wheel to zoom, A/D or the arrow keys to turn, R to reset. Spin turns the figure while idle;
 * any edit pauses it and eases the figure back to face the camera so the change is visible.
 */
public final class EditorPreview {
    private static final float MIN_ZOOM = 0.6F;
    private static final float MAX_ZOOM = 2.2F;
    private static final long PAUSE_MS = 4000L;

    private static final AtomicBoolean LINKAGE_BROKEN = new AtomicBoolean(false);

    /**
     * Tracks entity-preview render failures per screen instance so a transient runtime error never blanks previews
     * across the entire client session. Structural {@link LinkageError}s remain session-latched while transient
     * {@link RuntimeException}s log once per failure context and recover on page/selection change or screen reopen.
     */
    public static final class FailureState {
        private final AtomicBoolean linkageLatch;
        private boolean failed;
        private boolean logged;
        @Nullable
        private Object contextKey;

        public FailureState() {
            this(LINKAGE_BROKEN);
        }

        public FailureState(AtomicBoolean linkageLatch) {
            this.linkageLatch = Objects.requireNonNull(linkageLatch, "linkageLatch");
        }

        public boolean isFailed() {
            return linkageLatch.get() || failed;
        }

        public boolean isLinkageBroken() {
            return linkageLatch.get();
        }

        /**
         * Records a failure and returns {@code true} if the caller should emit a log entry (once per failure state).
         */
        public boolean recordFailure(Throwable t) {
            if (t instanceof VirtualMachineError err) {
                throw err;
            }
            failed = true;
            if (t instanceof LinkageError) {
                return linkageLatch.compareAndSet(false, true);
            }
            if (!logged) {
                logged = true;
                return true;
            }
            return false;
        }

        /** Clears transient runtime failure state (e.g. on page switch, reset, or screen reopen). */
        public void clearTransient() {
            failed = false;
            logged = false;
        }

        /** Clears transient failure state whenever the previewed page or selection context changes. */
        public void updateContext(@Nullable Object nextContextKey) {
            if (!Objects.equals(contextKey, nextContextKey)) {
                contextKey = nextContextKey;
                clearTransient();
            }
        }
    }

    private float yaw;
    private float zoom = 1.0F;
    private boolean spin;
    private boolean followMouse;
    private boolean dragging;
    private boolean hasDragged;
    private boolean faceFront;
    private boolean keyLeft;
    private boolean keyRight;
    private double lastDragX;
    private long pausedUntil;
    private long lastFrameNanos = System.nanoTime();
    private final FailureState failureState = new FailureState();

    public EditorPreview() {
        this.spin = McaGuiPlusConfig.AUTO_ROTATE_PREVIEW.get();
        this.followMouse = McaGuiPlusConfig.FOLLOW_MOUSE_BY_DEFAULT.get();
    }

    public boolean spin() { return spin; }
    public boolean followMouse() { return followMouse; }
    public void toggleSpin() { spin = !spin; pausedUntil = 0L; }
    public void toggleFollow() { followMouse = !followMouse; }

    public void reset() {
        yaw = 0.0F;
        zoom = 1.0F;
        dragging = false;
        faceFront = false;
        failureState.clearTransient();
    }

    /** Resets transient preview failure state (called on page transitions so recovered states retry cleanly). */
    public void clearRenderFailure() {
        failureState.clearTransient();
    }

    /** Updates the current preview context key (e.g. page + hovered selection) and retries if the context changed. */
    public void noteContext(@Nullable String contextKey) {
        failureState.updateContext(contextKey);
    }

    /** An edit happened elsewhere on the screen: stop spinning for a moment and turn to face the camera. */
    public void noteEdit() {
        pausedUntil = System.currentTimeMillis() + PAUSE_MS;
        faceFront = true;
    }

    public boolean startDrag(double mouseX) {
        dragging = true;
        lastDragX = mouseX;
        faceFront = false;
        pausedUntil = System.currentTimeMillis() + PAUSE_MS;
        return true;
    }

    public boolean drag(double mouseX) {
        if (!dragging) {
            return false;
        }
        yaw = Mth.wrapDegrees(yaw + (float) ((mouseX - lastDragX) * 1.15));
        lastDragX = mouseX;
        hasDragged = true;
        return true;
    }

    public boolean dragging() {
        return dragging;
    }

    public void endDrag() {
        dragging = false;
    }

    public void zoomBy(double delta) {
        zoom = Mth.clamp(zoom + (float) delta * 0.1F, MIN_ZOOM, MAX_ZOOM);
        pausedUntil = System.currentTimeMillis() + PAUSE_MS;
    }

    public void setKeyRotation(boolean left, boolean pressed) {
        if (left) {
            keyLeft = pressed;
        } else {
            keyRight = pressed;
        }
        if (pressed) {
            faceFront = false;
            pausedUntil = System.currentTimeMillis() + PAUSE_MS;
        }
    }

    /** Advances the camera; call once per frame before drawing. */
    private void tickCamera() {
        long now = System.nanoTime();
        float dt = Math.min(0.1F, Math.max(0.0F, (now - lastFrameNanos) / 1_000_000_000.0F));
        lastFrameNanos = now;
        long wall = System.currentTimeMillis();
        if (keyLeft) {
            yaw = Mth.wrapDegrees(yaw + 120.0F * dt);
        }
        if (keyRight) {
            yaw = Mth.wrapDegrees(yaw - 120.0F * dt);
        }
        boolean paused = wall < pausedUntil;
        if (faceFront && !dragging) {
            yaw += (0.0F - Mth.wrapDegrees(yaw)) * Math.min(1.0F, dt * 6.0F);
            if (Math.abs(Mth.wrapDegrees(yaw)) < 0.3F) {
                yaw = 0.0F;
            }
            if (!paused) {
                faceFront = false;
            }
        } else if (spin && !dragging && !paused && !keyLeft && !keyRight) {
            yaw = Mth.wrapDegrees(yaw + dt * 24.0F);
        }
    }

    /**
     * Draws the stage well, pedestal and one figure (or two side by side for the preset comparison).
     *
     * @param compare     optional second figure; {@code labels} name both halves
     * @param hint        optional extra line under the figure (e.g. MCA's "customisation used for offspring")
     */
    public void render(GuiGraphics g, Font font, EditorLayout.Rect stage, @Nullable LivingEntity subject, @Nullable LivingEntity compare,
                       @Nullable Component[] labels, @Nullable Component ageBadge, @Nullable Component hint, int mouseX, int mouseY) {
        render(g, font, stage, subject, compare, labels, ageBadge, hint, null, mouseX, mouseY, 1.0F);
    }

    public void render(GuiGraphics g, Font font, EditorLayout.Rect stage, @Nullable LivingEntity subject, @Nullable LivingEntity compare,
                       @Nullable Component[] labels, @Nullable Component ageBadge, @Nullable Component hint,
                       @Nullable DestinyPageContributor.DestinyPreviewSpec spec, int mouseX, int mouseY, float partialTick) {
        tickCamera();
        GuiTheme theme = GuiTheme.get();
        theme.draw(g, "stage", stage.x, stage.y, stage.w, stage.h);
        LivingEntity activeSubject = (spec != null && spec.subject() != null) ? spec.subject() : subject;
        boolean hasCustomEntity = spec != null && spec.customEntityRenderer() != null;
        if (activeSubject == null && !hasCustomEntity) {
            return;
        }
        int floorY = stage.bottom() - Math.max(20, stage.h / 8);
        if (compare != null && activeSubject != null) {
            int half = stage.w / 2;
            EditorLayout.Rect left = new EditorLayout.Rect(stage.x, stage.y, half, stage.h);
            EditorLayout.Rect right = new EditorLayout.Rect(stage.x + half, stage.y, stage.w - half, stage.h);
            drawPedestal(g, left, floorY);
            drawPedestal(g, right, floorY);
            g.enableScissor(stage.x + 1, stage.y + 1, stage.right() - 1, stage.bottom() - 1);
            try {
                drawFigure(g, left, floorY, activeSubject, mouseX, mouseY, 0.82F, 1.0F);
                drawFigure(g, right, floorY, compare, mouseX, mouseY, 0.82F, 1.0F);
            } finally {
                g.disableScissor();
            }
            if (labels != null && labels.length >= 2) {
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, 200.0F);
                int by = stage.y + 6;
                GuiRenderUtils.drawBadge(g, font, labels[0], left.cx() - GuiRenderUtils.badgeWidth(font, labels[0]) / 2, by, ThemeColor.BADGE_TEXT);
                GuiRenderUtils.drawBadge(g, font, labels[1], right.cx() - GuiRenderUtils.badgeWidth(font, labels[1]) / 2, by, ThemeColor.BADGE_AGE);
                g.pose().popPose();
            }
            return;
        }

        float scaleMult = (spec != null && Float.isFinite(spec.scaleMultiplier()) && spec.scaleMultiplier() > 0.05F)
                ? spec.scaleMultiplier() : 1.0F;
        float centerX = stage.cx();
        float rawH = activeSubject != null ? Math.max(0.3F, activeSubject.getBbHeight()) : 1.8F;
        float estAvailableH = Math.max(40.0F, floorY - stage.y - 24);
        float estPx = Math.min(stage.h * 0.36F * zoom * scaleMult, estAvailableH * 0.88F / rawH * Math.max(1.0F, zoom));
        float estEyeY = floorY - rawH * estPx * 0.78F;
        float headYaw = followMouse && !dragging
                ? Mth.clamp((float) Math.atan((centerX - mouseX) / 40.0F) * 28.0F * Mth.cos(yaw * Mth.DEG_TO_RAD), -35.0F, 35.0F)
                : 0.0F;
        float headPitch = followMouse && !dragging
                ? Mth.clamp(-(float) Math.atan((estEyeY - mouseY) / 40.0F) * 18.0F, -20.0F, 20.0F)
                : 0.0F;

        drawPedestal(g, stage, floorY);
        g.enableScissor(stage.x + 1, stage.y + 1, stage.right() - 1, stage.bottom() - 1);
        try {
            if (hasCustomEntity) {
                try {
                    spec.customEntityRenderer().render(g, font, stage, floorY, yaw, zoom, headYaw, headPitch, mouseX, mouseY, partialTick);
                } catch (Throwable t) {
                    McaGuiPlusMod.LOGGER.warn("MCA GUI+: custom preview delegate failed; falling back to default preview", t);
                    if (activeSubject != null) {
                        drawFigure(g, stage, floorY, activeSubject, mouseX, mouseY, 1.0F, scaleMult);
                    }
                }
            } else if (activeSubject != null) {
                drawFigure(g, stage, floorY, activeSubject, mouseX, mouseY, 1.0F, scaleMult);
            }
            if (spec != null && spec.postEntityOverlay() != null) {
                try {
                    g.pose().pushPose();
                    g.pose().translate(0.0F, 0.0F, 180.0F);
                    spec.postEntityOverlay().render(g, font, stage, floorY, yaw, zoom, headYaw, headPitch, mouseX, mouseY, partialTick);
                    g.pose().popPose();
                } catch (Throwable t) {
                    McaGuiPlusMod.LOGGER.warn("MCA GUI+: preview overlay failed; continuing without cosmetic overlay", t);
                }
            }
        } finally {
            g.disableScissor();
        }

        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 200.0F);
        if (failureState.isFailed() && !hasCustomEntity) {
            Component unavailable = Component.translatable("gui.mcaguiplus.preview.unavailable");
            GuiRenderUtils.stageText(g, font, GuiRenderUtils.truncate(font, unavailable, Math.max(20, stage.w - 12)),
                    stage.cx() - Math.min(font.width(unavailable), Math.max(20, stage.w - 12)) / 2,
                    stage.cy() - font.lineHeight / 2, ThemeColor.STAGE_HINT);
        }
        int badgeY = stage.y + 6;
        Component height = (spec != null && spec.heightBadge() != null)
                ? spec.heightBadge()
                : Component.translatable("gui.mcaguiplus.preview.height",
                String.format(Locale.ROOT, "%.2f", activeSubject != null ? activeSubject.getBbHeight() * scaleMult : 1.8F * scaleMult));
        Component shownRightBadge = (spec != null && spec.rightBadge() != null)
                ? spec.rightBadge()
                : (spec != null && spec.overrideAgeBadge() ? spec.ageBadge() : ageBadge);
        int leftW = GuiRenderUtils.badgeWidth(font, height);
        int rightW = shownRightBadge != null ? GuiRenderUtils.badgeWidth(font, shownRightBadge) : 0;
        if (leftW + rightW + 16 <= stage.w) {
            GuiRenderUtils.drawBadge(g, font, height, stage.x + 6, badgeY, ThemeColor.BADGE_HEIGHT);
        }
        if (shownRightBadge != null && rightW + 12 <= stage.w) {
            GuiRenderUtils.drawBadge(g, font, shownRightBadge, stage.right() - rightW - 6, badgeY, ThemeColor.BADGE_AGE);
        }
        int textY = stage.bottom() - font.lineHeight - 3;
        if (!hasDragged) {
            Component drag = Component.translatable("gui.mcaguiplus.preview.drag_hint");
            if (font.width(drag) + 8 <= stage.w) {
                GuiRenderUtils.stageText(g, font, drag, stage.cx() - font.width(drag) / 2, textY, ThemeColor.STAGE_HINT);
                textY -= font.lineHeight + 2;
            }
        }
        Component effectiveHint = (spec != null && spec.hint() != null) ? spec.hint() : hint;
        if (effectiveHint != null && !effectiveHint.getString().isBlank()) {
            List<FormattedCharSequence> lines = font.split(effectiveHint, Math.max(40, stage.w - 10));
            int maxLines = Math.min(3, lines.size());
            for (int i = maxLines - 1; i >= 0; i--) {
                FormattedCharSequence line = lines.get(i);
                GuiRenderUtils.stageText(g, font, line, stage.cx() - font.width(line) / 2, textY, ThemeColor.STAGE_HINT);
                textY -= font.lineHeight + 1;
            }
        }
        g.pose().popPose();
    }

    private static void drawPedestal(GuiGraphics g, EditorLayout.Rect area, int floorY) {
        int pw = Math.min(area.w - 16, 96);
        int ph = Math.max(6, pw / 6);
        GuiTheme.get().draw(g, "pedestal", area.cx() - pw / 2, floorY - ph / 2, pw, ph);
    }

    /**
     * One figure through {@link InventoryScreen#renderEntityInInventory}, with MCA's own pose convention (body yaw
     * 180 faces the camera). The entity's rotations, {@code hurtTime}, {@code deathTime}, invisibility flag, and
     * Townstead's invisibility-fade state are saved and restored around rendering (cleared during the draw so
     * paused editor and Destiny screens never show a frozen damage flash, death tilt, or Destiny-invisibility
     * hidden body), and the depth buffer is cleared afterwards so the figure never hides GUI drawn later.
     */
    private void drawFigure(GuiGraphics g, EditorLayout.Rect area, int floorY, LivingEntity entity, int mouseX, int mouseY,
                            float sizeFactor, float scaleMultiplier) {
        if (failureState.isFailed()) {
            return;
        }
        float rawHeight = Math.max(0.3F, entity.getBbHeight());
        float effectiveHeight = Math.max(0.3F, rawHeight * scaleMultiplier);
        float basePxPerBlock = Math.min(area.h * 0.36F, area.w * 0.56F) * zoom * sizeFactor;
        // Fit extreme tall/tiny silhouettes inside the stage while keeping face and feet visible at reset.
        float availableH = Math.max(40.0F, (floorY - area.y - 24));
        float fitCap = availableH * 0.88F / rawHeight;
        float pxPerBlock = Math.min(basePxPerBlock * scaleMultiplier, fitCap * Math.max(1.0F, zoom));
        if (effectiveHeight < 0.95F) {
            // Keep very small races (e.g. Sprite 0.45x) clearly legible on the pedestal without clipping.
            float minVisualPx = availableH * 0.34F / rawHeight;
            pxPerBlock = Math.max(pxPerBlock, minVisualPx * zoom * sizeFactor);
        }

        float focusZoom = TownsteadCompat.focusZoom();
        float focusH = TownsteadCompat.focusHeight();
        float feetY = floorY;
        if (focusZoom > 1.01F) {
            pxPerBlock *= focusZoom;
            float t = Mth.clamp((focusZoom - 1.0F) / 0.5F, 0.0F, 1.0F);
            float focusFeet = area.cy() + focusH * rawHeight * pxPerBlock;
            feetY = Mth.lerp(t, floorY, focusFeet);
        }

        float centerX = area.cx();
        float centerY = feetY - rawHeight * pxPerBlock * 0.5F;
        float lookX = followMouse && !dragging ? Mth.clamp((float) Math.atan((centerX - mouseX) / 40.0F), -0.85F, 0.85F) : 0.0F;
        float lookY = followMouse && !dragging ? Mth.clamp((float) Math.atan((centerY - mouseY) / 40.0F), -0.75F, 0.75F) : 0.0F;
        float followX = lookX * Mth.cos(yaw * Mth.DEG_TO_RAD);

        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf camera = new Quaternionf().rotateX(lookY * 16.0F * Mth.DEG_TO_RAD);
        pose.mul(camera);

        float bodyRot = entity.yBodyRot;
        float bodyRotO = entity.yBodyRotO;
        float yRot = entity.getYRot();
        float yRotO = entity.yRotO;
        float xRot = entity.getXRot();
        float xRotO = entity.xRotO;
        float headRot = entity.yHeadRot;
        float headRotO = entity.yHeadRotO;
        int hurtTime = entity.hurtTime;
        int deathTime = entity.deathTime;
        boolean invisible = entity.isInvisible();
        Object savedInvisFade = null;
        boolean invisFadeSuspended = false;
        try {
            entity.yBodyRot = 180.0F + yaw + followX * 16.0F;
            entity.yBodyRotO = entity.yBodyRot;
            entity.setYRot(180.0F + yaw + followX * 32.0F);
            entity.yRotO = entity.getYRot();
            entity.setXRot(Mth.clamp(-lookY * 18.0F, -20.0F, 20.0F));
            entity.xRotO = entity.getXRot();
            entity.yHeadRot = entity.getYRot();
            entity.yHeadRotO = entity.getYRot();
            entity.hurtTime = 0;
            entity.deathTime = 0;
            entity.setInvisible(false);
            savedInvisFade = TownsteadCompat.suspendInvisFade(entity.getId());
            invisFadeSuspended = true;
            int scale = Math.max(1, Math.round(pxPerBlock));
            InventoryScreen.renderEntityInInventory(g, Math.round(centerX), Math.round(feetY), scale, pose, camera, entity);
        } catch (Throwable t) {
            if (failureState.recordFailure(t)) {
                if (failureState.isLinkageBroken()) {
                    McaGuiPlusMod.LOGGER.error("MCA GUI+: preview rendering failed due to linkage mismatch; disabling previews for this session", t);
                } else {
                    McaGuiPlusMod.LOGGER.error("MCA GUI+: preview rendering failed for this view; will retry on page/selection change or reopen", t);
                }
            }
        } finally {
            if (invisFadeSuspended) {
                TownsteadCompat.restoreInvisFade(entity.getId(), savedInvisFade);
            }
            entity.setInvisible(invisible);
            entity.yBodyRot = bodyRot;
            entity.yBodyRotO = bodyRotO;
            entity.setYRot(yRot);
            entity.yRotO = yRotO;
            entity.setXRot(xRot);
            entity.xRotO = xRotO;
            entity.yHeadRot = headRot;
            entity.yHeadRotO = headRotO;
            entity.hurtTime = hurtTime;
            entity.deathTime = deathTime;
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        }
    }
}
