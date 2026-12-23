package com.otectus.mcaguiplus.client.screen;

import com.otectus.mcaguiplus.client.theme.GuiTheme;
import com.otectus.mcaguiplus.client.theme.ThemeColor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Shared theme-driven drawing helpers. All surfaces come from {@link GuiTheme} sprites.
 */
public final class GuiRenderUtils {
    private static volatile ItemStack fallbackIcon;

    private GuiRenderUtils() {}

    private static ItemStack fallbackPaper() {
        ItemStack cached = fallbackIcon;
        if (cached == null) {
            cached = new ItemStack(Items.PAPER);
            fallbackIcon = cached;
        }
        return cached;
    }

    public static void sprite(GuiGraphics g, String name, EditorLayout.Rect r) {
        GuiTheme.get().draw(g, name, r.x, r.y, r.w, r.h);
    }

    public static void sprite(GuiGraphics g, String name, int x, int y, int w, int h) {
        GuiTheme.get().draw(g, name, x, y, w, h);
    }

    public static void text(GuiGraphics g, Font font, Component text, int x, int y, ThemeColor color) {
        GuiTheme theme = GuiTheme.get();
        g.drawString(font, text, x, y, theme.color(color), theme.textShadow());
    }

    public static void text(GuiGraphics g, Font font, FormattedCharSequence text, int x, int y, ThemeColor color) {
        GuiTheme theme = GuiTheme.get();
        g.drawString(font, text, x, y, theme.color(color), theme.textShadow());
    }

    public static void text(GuiGraphics g, Font font, String text, int x, int y, ThemeColor color) {
        GuiTheme theme = GuiTheme.get();
        g.drawString(font, text, x, y, theme.color(color), theme.textShadow());
    }

    public static void centeredText(GuiGraphics g, Font font, Component text, int centerX, int y, ThemeColor color) {
        text(g, font, text, centerX - font.width(text) / 2, y, color);
    }

    /** Text drawn over the dark preview stage (uses the stage shadow flag). */
    public static void stageText(GuiGraphics g, Font font, Component text, int x, int y, ThemeColor color) {
        GuiTheme theme = GuiTheme.get();
        g.drawString(font, text, x, y, theme.color(color), theme.stageTextShadow());
    }

    /** Formatted text drawn over the dark preview stage (uses the stage shadow flag). */
    public static void stageText(GuiGraphics g, Font font, FormattedCharSequence text, int x, int y, ThemeColor color) {
        GuiTheme theme = GuiTheme.get();
        g.drawString(font, text, x, y, theme.color(color), theme.stageTextShadow());
    }

    /** Small label plate drawn with the theme's {@code badge} sprite. Returns its width. */
    public static int drawBadge(GuiGraphics g, Font font, Component text, int x, int y, ThemeColor textColor) {
        int w = badgeWidth(font, text);
        int h = font.lineHeight + 4;
        sprite(g, "badge", x, y, w, h);
        GuiTheme theme = GuiTheme.get();
        g.drawString(font, text, x + 4, y + 2, theme.color(textColor), theme.stageTextShadow());
        return w;
    }

    public static int badgeWidth(Font font, Component text) {
        return font.width(text) + 8;
    }

    public static void renderIcon(GuiGraphics g, ItemStack stack, int x, int y) {
        ItemStack toRender = (stack == null || stack.isEmpty()) ? fallbackPaper() : stack;
        try {
            g.renderItem(toRender, x, y);
        } catch (Throwable t) {
            g.renderItem(fallbackPaper(), x, y);
        }
    }

    /** Wrapped vanilla tooltip that stays on screen. */
    public static void tooltip(GuiGraphics g, Font font, List<Component> lines, int mouseX, int mouseY, int screenW) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        int maxWidth = Math.max(100, Math.min(240, screenW - 24));
        List<FormattedCharSequence> out = new ArrayList<>();
        for (Component line : lines) {
            if (line.getString().isEmpty()) {
                out.add(FormattedCharSequence.EMPTY);
                continue;
            }
            out.addAll(font.split(line, maxWidth));
        }
        g.renderTooltip(font, out, mouseX, mouseY);
    }

    /** Style-preserving truncation with a trailing ellipsis. */
    public static FormattedCharSequence truncate(Font font, Component text, int maxWidth) {
        if (maxWidth <= 8) {
            return FormattedCharSequence.EMPTY;
        }
        if (font.width(text) <= maxWidth) {
            return text.getVisualOrderText();
        }
        FormattedText cut = font.substrByWidth(text, Math.max(0, maxWidth - font.width("...")));
        return Language.getInstance().getVisualOrder(FormattedText.composite(cut, FormattedText.of("...", text.getStyle())));
    }

    public static String truncate(Font font, String text, int maxWidth) {
        if (maxWidth <= 8) {
            return "";
        }
        if (font.width(text) <= maxWidth) {
            return text;
        }
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width("..."))) + "...";
    }

    /** Fills a rectangle with an opaque colour (swatches only; panels always use sprites). */
    public static void swatch(GuiGraphics g, int x, int y, int w, int h, int rgb) {
        sprite(g, "swatch", x, y, w, h);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF000000 | (rgb & 0xFFFFFF));
    }

    /** First translatable key of a component, if any. */
    public static Optional<String> key(Component c) {
        if (c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc) {
            return Optional.of(tc.getKey());
        }
        return Optional.empty();
    }
}
