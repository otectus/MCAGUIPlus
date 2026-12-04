package com.otectus.mcaguiplus.client.screen;

import com.otectus.mcaguiplus.client.data.PageCatalog;
import com.otectus.mcaguiplus.client.theme.GuiTheme;
import com.otectus.mcaguiplus.client.theme.ThemeColor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/**
 * A dock (or rail) tile for one editor page: the page's icon on a themed tile, framed when selected, with the page
 * name and description as its tooltip. Clicking opens the page through MCA's own {@code setPage}.
 */
public class PageTile extends AbstractButton {
    private final String pageId;
    private final ItemStack icon;
    private final boolean selected;
    private final Consumer<String> open;

    public PageTile(int x, int y, int width, int height, String pageId, boolean selected, Consumer<String> open) {
        super(x, y, width, height, PageCatalog.title(pageId));
        this.pageId = pageId;
        this.icon = PageCatalog.icon(pageId);
        this.selected = selected;
        this.open = open;
        MutableComponent tip = PageCatalog.title(pageId).copy().withStyle(ChatFormatting.BOLD);
        Component desc = PageCatalog.description(pageId);
        if (!desc.getString().isEmpty()) {
            tip.append(Component.literal("\n")).append(desc.copy().withStyle(ChatFormatting.GRAY));
        }
        setTooltip(Tooltip.create(tip));
    }

    public String pageId() {
        return pageId;
    }

    @Override
    public void onPress() {
        if (!selected) {
            open.accept(pageId);
        }
    }

    @Override
    public void playDownSound(net.minecraft.client.sounds.SoundManager manager) {
        if (!selected) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        GuiTheme theme = GuiTheme.get();
        int x = getX();
        int y = getY();
        int width = getWidth();
        int height = getHeight();
        theme.draw(g, isHoveredOrFocused() && !selected ? "tile_hover" : "tile", x, y, width, height);
        boolean labeled = width > height;
        int iconX = labeled ? x + 5 : x + (width - 16) / 2;
        GuiRenderUtils.renderIcon(g, icon, iconX, y + (height - 16) / 2);
        if (labeled) {
            var font = Minecraft.getInstance().font;
            var label = GuiRenderUtils.truncate(font, getMessage(), width - 28);
            GuiRenderUtils.text(g, font, label, x + 24, y + (height - font.lineHeight) / 2 + 1,
                    ThemeColor.TEXT);
        }
        if (selected) {
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 210.0F);
            theme.draw(g, "tile_selected", x - 1, y - 1, width + 2, height + 2);
            g.pose().popPose();
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
