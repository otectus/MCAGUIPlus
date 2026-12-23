package com.otectus.mcaguiplus.client.screen;

import com.otectus.mcaguiplus.client.api.DestinyPageContributor;
import com.otectus.mcaguiplus.client.compat.TownsteadCompat;
import com.otectus.mcaguiplus.client.data.PageCatalog;
import com.otectus.mcaguiplus.client.theme.GuiTheme;
import com.otectus.mcaguiplus.client.theme.ThemeColor;
import forge.net.conczin.mca.client.resources.ColorPalette;
import forge.net.conczin.mca.client.resources.EyeTextureLayers;
import forge.net.conczin.mca.entity.VillagerEntityMCA;
import forge.net.conczin.mca.entity.VillagerLike;
import forge.net.conczin.mca.entity.ai.Genetics;
import forge.net.conczin.mca.entity.ai.Traits;
import forge.net.conczin.mca.entity.ai.relationship.Gender;
import forge.net.conczin.mca.entity.ai.relationship.Personality;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Read-only character sheet beside the editor, in the shape of Origins GUI+'s details panel: a header with icon,
 * name and a summary line, then a scrollable body of personality, trait cards, appearance (with colour swatches),
 * relations and gene meters. Everything is read live from the edited villager, so every edit shows here at once.
 */
public final class CharacterSheet {
    private static final int PAD = 8;
    private static final int HEADER_H = 30;
    private static final int ICON = 22;
    private static final int SCROLL_W = 6;
    private static final int METER_H = 6;
    private static final Genetics.GeneType[] METER_GENES = {
            Genetics.SIZE, Genetics.WIDTH, Genetics.BREAST, Genetics.MELANIN, Genetics.HEMOGLOBIN,
            Genetics.EUMELANIN, Genetics.PHEOMELANIN, Genetics.EYE_BRIGHTNESS, Genetics.VOICE, Genetics.VOICE_TONE
    };
    private static final ResourceLocation FEMALE_EGG_ID = new ResourceLocation("mca", "female_villager_spawn_egg");
    private static final ResourceLocation MALE_EGG_ID = new ResourceLocation("mca", "male_villager_spawn_egg");
    @Nullable private static volatile ItemStack cachedPlayerIcon;
    @Nullable private static volatile ItemStack cachedFemaleEggIcon;
    @Nullable private static volatile ItemStack cachedMaleEggIcon;

    private record Hover(EditorLayout.Rect rect, List<Component> lines) {}

    private final List<Hover> hovers = new ArrayList<>();
    private EditorLayout.Rect viewport = EditorLayout.Rect.EMPTY;
    private EditorLayout.Rect track = EditorLayout.Rect.EMPTY;
    private int scroll;
    private int maxScroll;
    private boolean draggingBar;

    public record Data(Component name, VillagerEntityMCA villager, boolean player, @Nullable CompoundTag villagerData,
                       VillagerLike.PlayerModel model, List<DestinyPageContributor.SheetSummaryEntry> identitySummary) {
        public Data(Component name, VillagerEntityMCA villager, boolean player, @Nullable CompoundTag villagerData,
                    VillagerLike.PlayerModel model) {
            this(name, villager, player, villagerData, model, List.of());
        }
    }

