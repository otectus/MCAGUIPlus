package com.otectus.mcaguiplus.client.compat;

import com.otectus.mcaguiplus.McaGuiPlusMod;
import net.conczin.mca.client.gui.DestinyScreen;
import net.conczin.mca.client.gui.VillagerEditorScreen;
import net.conczin.mca.resources.data.skin.LayeredHair;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Cached {@link MethodHandle} bridge to private/package-private members of MCA Reborn 7.8.x's
 * {@link VillagerEditorScreen}. Supports MCA 7.8.5's indexed selection API ({@code getFilteredSelectionSize} +
 * {@code getFilteredSelectionIdentifier}) while gracefully falling back to legacy {@code getFilteredSelection}
 * if present on earlier 7.8.x releases. Preview rendering uses MCA's public {@code PreviewEntityAnimation}
 * directly rather than reflecting private {@code renderPreviewEntity}.
 */
public final class McaEditorAccess {
    private static final Class<?> EDITOR = VillagerEditorScreen.class;
    private static final MethodHandles.Lookup LOOKUP = MethodHandles.lookup();

    @Nullable private static final MethodHandle VILLAGER_UUID = fieldGetter(EDITOR, "villagerUUID", true);
    @Nullable private static final MethodHandle PLAYER_UUID = fieldGetter(EDITOR, "playerUUID", true);
    @Nullable private static final MethodHandle HOVERED_ID_GET = fieldGetter(EDITOR, "hoveredClothingId", true);
    @Nullable private static final MethodHandle HOVERED_ID_SET = fieldSetter(EDITOR, "hoveredClothingId", true);
    @Nullable private static final MethodHandle SELECTION_PAGE = fieldGetter(EDITOR, "clothingPage", true);
    @Nullable private static final MethodHandle PAGE_BUTTON_WIDGET = fieldGetter(EDITOR, "pageButtonWidget", false);
    @Nullable private static final MethodHandle PREV_PAGE_BUTTON = fieldGetter(EDITOR, "previousSelectionPageButton", false);
    @Nullable private static final MethodHandle NEXT_PAGE_BUTTON = fieldGetter(EDITOR, "nextSelectionPageButton", false);
    @Nullable private static final MethodHandle HAS_VISUAL_CHANGE = fieldGetter(EDITOR, "hasVisualChange", false);
    @Nullable private static final MethodHandle SELECTED_PRESET = fieldGetter(EDITOR, "selectedPreset", false);
    @Nullable private static final MethodHandle FILTERED_SELECTION_SIZE = methodHandle(EDITOR, "getFilteredSelectionSize", false);
    @Nullable private static final MethodHandle FILTERED_SELECTION_ID = methodHandle(EDITOR, "getFilteredSelectionIdentifier", false, int.class);
    @Nullable private static final MethodHandle LEGACY_FILTERED_SELECTION = methodHandle(EDITOR, "getFilteredSelection", false);
    @Nullable private static final MethodHandle ITEMS_PER_PAGE = methodHandle(EDITOR, "getSelectionItemsPerPage", true);
    @Nullable private static final MethodHandle IS_SELECTION_PAGE = methodHandle(EDITOR, "isSelectionPage", false);
    @Nullable private static final MethodHandle IS_APPEARANCE_GALLERY = methodHandle(EDITOR, "isAppearanceGallery", false);
    @Nullable private static final MethodHandle LAYERED_CATEGORY = methodHandle(EDITOR, "getLayeredHairCategory", true);
    @Nullable private static final MethodHandle IS_MAIN_PAGE_SELECTED = methodHandle(EDITOR, "isMainPageSelected", false, String.class);
    @Nullable private static final MethodHandle MAIN_PREVIEW_ENTITY = methodHandle(EDITOR, "getMainPreviewEntity", false);
    @Nullable private static final MethodHandle DESTINY_TELEPORT = fieldGetter(DestinyScreen.class, "allowTeleportation", false);

    private McaEditorAccess() {}

    /** True when MCA's editor exposes everything the screen replacement needs. */
    public static boolean canReplace() {
        return VILLAGER_UUID != null && PLAYER_UUID != null && supportsCatalog();
    }

