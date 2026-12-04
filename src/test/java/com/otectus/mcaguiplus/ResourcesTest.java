package com.otectus.mcaguiplus;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otectus.mcaguiplus.client.theme.GuiTheme;
import com.otectus.mcaguiplus.client.theme.ThemeColor;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The built-in theme must resolve every sprite the screens draw and set every colour slot, and every language key
 * the source names must exist, so a fresh install never shows missing art or raw keys.
 */
class ResourcesTest {
    /** Every sprite name passed to the theme by the screens (resolved through GuiTheme's aliases). */
    private static final List<String> DRAWN_SPRITES = List.of(
            "header", "dock", "rail", "catalog", "narrative", "narrative_well", "editor", "editor_well", "sheet",
            "slot", "card", "divider", "scroll_track", "scroll_thumb", "scroll_thumb_hover", "swatch", "meter_track",
            "meter_fill", "tile", "tile_hover", "tile_selected", "tile_current", "stage", "pedestal", "badge",
            "field", "field_focused", "glyph_left", "glyph_right"
    );

    private static JsonObject json(String path) throws IOException {
        try (InputStream in = ResourcesTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path + " missing");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void defaultThemeResolvesEveryDrawnSpriteInsideItsAtlas() throws Exception {
        JsonObject theme = json("/assets/mcaguiplus/gui/theme.json");
        String texture = theme.get("texture").getAsString();
        JsonArray size = theme.getAsJsonArray("texture_size");
        String path = "/assets/" + texture.replace(":", "/");
        try (InputStream png = ResourcesTest.class.getResourceAsStream(path)) {
            assertNotNull(png, "atlas missing: " + path);
            BufferedImage img = ImageIO.read(png);
            assertEquals(size.get(0).getAsInt(), img.getWidth());
            assertEquals(size.get(1).getAsInt(), img.getHeight());
        }
        JsonObject sprites = theme.getAsJsonObject("sprites");
        for (String name : DRAWN_SPRITES) {
            assertNotNull(GuiTheme.resolve(sprites::has, name), "sprite does not resolve: " + name);
        }
        for (var e : sprites.entrySet()) {
            JsonObject sprite = e.getValue().getAsJsonObject();
            JsonArray uv = sprite.getAsJsonArray("uv");
            int u = uv.get(0).getAsInt(), v = uv.get(1).getAsInt(), w = uv.get(2).getAsInt(), h = uv.get(3).getAsInt();
            int border = sprite.get("border").getAsInt();
            assertTrue(w > 0 && h > 0 && u >= 0 && v >= 0 && u + w <= 256 && v + h <= 256, "uv out of range: " + e.getKey());
            assertTrue(border * 2 <= w && border * 2 <= h, "border larger than sprite: " + e.getKey());
        }
    }

    @Test
    void defaultThemeSetsEveryColourSlot() throws Exception {
        JsonObject colors = json("/assets/mcaguiplus/gui/theme.json").getAsJsonObject("colors");
        for (ThemeColor color : ThemeColor.values()) {
            assertTrue(colors.has(color.key()), "missing colour " + color.key());
            assertTrue(colors.get(color.key()).getAsString().matches("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?"), color.key());
        }
    }

    @Test
    void everyLanguageKeyInSourceExists() throws Exception {
        JsonObject lang = json("/assets/mcaguiplus/lang/en_us.json");
        Pattern literal = Pattern.compile("\"(gui\\.mcaguiplus\\.[a-z0-9_.]+)\"");
        Set<String> missing = new TreeSet<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                Matcher m = literal.matcher(Files.readString(file));
                while (m.find()) {
                    String key = m.group(1);
                    if (!key.endsWith(".") && !lang.has(key)) {
                        missing.add(key + " (" + file.getFileName() + ")");
                    }
                }
            }
        }
        // Keys built by concatenation.
        for (String page : new String[]{"clothing", "hair", "skin"}) {
            if (!lang.has("gui.mcaguiplus.title.pick." + page)) {
                missing.add("gui.mcaguiplus.title.pick." + page);
            }
        }
        assertTrue(missing.isEmpty(), "missing language keys: " + missing);
    }

    @Test
    void pageIconTableIsWellFormed() throws Exception {
        JsonObject pages = json("/assets/mcaguiplus/gui/pages.json").getAsJsonObject("pages");
        assertTrue(pages.has("default"));
        for (var e : pages.entrySet()) {
            String icon = e.getValue().getAsJsonObject().get("icon").getAsString();
            assertTrue(icon.matches("[a-z0-9_.-]+:[a-z0-9_/.-]+"), e.getKey() + " icon " + icon);
        }
    }
}
