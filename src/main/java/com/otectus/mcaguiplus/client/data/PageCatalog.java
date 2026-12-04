package com.otectus.mcaguiplus.client.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otectus.mcaguiplus.McaGuiPlusMod;
import com.otectus.mcaguiplus.client.compat.TownsteadCompat;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.io.Reader;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Dock icons for editor pages, read from every {@code mcaguiplus:gui/pages.json} in the resource stack
 * (higher packs override single entries): {@code {"pages": {"body": {"icon": "mca:needle_and_thread"}}}}.
 * <p>
 * Page names come from MCA's own {@code gui.villager_editor.page.<id>} keys (Townstead and other add-ons
 * register theirs there too); {@code gui.mcaguiplus.page.<id>} overrides the name and
 * {@code gui.mcaguiplus.page.<id>.desc} adds a tooltip line.
 */
public final class PageCatalog extends SimplePreparableReloadListener<Map<String, ResourceLocation>> {
    public static final ResourceLocation LOCATION = new ResourceLocation(McaGuiPlusMod.MOD_ID, "gui/pages.json");

    private static volatile Map<String, ResourceLocation> icons = Map.of();

    @Override
    protected Map<String, ResourceLocation> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<String, ResourceLocation> out = new HashMap<>();
        for (Resource resource : manager.getResourceStack(LOCATION)) {
            try (Reader reader = resource.openAsReader()) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                if (!root.has("pages")) {
                    continue;
                }
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("pages").entrySet()) {
                    JsonObject page = e.getValue().getAsJsonObject();
                    if (page.has("icon")) {
                        ResourceLocation id = ResourceLocation.tryParse(page.get("icon").getAsString());
                        if (id != null) {
                            out.put(e.getKey(), id);
                        }
                    }
                }
            } catch (Exception ex) {
                McaGuiPlusMod.LOGGER.error("Skipping malformed MCA GUI+ pages.json from pack '{}': {}", resource.sourcePackId(), ex.toString());
            }
        }
        return out;
    }

    @Override
    protected void apply(Map<String, ResourceLocation> map, ResourceManager manager, ProfilerFiller profiler) {
        icons = Map.copyOf(map);
    }

    /** Icon for a page id; Townstead's generated gene pages share its stable Character/Features entry. */
    public static ItemStack icon(String page) {
        ResourceLocation id = icons.get(page);
        if (id == null && page.contains(":")) {
            id = icons.get(page.substring(0, page.indexOf(':')));
        }
        if (id == null) {
            id = icons.get(TownsteadCompat.catalogPage(page));
        }
        if (id == null) {
            id = icons.get("default");
        }
        if (id != null) {
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item != Items.AIR) {
                return new ItemStack(item);
            }
        }
        return new ItemStack(Items.PAPER);
    }

    public static Component title(String page) {
        Language lang = Language.getInstance();
        String own = "gui.mcaguiplus.page." + page;
        if (lang.has(own)) {
            return Component.translatable(own);
        }
        String mca = "gui.villager_editor.page." + page;
        if (lang.has(mca)) {
            return Component.translatable(mca);
        }
        return Component.literal(prettify(page));
    }

    public static Component description(String page) {
        String key = "gui.mcaguiplus.page." + page + ".desc";
        if (Language.getInstance().has(key)) {
            return Component.translatable(key);
        }
        String shared = "gui.mcaguiplus.page." + TownsteadCompat.catalogPage(page) + ".desc";
        return Language.getInstance().has(shared) ? Component.translatable(shared) : Component.empty();
    }

    /** {@code "mca:skins/clothing/normal/female/farmer/2.png"} → {@code "Farmer 2"}; {@code "hair_back"} → {@code "Hair Back"}. */
    public static String prettify(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String s = raw;
        int colon = s.indexOf(':');
        if (colon >= 0) {
            s = s.substring(colon + 1);
        }
        if (s.endsWith(".png")) {
            s = s.substring(0, s.length() - 4);
        }
        String[] parts = s.split("/");
        String last = parts[parts.length - 1];
        String name = last;
        if (parts.length > 1 && last.chars().allMatch(Character::isDigit)) {
            name = parts[parts.length - 2] + " " + last;
        }
        StringBuilder out = new StringBuilder();
        for (String word : name.split("[_\\-\\s]+")) {
            if (word.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
        }
        return out.toString();
    }
}