    /** True when every MCA 7.8.5 target resolved cleanly (used by automated ABI probe tests). */
    public static boolean all785TargetsResolved() {
        return canReplace()
                && FILTERED_SELECTION_SIZE != null
                && FILTERED_SELECTION_ID != null
                && PAGE_BUTTON_WIDGET != null
                && PREV_PAGE_BUTTON != null
                && NEXT_PAGE_BUTTON != null
                && HAS_VISUAL_CHANGE != null
                && SELECTED_PRESET != null
                && IS_SELECTION_PAGE != null
                && IS_APPEARANCE_GALLERY != null
                && IS_MAIN_PAGE_SELECTED != null
                && MAIN_PREVIEW_ENTITY != null
                && DESTINY_TELEPORT != null;
    }

    private static boolean supportsCatalog() {
        boolean hasSelectionApi = (FILTERED_SELECTION_SIZE != null && FILTERED_SELECTION_ID != null)
                || LEGACY_FILTERED_SELECTION != null;
        return HOVERED_ID_GET != null && HOVERED_ID_SET != null
                && hasSelectionApi && ITEMS_PER_PAGE != null
                && SELECTION_PAGE != null && LAYERED_CATEGORY != null;
    }

    @Nullable
    public static UUID villagerUuid(VillagerEditorScreen screen) {
        return (UUID) invoke(VILLAGER_UUID, screen);
    }

    @Nullable
    public static UUID playerUuid(VillagerEditorScreen screen) {
        return (UUID) invoke(PLAYER_UUID, screen);
    }

    public static boolean destinyAllowsTeleport(DestinyScreen screen) {
        Object v = invoke(DESTINY_TELEPORT, screen);
        return !(v instanceof Boolean b) || b;
    }

    public static int hoveredSelection(VillagerEditorScreen screen) {
        Object v = invoke(HOVERED_ID_GET, screen);
        return v instanceof Integer i ? i : -1;
    }

    public static void setHoveredSelection(VillagerEditorScreen screen, int index) {
        if (HOVERED_ID_SET == null) {
            return;
        }
        try {
            HOVERED_ID_SET.invoke(screen, index);
        } catch (Throwable t) {
            if (t instanceof Error err) {
                throw err;
            }
            throw new IllegalStateException(t);
        }
    }

    public static int selectionPage(VillagerEditorScreen screen) {
        Object v = invoke(SELECTION_PAGE, screen);
        return v instanceof Integer i ? i : 0;
    }

    @Nullable
    public static AbstractWidget pageButtonWidget(VillagerEditorScreen screen) {
        Object v = invoke(PAGE_BUTTON_WIDGET, screen);
        return v instanceof AbstractWidget w ? w : null;
    }

    @Nullable
    public static AbstractWidget previousSelectionPageButton(VillagerEditorScreen screen) {
        Object v = invoke(PREV_PAGE_BUTTON, screen);
        return v instanceof AbstractWidget w ? w : null;
    }

    @Nullable
    public static AbstractWidget nextSelectionPageButton(VillagerEditorScreen screen) {
        Object v = invoke(NEXT_PAGE_BUTTON, screen);
        return v instanceof AbstractWidget w ? w : null;
    }

    public static boolean hasPresetPreview(VillagerEditorScreen screen) {
        Object v = invoke(HAS_VISUAL_CHANGE, screen);
        return v instanceof Boolean b && b;
    }

    @Nullable
    public static String selectedPreset(VillagerEditorScreen screen) {
        return (String) invoke(SELECTED_PRESET, screen);
    }

    @Nullable
    public static LivingEntity mainPreviewEntity(VillagerEditorScreen screen) {
        Object v = invoke(MAIN_PREVIEW_ENTITY, screen);
        return v instanceof LivingEntity entity ? entity : null;
    }

