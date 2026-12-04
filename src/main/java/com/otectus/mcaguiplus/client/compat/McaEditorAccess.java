package com.otectus.mcaguiplus.client.compat;

import com.otectus.mcaguiplus.McaGuiPlusMod;
import forge.net.conczin.mca.client.gui.DestinyScreen;
import forge.net.conczin.mca.client.gui.VillagerEditorScreen;
import forge.net.conczin.mca.resources.data.skin.LayeredHair;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

/**
 * Reads the few private members of MCA's editor screens that the MCA GUI+ layout needs. MCA's own member names are
 * not obfuscated, so plain reflection resolves them in production. If a required picker hook is missing, the
 * original MCA screen handles the editor. Optional fields affect only their associated decorations.
 */
public final class McaEditorAccess {
    private static final Class<?> EDITOR = VillagerEditorScreen.class;

    private static final Field VILLAGER_UUID = field(EDITOR, "villagerUUID");
    private static final Field PLAYER_UUID = field(EDITOR, "playerUUID");
    private static final Field HOVERED_ID = field(EDITOR, "hoveredClothingId");
    private static final Method RENDER_PREVIEW = method(EDITOR, "renderPreviewEntity", GuiGraphics.class,
            int.class, int.class, int.class, int.class, int.class, float.class, float.class, LivingEntity.class, float.class);
    private static final Field SELECTION_PAGE = field(EDITOR, "clothingPage");
    private static final Field HAS_VISUAL_CHANGE = field(EDITOR, "hasVisualChange");
    private static final Field SELECTED_PRESET = field(EDITOR, "selectedPreset");
    private static final Method FILTERED_SELECTION = method(EDITOR, "getFilteredSelection");
    private static final Method ITEMS_PER_PAGE = method(EDITOR, "getSelectionItemsPerPage");
    private static final Method IS_SELECTION_PAGE = method(EDITOR, "isSelectionPage");
    private static final Method LAYERED_CATEGORY = method(EDITOR, "getLayeredHairCategory");
    private static final Method IS_MAIN_PAGE_SELECTED = method(EDITOR, "isMainPageSelected", String.class);
    private static final Field DESTINY_TELEPORT = field(DestinyScreen.class, "allowTeleportation");

    private McaEditorAccess() {}

    /** True when MCA's editor exposes everything the screen replacement itself needs. */
    public static boolean canReplace() {
        return VILLAGER_UUID != null && PLAYER_UUID != null && supportsCatalog();
    }

    @Nullable
    public static UUID villagerUuid(VillagerEditorScreen screen) {
        return (UUID) get(VILLAGER_UUID, screen);
    }

    @Nullable
    public static UUID playerUuid(VillagerEditorScreen screen) {
        return (UUID) get(PLAYER_UUID, screen);
    }

    public static boolean destinyAllowsTeleport(DestinyScreen screen) {
        Object v = get(DESTINY_TELEPORT, screen);
        return !(v instanceof Boolean b) || b;
    }

    public static int hoveredSelection(VillagerEditorScreen screen) {
        Object v = get(HOVERED_ID, screen);
        return v instanceof Integer i ? i : -1;
    }

    private static boolean supportsCatalog() {
        return RENDER_PREVIEW != null && HOVERED_ID != null && FILTERED_SELECTION != null
                && ITEMS_PER_PAGE != null && SELECTION_PAGE != null && LAYERED_CATEGORY != null;
    }

    public static void setHoveredSelection(VillagerEditorScreen screen, int index) {
        try {
            HOVERED_ID.setInt(screen, index);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void renderPreview(VillagerEditorScreen screen, GuiGraphics graphics, int left, int top,
                                     int right, int bottom, int scale, float mouseX, float mouseY,
                                     LivingEntity entity, float rotation) {
        try {
            RENDER_PREVIEW.invoke(screen, graphics, left, top, right, bottom, scale, mouseX, mouseY, entity, rotation);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("MCA catalog preview failed", e);
        }
    }

    public static int selectionPage(VillagerEditorScreen screen) {
        Object v = get(SELECTION_PAGE, screen);
        return v instanceof Integer i ? i : 0;
    }

    public static boolean hasPresetPreview(VillagerEditorScreen screen) {
        Object v = get(HAS_VISUAL_CHANGE, screen);
        return v instanceof Boolean b && b;
    }

    @Nullable
    public static String selectedPreset(VillagerEditorScreen screen) {
        return (String) get(SELECTED_PRESET, screen);
    }

    @SuppressWarnings("unchecked")
    public static List<String> filteredSelection(VillagerEditorScreen screen) {
        Object v = call(FILTERED_SELECTION, screen);
        return v instanceof List<?> list ? (List<String>) list : List.of();
    }

    public static int itemsPerPage(VillagerEditorScreen screen) {
        Object v = call(ITEMS_PER_PAGE, screen);
        return v instanceof Integer i ? i : 17;
    }

    /** MCA's own picker-page test, so pickers added by other mods' page ids are recognised too. */
    public static boolean isSelectionPage(VillagerEditorScreen screen, String page) {
        Object v = call(IS_SELECTION_PAGE, screen);
        if (v instanceof Boolean b) {
            return b;
        }
        return page.equals("clothing") || page.equals("hair") || page.equals("skin")
                || (page.startsWith("hair_") && LayeredHair.Category.byNameOrNull(page.substring(5)) != null);
    }

    @Nullable
    public static LayeredHair.Category layeredCategory(VillagerEditorScreen screen) {
        Object v = call(LAYERED_CATEGORY, screen);
        return v instanceof LayeredHair.Category c ? c : null;
    }

    /**
     * MCA's page-tab highlight rule (Townstead injects into it to group its gene pages under Character), with a
     * plain equality fallback.
     */
    public static boolean isMainPageSelected(VillagerEditorScreen screen, String mainPage, String currentPage) {
        Object v = call(IS_MAIN_PAGE_SELECTED, screen, mainPage);
        if (v instanceof Boolean b) {
            return b;
        }
        return mainPage.equals(currentPage);
    }

    @Nullable
    private static Field field(Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException e) {
            McaGuiPlusMod.LOGGER.warn("MCA GUI+: {}.{} not found; the feature that reads it is off ({})", owner.getSimpleName(), name, e.toString());
            return null;
        }
    }

    @Nullable
    private static Method method(Class<?> owner, String name, Class<?>... params) {
        try {
            Method m = owner.getDeclaredMethod(name, params);
            m.setAccessible(true);
            return m;
        } catch (ReflectiveOperationException | RuntimeException e) {
            McaGuiPlusMod.LOGGER.warn("MCA GUI+: {}.{}() not found; the feature that calls it is off ({})", owner.getSimpleName(), name, e.toString());
            return null;
        }
    }

    @Nullable
    private static Object get(@Nullable Field f, Object target) {
        if (f == null) {
            return null;
        }
        try {
            return f.get(target);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    @Nullable
    private static Object call(@Nullable Method m, Object target, Object... args) {
        if (m == null) {
            return null;
        }
        try {
            return m.invoke(target, args);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }
}
