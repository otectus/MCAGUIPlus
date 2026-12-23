package com.otectus.mcaguiplus.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.otectus.mcaguiplus.McaGuiPlusMod;
import com.otectus.mcaguiplus.client.api.DestinyPageContributor;
import com.otectus.mcaguiplus.client.compat.TownsteadCompat;
import com.otectus.mcaguiplus.client.theme.GuiTheme;
import com.otectus.mcaguiplus.client.theme.ThemeColor;
import com.otectus.mcaguiplus.config.McaGuiPlusConfig;
import net.conczin.mca.client.gui.PreviewEntityAnimation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The editor's 3D preview stage and catalog cell entity renderer for MC 1.21.1 / MCA 7.8.5.
 * Uses MCA's public {@link PreviewEntityAnimation#renderEntityInInventory} so slim/wide {@code VillagerPlayerModel}
 * variants, clothing, hair layers, eyes, Townstead attachments, and EMF/CEM animations render cleanly.
 */
public final class EditorPreview {
    private static final float MIN_ZOOM = 0.6F;
    private static final float MAX_ZOOM = 2.2F;
    private static final long PAUSE_MS = 4000L;
    private static final AtomicBoolean LINKAGE_BROKEN = new AtomicBoolean(false);

    /**
     * Per-screen-instance failure tracking so transient runtime errors recover on page/selection change or reopen,
     * while structural {@link LinkageError}s remain session-latched.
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

        public void clearTransient() {
            failed = false;
            logged = false;
        }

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

    public void clearRenderFailure() {
        failureState.clearTransient();
    }

    public void noteContext(@Nullable String contextKey) {
        failureState.updateContext(contextKey);
    }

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

    /**
     * Renders a single catalog cell entity preview via MCA 7.8.5's public {@link PreviewEntityAnimation},
     * replacing the removed 10-argument {@code VillagerEditorScreen#renderPreviewEntity}.
     */
    public void renderCatalogCell(GuiGraphics g, EditorLayout.Rect cell, LivingEntity entity,
                                  float rotationOffset, int mouseX, int mouseY, boolean layered, boolean hovered) {
        if (failureState.isFailed() || cell.isEmpty()) {
            return;
        }
        if (entity.hasPose(Pose.SLEEPING) || entity.isSleeping()) {
            entity.clearSleepingPos();
            entity.setPose(Pose.STANDING);
        }

        float centerX = cell.cx();
        float centerY = cell.cy();
        float rawHeight = Math.max(0.3F, entity.getBbHeight());
        float baseScale = Math.min(cell.w * 0.72F, cell.h * (layered ? 0.42F : 0.46F));
        float pxPerBlock = Math.min(baseScale, (cell.h * 0.88F) / rawHeight);
        if (hovered) {
            pxPerBlock *= 1.07F;
        }
        float scale = Math.max(1.0F, pxPerBlock) / Math.max(0.01F, entity.getScale());

        float displayYaw = rotationOffset;
        float lookX = followMouse ? Mth.clamp((float) Math.atan((centerX - mouseX) / 40.0F), -0.85F, 0.85F) : 0.0F;
        float lookY = followMouse ? Mth.clamp((float) Math.atan((centerY - mouseY) / 40.0F), -0.75F, 0.75F) : 0.0F;
        float followX = lookX * Mth.cos(displayYaw * Mth.DEG_TO_RAD);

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

        g.enableScissor(cell.x, cell.y, cell.right(), cell.bottom());
        try {
            entity.yBodyRot = 180.0F + displayYaw + followX * 16.0F;
            entity.yBodyRotO = entity.yBodyRot;
            entity.setYRot(180.0F + displayYaw + followX * 32.0F);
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
            Vector3f translate = new Vector3f(0.0F, rawHeight / 2.0F, 0.0F);
            PreviewEntityAnimation.renderEntityInInventory(g, centerX, centerY, scale, translate, pose, camera, entity);
        } catch (Throwable t) {
            if (failureState.recordFailure(t)) {
                McaGuiPlusMod.LOGGER.error("MCA GUI+: catalog preview rendering failed; will retry on selection/page change", t);
            }
        } finally {
            g.disableScissor();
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

    private static void drawPedestal(GuiGraphics g, EditorLayout.Rect area, int floorY) {
        int pw = Math.min(area.w - 16, 96);
        int ph = Math.max(6, pw / 6);
        GuiTheme.get().draw(g, "pedestal", area.cx() - pw / 2, floorY - ph / 2, pw, ph);
    }

    private void drawFigure(GuiGraphics g, EditorLayout.Rect area, int floorY, LivingEntity entity, int mouseX, int mouseY,
                            float sizeFactor, float scaleMultiplier) {
        if (failureState.isFailed()) {
            return;
        }
        if (entity.hasPose(Pose.SLEEPING) || entity.isSleeping()) {
            entity.clearSleepingPos();
            entity.setPose(Pose.STANDING);
        }
        float rawHeight = Math.max(0.3F, entity.getBbHeight());
        float effectiveHeight = Math.max(0.3F, rawHeight * scaleMultiplier);
        float basePxPerBlock = Math.min(area.h * 0.36F, area.w * 0.56F) * zoom * sizeFactor;
        float availableH = Math.max(40.0F, (floorY - area.y - 24));
        float fitCap = availableH * 0.88F / rawHeight;
        float pxPerBlock = Math.min(basePxPerBlock * scaleMultiplier, fitCap * Math.max(1.0F, zoom));
        if (effectiveHeight < 0.95F) {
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
            float scale = Math.max(1.0F, pxPerBlock) / Math.max(0.01F, entity.getScale());
            PreviewEntityAnimation.renderEntityInInventory(
                    g, centerX, feetY, scale, new Vector3f(0.0F, 0.0F, 0.0F), pose, camera, entity);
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
