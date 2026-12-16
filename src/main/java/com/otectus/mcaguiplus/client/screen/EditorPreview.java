package com.otectus.mcaguiplus.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.otectus.mcaguiplus.McaGuiPlusMod;
import com.otectus.mcaguiplus.client.compat.TownsteadCompat;
import com.otectus.mcaguiplus.client.theme.GuiTheme;
import com.otectus.mcaguiplus.client.theme.ThemeColor;
import com.otectus.mcaguiplus.config.McaGuiPlusConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.util.Locale;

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
    private static boolean renderFailed;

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
        tickCamera();
        GuiTheme theme = GuiTheme.get();
        theme.draw(g, "stage", stage.x, stage.y, stage.w, stage.h);
        if (subject == null) {
            return;
        }
        int floorY = stage.bottom() - Math.max(16, stage.h / 9);
        if (compare != null) {
            int half = stage.w / 2;
            EditorLayout.Rect left = new EditorLayout.Rect(stage.x, stage.y, half, stage.h);
            EditorLayout.Rect right = new EditorLayout.Rect(stage.x + half, stage.y, stage.w - half, stage.h);
            drawPedestal(g, left, floorY);
            drawPedestal(g, right, floorY);
            g.enableScissor(stage.x + 1, stage.y + 1, stage.right() - 1, stage.bottom() - 1);
            try {
                drawFigure(g, left, floorY, subject, mouseX, mouseY, 0.82F);
                drawFigure(g, right, floorY, compare, mouseX, mouseY, 0.82F);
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

        drawPedestal(g, stage, floorY);
        g.enableScissor(stage.x + 1, stage.y + 1, stage.right() - 1, stage.bottom() - 1);
        try {
            drawFigure(g, stage, floorY, subject, mouseX, mouseY, 1.0F);
        } finally {
            g.disableScissor();
        }

        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 200.0F);
        int badgeY = stage.y + 6;
        Component height = Component.translatable("gui.mcaguiplus.preview.height",
                String.format(Locale.ROOT, "%.2f", subject.getBbHeight()));
        int leftW = GuiRenderUtils.badgeWidth(font, height);
        int rightW = ageBadge != null ? GuiRenderUtils.badgeWidth(font, ageBadge) : 0;
        if (leftW + rightW + 16 <= stage.w) {
            GuiRenderUtils.drawBadge(g, font, height, stage.x + 6, badgeY, ThemeColor.BADGE_HEIGHT);
        }
        if (ageBadge != null && rightW + 12 <= stage.w) {
            GuiRenderUtils.drawBadge(g, font, ageBadge, stage.right() - rightW - 6, badgeY, ThemeColor.BADGE_AGE);
        }
        int textY = stage.bottom() - font.lineHeight - 3;
        if (hint != null) {
            Component cut = Component.literal(GuiRenderUtils.truncate(font, hint.getString(), stage.w - 8));
            GuiRenderUtils.stageText(g, font, cut, stage.cx() - font.width(cut) / 2, textY, ThemeColor.STAGE_HINT);
            textY -= font.lineHeight + 2;
        }
        if (!hasDragged) {
            Component drag = Component.translatable("gui.mcaguiplus.preview.drag_hint");
            if (font.width(drag) + 8 <= stage.w) {
                GuiRenderUtils.stageText(g, font, drag, stage.cx() - font.width(drag) / 2, textY, ThemeColor.STAGE_HINT);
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
    private void drawFigure(GuiGraphics g, EditorLayout.Rect area, int floorY, LivingEntity entity, int mouseX, int mouseY, float sizeFactor) {
        if (renderFailed) {
            return;
        }
        float height = Math.max(0.3F, entity.getBbHeight());
        float pxPerBlock = area.h * 0.36F * zoom * sizeFactor;
        float maxPx = (area.h - 26) * 0.92F / height;
        pxPerBlock = Math.min(pxPerBlock, maxPx * Math.max(1.0F, zoom));

        float focusZoom = TownsteadCompat.focusZoom();
        float focusH = TownsteadCompat.focusHeight();
        float feetY = floorY;
        if (focusZoom > 1.01F) {
            pxPerBlock *= focusZoom;
            float t = Mth.clamp((focusZoom - 1.0F) / 0.5F, 0.0F, 1.0F);
            float focusFeet = area.cy() + focusH * height * pxPerBlock;
            feetY = Mth.lerp(t, floorY, focusFeet);
        }

        float centerX = area.cx();
        float centerY = feetY - height * pxPerBlock * 0.5F;
        float lookX = followMouse && !dragging ? (float) Math.atan((centerX - mouseX) / 40.0F) : 0.0F;
        float lookY = followMouse && !dragging ? (float) Math.atan((centerY - mouseY) / 40.0F) : 0.0F;
        float followX = lookX * Mth.cos(yaw * Mth.DEG_TO_RAD);

        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf camera = new Quaternionf().rotateX(lookY * 20.0F * Mth.DEG_TO_RAD);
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
            entity.yBodyRot = 180.0F + yaw + followX * 20.0F;
            entity.yBodyRotO = entity.yBodyRot;
            entity.setYRot(180.0F + yaw + followX * 40.0F);
            entity.yRotO = entity.getYRot();
            entity.setXRot(-lookY * 20.0F);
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
            renderFailed = true;
            McaGuiPlusMod.LOGGER.error("MCA GUI+: preview rendering failed; the stage stays empty for this session", t);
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