    public void render(GuiGraphics g, Font font, EditorLayout.Rect panel, Data data, int mouseX, int mouseY) {
        hovers.clear();
        GuiRenderUtils.sprite(g, "sheet", panel);
        VillagerEntityMCA v = data.villager();

        // Header: icon slot, name, summary line.
        EditorLayout.Rect header = new EditorLayout.Rect(panel.x + PAD, panel.y + 6, panel.w - PAD * 2, HEADER_H);
        int iconY = header.y + (header.h - ICON) / 2;
        GuiRenderUtils.sprite(g, "slot", header.x, iconY, ICON, ICON);
        GuiRenderUtils.renderIcon(g, icon(v, data.player()), header.x + (ICON - 16) / 2, iconY + (ICON - 16) / 2);
        int textX = header.x + ICON + 6;
        int textW = header.right() - textX;
        Component name = data.name().getString().isBlank()
                ? Component.translatable("gui.mcaguiplus.sheet.unnamed")
                : data.name();
        GuiRenderUtils.text(g, font, GuiRenderUtils.truncate(font, name.copy().withStyle(ChatFormatting.BOLD), textW), textX, header.y + 5, ThemeColor.SHEET_NAME);
        GuiRenderUtils.text(g, font, GuiRenderUtils.truncate(font, summary(v, data.player()), textW), textX, header.y + 5 + font.lineHeight + 2, ThemeColor.SUBTITLE);
        GuiRenderUtils.sprite(g, "divider", header.x, header.bottom() + 1, header.w, GuiTheme.get().spriteHeight("divider", 2));

        int vpTop = header.bottom() + 6;
        viewport = new EditorLayout.Rect(panel.x + PAD, vpTop, panel.w - PAD * 2 - SCROLL_W - 3, Math.max(20, panel.bottom() - PAD - vpTop));
        track = new EditorLayout.Rect(viewport.right() + 3, vpTop, SCROLL_W, viewport.h);

        TownsteadCompat.RootInfo root = TownsteadCompat.rootInfo(v);
        int contentH = body(g, font, data, root, viewport.y, false, mouseX, mouseY);
        maxScroll = Math.max(0, contentH - viewport.h);
        scroll = Mth.clamp(scroll, 0, maxScroll);
        g.enableScissor(viewport.x, viewport.y, viewport.right(), viewport.bottom());
        try {
            body(g, font, data, root, viewport.y - scroll, true, mouseX, mouseY);
        } finally {
            g.disableScissor();
        }
        if (maxScroll > 0) {
            GuiRenderUtils.sprite(g, "scroll_track", track);
            int thumbH = Math.max(14, Math.round(track.h * (track.h / (float) (track.h + maxScroll))));
            int thumbY = track.y + 1 + Math.round((scroll / (float) maxScroll) * Math.max(0, track.h - 2 - thumbH));
            boolean hot = draggingBar || (mouseX >= track.x && mouseX < track.right() && mouseY >= thumbY && mouseY < thumbY + thumbH);
            GuiRenderUtils.sprite(g, hot ? "scroll_thumb_hover" : "scroll_thumb", track.x + 1, thumbY, track.w - 2, thumbH);
        }
    }