    /**
     * Snapshots the filtered catalog entry identifiers for the current picker page using MCA 7.8.5's indexed
     * {@code getFilteredSelectionSize()}/{@code getFilteredSelectionIdentifier(int)} API (falling back to legacy
     * {@code getFilteredSelection()} if present).
     */
    @SuppressWarnings("unchecked")
    public static List<String> filteredSelection(VillagerEditorScreen screen) {
        if (FILTERED_SELECTION_SIZE != null && FILTERED_SELECTION_ID != null) {
            Object sizeObj = invoke(FILTERED_SELECTION_SIZE, screen);
            int size = sizeObj instanceof Integer i ? i : 0;
            if (size <= 0) {
                return List.of();
            }
            List<String> out = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                Object id = invokeInt(FILTERED_SELECTION_ID, screen, i);
                out.add(id instanceof String s ? s : "");
            }
            return out;
        }
        Object legacy = invoke(LEGACY_FILTERED_SELECTION, screen);
        return legacy instanceof List<?> list ? (List<String>) list : List.of();
    }

    public static int itemsPerPage(VillagerEditorScreen screen) {
        Object v = invoke(ITEMS_PER_PAGE, screen);
        return v instanceof Integer i && i > 0 ? i : 17;
    }

    public static boolean isSelectionPage(VillagerEditorScreen screen, String page) {
        Object v = invoke(IS_SELECTION_PAGE, screen);
        if (v instanceof Boolean b) {
            return b;
        }
        return page.equals("clothing") || page.equals("hair") || page.equals("skin") || page.equals("eyes_catalog")
                || (page.startsWith("hair_") && LayeredHair.Category.byNameOrNull(page.substring(5)) != null);
    }

    public static boolean isAppearanceGallery(VillagerEditorScreen screen, String page) {
        Object v = invoke(IS_APPEARANCE_GALLERY, screen);
        if (v instanceof Boolean b) {
            return b;
        }
        return page.equals("clothing") || page.equals("hair") || page.equals("skin") || page.equals("eyes_catalog");
    }

    @Nullable
    public static LayeredHair.Category layeredCategory(VillagerEditorScreen screen) {
        Object v = invoke(LAYERED_CATEGORY, screen);
        return v instanceof LayeredHair.Category c ? c : null;
    }

    public static boolean isMainPageSelected(VillagerEditorScreen screen, String mainPage, String currentPage) {
        Object v = invoke1(IS_MAIN_PAGE_SELECTED, screen, mainPage);
        if (v instanceof Boolean b) {
            return b;
        }
        return mainPage.equals(currentPage);
    }

    @Nullable
    private static MethodHandle fieldGetter(Class<?> owner, String name, boolean warnIfMissing) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return LOOKUP.unreflectGetter(f);
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (warnIfMissing) {
                McaGuiPlusMod.LOGGER.warn("MCA GUI+: {}.{} not found; feature disabled ({})",
                        owner.getSimpleName(), name, e.toString());
            }
            return null;
        }
    }

    @Nullable
    private static MethodHandle fieldSetter(Class<?> owner, String name, boolean warnIfMissing) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return LOOKUP.unreflectSetter(f);
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (warnIfMissing) {
                McaGuiPlusMod.LOGGER.warn("MCA GUI+: {}.{} setter not found ({})",
                        owner.getSimpleName(), name, e.toString());
            }
            return null;
        }
    }

    @Nullable
    private static MethodHandle methodHandle(Class<?> owner, String name, boolean warnIfMissing, Class<?>... params) {
        try {
            Method m = owner.getDeclaredMethod(name, params);
            m.setAccessible(true);
            return LOOKUP.unreflect(m);
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (warnIfMissing) {
                McaGuiPlusMod.LOGGER.warn("MCA GUI+: {}.{}() not found; feature disabled ({})",
                        owner.getSimpleName(), name, e.toString());
            }
            return null;
        }
    }

    @Nullable
    private static Object invoke(@Nullable MethodHandle handle, Object target) {
        if (handle == null) {
            return null;
        }
        try {
            return handle.invoke(target);
        } catch (Throwable t) {
            if (t instanceof Error err) {
                throw err;
            }
            return null;
        }
    }

    @Nullable
    private static Object invoke1(@Nullable MethodHandle handle, Object target, Object arg) {
        if (handle == null) {
            return null;
        }
        try {
            return handle.invoke(target, arg);
        } catch (Throwable t) {
            if (t instanceof Error err) {
                throw err;
            }
            return null;
        }
    }

    @Nullable
    private static Object invokeInt(@Nullable MethodHandle handle, Object target, int arg) {
        if (handle == null) {
            return null;
        }
        try {
            return handle.invoke(target, arg);
        } catch (Throwable t) {
            if (t instanceof Error err) {
                throw err;
            }
            return null;
        }
    }
}