    /** Lays out (and, when {@code draw}, paints) the scrolling body; returns its height. */
    private int body(GuiGraphics g, Font font, Data data, @Nullable TownsteadCompat.RootInfo root, int top, boolean draw, int mouseX, int mouseY) {
        VillagerEntityMCA v = data.villager();
        int x = viewport.x;
        int w = viewport.w;
        int y = top;
        boolean visibleBand;

        if (data.identitySummary() != null && !data.identitySummary().isEmpty()) {
            y = heading(g, font, Component.translatable("gui.mcaguiplus.sheet.identity"), x, y, w, draw);
            for (DestinyPageContributor.SheetSummaryEntry entry : data.identitySummary()) {
                y = row(g, font, entry.label(), entry.value(), x, y, w, draw);
                if (entry.detail() != null && !entry.detail().getString().isBlank()) {
                    if (draw && y + font.lineHeight >= viewport.y && y <= viewport.bottom()) {
                        GuiRenderUtils.text(g, font, GuiRenderUtils.truncate(font, entry.detail(), w - 6), x + 4, y, ThemeColor.TEXT_MUTED);
                    }
                    y += font.lineHeight + 2;
                }
            }
            y += 4;
        }

        boolean suppressDuplicateRoot = data.identitySummary() != null && !data.identitySummary().isEmpty();
        if (root != null && !suppressDuplicateRoot) {
            y = heading(g, font, Component.translatable("gui.mcaguiplus.sheet.root"), x, y, w, draw);
            if (draw) {
                GuiRenderUtils.text(g, font, GuiRenderUtils.truncate(font,
                                Component.literal(orNone(root.name())).withStyle(ChatFormatting.BOLD), w - 4),
                        x + 2, y, ThemeColor.CARD_TITLE);
            }
            y += font.lineHeight + 3;
            y = optionalRow(g, font, "gui.mcaguiplus.sheet.species", root.species(), x, y, w, draw);
            y = optionalRow(g, font, "gui.mcaguiplus.sheet.ancestry", root.ancestry(), x, y, w, draw);
            y = optionalRow(g, font, "gui.mcaguiplus.sheet.lineage", root.lineage(), x, y, w, draw);
            if (!root.backstory().isBlank()) {
                List<FormattedCharSequence> lines = font.split(Component.literal(root.backstory()), w - 6);
                int shown = Math.min(3, lines.size());
                int start = y;
                for (int i = 0; i < shown; i++) {
                    if (draw) {
                        GuiRenderUtils.text(g, font, lines.get(i), x + 3, y, ThemeColor.CARD_TEXT);
                    }
                    y += font.lineHeight + 1;
                }
                if (draw && lines.size() > shown) {
                    hover(new EditorLayout.Rect(x, start, w, y - start),
                            List.of(Component.literal(root.name()).withStyle(ChatFormatting.BOLD), Component.literal(root.backstory())),
                            mouseX, mouseY);
                }
                y += 4;
            }
            y += 3;
        }

        // Personality (villagers only).
        if (!data.player()) {
            Personality p = v.getVillagerBrain().getPersonality();
            y = heading(g, font, Component.translatable("gui.mcaguiplus.sheet.personality"), x, y, w, draw);
            if (p != null && p != Personality.UNASSIGNED) {
                if (draw) {
                    GuiRenderUtils.text(g, font, p.getName().copy().withStyle(ChatFormatting.BOLD), x + 2, y, ThemeColor.CARD_TITLE);
                }
                y += font.lineHeight + 2;
                for (FormattedCharSequence line : font.split(p.getDescription(), w - 4)) {
                    if (draw) {
                        GuiRenderUtils.text(g, font, line, x + 2, y, ThemeColor.TEXT);
                    }
                    y += font.lineHeight + 1;
                }
            } else {
                y = muted(g, font, Component.translatable("gui.mcaguiplus.sheet.none"), x, y, draw);
            }
            y += 6;
        }

        // Traits as cards.
        y = heading(g, font, Component.translatable("gui.mcaguiplus.sheet.traits"), x, y, w, draw);
        List<Traits.Trait> traits = new ArrayList<>(v.getTraits().getTraits());
        traits.sort(Comparator.comparing(t -> t.getName().getString()));
        if (traits.isEmpty()) {
            y = muted(g, font, Component.translatable("gui.mcaguiplus.sheet.no_traits"), x, y, draw);
        }
        for (Traits.Trait t : traits) {
            List<FormattedCharSequence> desc = font.split(t.getDescription(), w - 12);
            int lines = Math.min(desc.size(), 3);
            int cardH = 10 + font.lineHeight + (lines > 0 ? lines * (font.lineHeight + 1) + 2 : 0);
            visibleBand = y + cardH >= viewport.y && y <= viewport.bottom();
            if (draw && visibleBand) {
                GuiRenderUtils.sprite(g, "card", x, y, w, cardH);
                GuiRenderUtils.text(g, font, GuiRenderUtils.truncate(font, t.getName().copy().withStyle(ChatFormatting.BOLD), w - 12), x + 6, y + 5, ThemeColor.CARD_TITLE);
                int ly = y + 5 + font.lineHeight + 3;
                for (int i = 0; i < lines; i++) {
                    GuiRenderUtils.text(g, font, desc.get(i), x + 6, ly, ThemeColor.CARD_TEXT);
                    ly += font.lineHeight + 1;
                }
                if (desc.size() > lines) {
                    hover(new EditorLayout.Rect(x, y, w, cardH), List.of(t.getName().copy().withStyle(ChatFormatting.BOLD), t.getDescription()), mouseX, mouseY);
                }
            }
            y += cardH + 3;
        }
        y += 4;

        // Appearance.
        y = heading(g, font, Component.translatable("gui.mcaguiplus.sheet.appearance"), x, y, w, draw);
        if (data.player()) {
            y = row(g, font, Component.translatable("gui.mcaguiplus.sheet.model"), modelName(data.model()), x, y, w, draw);
        }
        y = row(g, font, Component.translatable("gui.mcaguiplus.sheet.skin"), Component.literal(orNone(PageCatalog.prettify(v.getSkin()))), x, y, w, draw);
        y = row(g, font, Component.translatable("gui.mcaguiplus.sheet.clothes"), Component.literal(orNone(outfitName(v.getClothes()))), x, y, w, draw);
        String hair = v.getHairStyleId();
        if (hair == null || hair.isBlank()) {
            hair = v.getHairBase();
        }
        y = row(g, font, Component.translatable("gui.mcaguiplus.sheet.hair"), Component.literal(orNone(PageCatalog.prettify(hair))), x, y, w, draw);
        // Colour swatches: skin, hair, eyes (both eyes when heterochromatic).
        int sw = 14;
        int sy = y + 2;
        int sx = x + 2;
        boolean hetero = v.getTraits().hasTrait(Traits.HETEROCHROMIA);
        int[] colors = {skinColor(v), hairColor(v), EyeTextureLayers.getStaticEyeColor(v, false), hetero ? EyeTextureLayers.getStaticEyeColor(v, true) : -1};
        String[] keys = {"gui.mcaguiplus.sheet.skin_color", "gui.mcaguiplus.sheet.hair_color", hetero ? "gui.mcaguiplus.sheet.right_eye" : "gui.mcaguiplus.sheet.eye_color", "gui.mcaguiplus.sheet.left_eye"};
        for (int i = 0; i < colors.length; i++) {
            if (i == 3 && !hetero) {
                continue;
            }
            if (draw && sy + sw >= viewport.y && sy <= viewport.bottom()) {
                GuiRenderUtils.swatch(g, sx, sy, sw, sw, colors[i]);
                hover(new EditorLayout.Rect(sx, sy, sw, sw), List.of(Component.translatable(keys[i]),
                        Component.literal(String.format("#%06X", colors[i] & 0xFFFFFF)).withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
            }
            sx += sw + 4;
        }
        y = sy + sw + 8;

        // Relations and standing (villagers only).
        if (!data.player()) {
            CompoundTag nbt = data.villagerData();
            boolean any = false;
            int start = y;
            y = heading(g, font, Component.translatable("gui.mcaguiplus.sheet.relations"), x, y, w, draw);
            if (nbt != null) {
                for (String who : new String[]{"Father", "Mother", "Spouse"}) {
                    String value = nbt.getString("FamilyTree" + who + "Name");
                    if (!value.isBlank()) {
                        any = true;
                        y = row(g, font, Component.translatable("gui.villager_editor.relation." + who.toLowerCase(java.util.Locale.ROOT)),
                                Component.literal(value), x, y, w, draw);
                    }
                }
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                any = true;
                int hearts = v.getVillagerBrain().getMemoriesForPlayer(mc.player).getHearts();
                y = row(g, font, Component.translatable("gui.mcaguiplus.sheet.hearts"), Component.literal(String.valueOf(hearts)), x, y, w, draw);
                y = row(g, font, Component.translatable("gui.mcaguiplus.sheet.mood"), Component.literal(String.valueOf(v.getVillagerBrain().getMoodValue())), x, y, w, draw);
            }
            if (!any) {
                y = muted(g, font, Component.translatable("gui.mcaguiplus.sheet.none"), x, y, draw);
            }
            y += 6;
            if (y == start) {
                y = start;
            }
        }

        // Genetics meters.
        y = heading(g, font, Component.translatable("gui.mcaguiplus.sheet.genetics"), x, y, w, draw);
        Genetics genetics = v.getGenetics();
        int labelW = Math.min(76, w / 2);
        for (Genetics.GeneType gene : METER_GENES) {
            float value = Mth.clamp(genetics.getGene(gene), 0.0F, 1.0F);
            Component label = Component.translatable(gene.getTranslationKey());
            if (draw && y + font.lineHeight >= viewport.y && y <= viewport.bottom()) {
                GuiRenderUtils.text(g, font, GuiRenderUtils.truncate(font, label, labelW - 4), x + 2, y, ThemeColor.SHEET_LABEL);
                int mx = x + labelW;
                int mw = w - labelW - 2;
                int my = y + (font.lineHeight - METER_H) / 2;
                GuiTheme theme = GuiTheme.get();
                theme.draw(g, "meter_track", mx, my, mw, METER_H);
                int fill = Math.round((mw - 2) * value);
                if (fill > 0 && !theme.drawTinted(g, "meter_fill", mx + 1, my + 1, fill, METER_H - 2, theme.color(ThemeColor.METER_FILL))) {
                    g.fill(mx + 1, my + 1, mx + 1 + fill, my + METER_H - 1, theme.color(ThemeColor.METER_FILL));
                }
                hover(new EditorLayout.Rect(x, y - 1, w, font.lineHeight + 2),
                        List.of(Component.translatable("gene.tooltip", label, Math.round(value * 100))), mouseX, mouseY);
            }
            y += font.lineHeight + 3;
        }
        return y - top + 4;
    }

    private int heading(GuiGraphics g, Font font, Component text, int x, int y, int w, boolean draw) {
        if (draw) {
            GuiRenderUtils.text(g, font, text.copy().withStyle(ChatFormatting.BOLD), x + 2, y, ThemeColor.HEADING);
            GuiRenderUtils.sprite(g, "divider", x, y + font.lineHeight + 1, w, GuiTheme.get().spriteHeight("divider", 2));
        }
        return y + font.lineHeight + 6;
    }

    private int muted(GuiGraphics g, Font font, Component text, int x, int y, boolean draw) {
        if (draw) {
            GuiRenderUtils.text(g, font, text, x + 4, y, ThemeColor.EMPTY_TEXT);
        }
        return y + font.lineHeight + 3;
    }

    private int row(GuiGraphics g, Font font, Component label, Component value, int x, int y, int w, boolean draw) {
        if (draw && y + font.lineHeight >= viewport.y && y <= viewport.bottom()) {
            GuiRenderUtils.text(g, font, label, x + 2, y, ThemeColor.SHEET_LABEL);
            int lw = font.width(label) + 8;
            FormattedCharSequence v = GuiRenderUtils.truncate(font, value, Math.max(10, w - lw - 2));
            GuiRenderUtils.text(g, font, v, x + w - 2 - font.width(v), y, ThemeColor.SHEET_VALUE);
        }
        return y + font.lineHeight + 3;
    }

    private int optionalRow(GuiGraphics g, Font font, String key, String value, int x, int y, int w, boolean draw) {
        return value.isBlank() ? y : row(g, font, Component.translatable(key), Component.literal(value), x, y, w, draw);
    }

    private void hover(EditorLayout.Rect rect, List<Component> lines, int mouseX, int mouseY) {
        if (rect.contains(mouseX, mouseY) && viewport.contains(mouseX, mouseY)) {
            hovers.add(new Hover(rect, lines));
        }
    }

    public void renderTooltip(GuiGraphics g, Font font, int mouseX, int mouseY, int screenW) {
        for (Hover h : hovers) {
            if (h.rect().contains(mouseX, mouseY)) {
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, 300.0F);
                GuiRenderUtils.tooltip(g, font, h.lines(), mouseX, mouseY, screenW);
                g.pose().popPose();
                return;
            }
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta, EditorLayout.Rect panel) {
        if (panel.contains(mouseX, mouseY) && maxScroll > 0) {
            scroll = Mth.clamp(scroll - (int) Math.round(delta * 16.0), 0, maxScroll);
            return true;
        }
        return false;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && maxScroll > 0 && track.contains(mouseX, mouseY)) {
            draggingBar = true;
            dragTo(mouseY);
            return true;
        }
        return false;
    }

    public boolean mouseDragged(double mouseY) {
        if (!draggingBar) {
            return false;
        }
        dragTo(mouseY);
        return true;
    }

    public void mouseReleased() {
        draggingBar = false;
    }

    private void dragTo(double mouseY) {
        float frac = (float) Mth.clamp((mouseY - track.y) / Math.max(1.0, track.h), 0.0, 1.0);
        scroll = Math.round(frac * maxScroll);
    }

    private static Component summary(VillagerEntityMCA v, boolean player) {
        Component age = v.getAgeState().getName();
        Component gender = Gender.getText(v.getGenetics().getGender());
        Component profession = player ? Component.translatable("gui.mcaguiplus.sheet.player") : v.getProfessionText();
        return Component.translatable("gui.mcaguiplus.sheet.summary", age, gender, profession);
    }

    private static Component modelName(VillagerLike.PlayerModel model) {
        return switch (model) {
            case PLAYER -> Component.translatable("gui.villager_editor.player_skin");
            case VANILLA -> Component.translatable("gui.villager_editor.vanilla_skin");
            default -> Component.translatable("gui.villager_editor.villager_skin");
        };
    }

    private static ItemStack icon(VillagerEntityMCA v, boolean player) {
        if (player) {
            ItemStack cached = cachedPlayerIcon;
            if (cached == null) {
                cached = new ItemStack(Items.PLAYER_HEAD);
                cachedPlayerIcon = cached;
            }
            return cached;
        }
        if (v.getGenetics().getGender() == Gender.FEMALE) {
            ItemStack cached = cachedFemaleEggIcon;
            if (cached == null) {
                Item item = BuiltInRegistries.ITEM.get(FEMALE_EGG_ID);
                cached = new ItemStack(item == Items.AIR ? Items.VILLAGER_SPAWN_EGG : item);
                cachedFemaleEggIcon = cached;
            }
            return cached;
        }
        ItemStack cached = cachedMaleEggIcon;
        if (cached == null) {
            Item item = BuiltInRegistries.ITEM.get(MALE_EGG_ID);
            cached = new ItemStack(item == Items.AIR ? Items.VILLAGER_SPAWN_EGG : item);
            cachedMaleEggIcon = cached;
        }
        return cached;
    }

    /** MCA files jobless outfits under a "none" profession folder; show those as casual wear. */
    private static String outfitName(String id) {
        String name = PageCatalog.prettify(id);
        if (name.equals("None") || name.startsWith("None ")) {
            return Component.translatable("gui.mcaguiplus.sheet.casual").getString() + name.substring(4);
        }
        return name;
    }

    private static String orNone(String s) {
        return s == null || s.isBlank() ? Component.translatable("gui.mcaguiplus.sheet.none").getString() : s;
    }

    /** MCA's "no dye" skin value is opaque black; otherwise the natural colour from melanin and hemoglobin. */
    private static int skinColor(VillagerEntityMCA v) {
        int dye = v.getSkinDye();
        if (dye != 0xFF000000) {
            return dye;
        }
        Genetics g = v.getGenetics();
        return rgb(ColorPalette.SKIN.getColor(g.getGene(Genetics.MELANIN), g.getGene(Genetics.HEMOGLOBIN), v.getInfectionProgress()));
    }

    private static int hairColor(VillagerEntityMCA v) {
        if (v.hasHairDye()) {
            return rgb(VillagerLike.unpackHairDyeRgb(v.getHairDye()));
        }
        Genetics g = v.getGenetics();
        float albinism = v.getTraits().hasTrait(Traits.ALBINISM) ? 0.1F : 1.0F;
        return rgb(ColorPalette.HAIR.getColor(g.getGene(Genetics.EUMELANIN) * albinism, g.getGene(Genetics.PHEOMELANIN) * albinism, 0.0F));
    }

    private static int rgb(float[] c) {
        if (c == null || c.length < 3) {
            return 0x808080;
        }
        int r = Mth.clamp(Math.round(c[0] * 255.0F), 0, 255);
        int gr = Mth.clamp(Math.round(c[1] * 255.0F), 0, 255);
        int b = Mth.clamp(Math.round(c[2] * 255.0F), 0, 255);
        return (r << 16) | (gr << 8) | b;
    }
}
