package com.otectus.mcaguiplus.client.compat;

import com.otectus.mcaguiplus.McaGuiPlusMod;
import forge.net.conczin.mca.client.gui.DestinyScreen;
import forge.net.conczin.mca.client.gui.VillagerEditorScreen;
import forge.net.conczin.mca.resources.data.skin.LayeredHair;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

/**
 * Reads the few private members of MCA's editor screens that the MCA GUI+ layout needs via cached
 * {@link MethodHandle}s. MCA's own member names are not obfuscated, so plain reflection resolves them once at
 * class-init in production. If a required picker hook is missing, the original MCA screen handles the editor.
 * Optional fields affect only their associated decorations.
 */
public final class McaEditorAccess {
    private static final Class<?> EDITOR = VillagerEditorScreen.class;
    private static final MethodHandles.Lookup LOOKUP = MethodHandles.lookup();

    @Nullable private static final MethodHandle VILLAGER_UUID = fieldGetter(EDITOR, "villagerUUID");
    @Nullable private static final MethodHandle PLAYER_UUID = fieldGetter(EDITOR, "playerUUID");
    @Nullable private static final MethodHandle HOVERED_ID_GET = fieldGetter(EDITOR, "hoveredClothingId");
    @Nullable private static final MethodHandle HOVERED_ID_SET = fieldSetter(EDITOR, "hoveredClothingId");
    @Nullable private static final MethodHandle RENDER_PREVIEW = methodHandle(EDITOR, "renderPreviewEntity",
            GuiGraphics.class, int.class, int.class, int.class, int.class, int.class,
            float.class, float.class, LivingEntity.class, float.class);
    @Nullable private static final MethodHandle SELECTION_PAGE = fieldGetter(EDITOR, "clothingPage");
    @Nullable private static final MethodHandle PAGE_BUTTON_WIDGET = fieldGetter(EDITOR, "pageButtonWidget");
    @Nullable private static final MethodHandle HAS_VISUAL_CHANGE = fieldGetter(EDITOR, "hasVisualChange");
    @Nullable private static final MethodHandle SELECTED_PRESET = fieldGetter(EDITOR, "selectedPreset");
    @Nullable private static final MethodHandle FILTERED_SELECTION = methodHandle(EDITOR, "getFilteredSelection");
    @Nullable private static final MethodHandle ITEMS_PER_PAGE = methodHandle(EDITOR, "getSelectionItemsPerPage");
    @Nullable private static final MethodHandle IS_SELECTION_PAGE = methodHandle(EDITOR, "isSelectionPage");
    @Nullable private static final MethodHandle LAYERED_CATEGORY = methodHandle(EDITOR, "getLayeredHairCategory");
    @Nullable private static final MethodHandle IS_MAIN_PAGE_SELECTED = methodHandle(EDITOR, "isMainPageSelected", String.class);
    @Nullable private static final MethodHandle DESTINY_TELEPORT = fieldGetter(DestinyScreen.class, "allowTeleportation");

    private McaEditorAccess() {}

    /** True when MCA's editor exposes everything the screen replacement itself needs. */
    public static boolean canReplace() {
        return VILLAGER_UUID != null && PLAYER_UUID != null && supportsCatalog();
    }

    /** True when every required and optional MCA reflection target resolved cleanly (used by ABI probe tests). */
    public static boolean allTargetsResolved() {
        return canReplace()
                && PAGE_BUTTON_WIDGET != null
                && HAS_VISUAL_CHANGE != null
                && SELECTED_PRESET != null
                && IS_SELECTION_PAGE != null
                && IS_MAIN_PAGE_SELECTED != null
                && DESTINY_TELEPORT != null;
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

    private static boolean supportsCatalog() {
        return RENDER_PREVIEW != null && HOVERED_ID_GET != null && HOVERED_ID_SET != null
                && FILTERED_SELECTION != null && ITEMS_PER_PAGE != null
                && SELECTION_PAGE != null && LAYERED_CATEGORY != null;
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

    public static void renderPreview(VillagerEditorScreen screen, GuiGraphics graphics, int left, int top,
                                     int right, int bottom, int scale, float mouseX, float mouseY,
                                     LivingEntity entity, float rotation) {
        if (RENDER_PREVIEW == null) {
            throw new IllegalStateException("MCA renderPreviewEntity handle unavailable");
        }
        try {
            RENDER_PREVIEW.invoke(screen, graphics, left, top, right, bottom, scale, mouseX, mouseY, entity, rotation);
        } catch (Throwable t) {
            if (t instanceof Error err) {
                throw err;
            }
            if (t instanceof RuntimeException re) {
                throw re;
            }
            throw new IllegalStateException("MCA catalog preview failed", t);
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

    public static boolean hasPresetPreview(VillagerEditorScreen screen) {
        Object v = invoke(HAS_VISUAL_CHANGE, screen);
        return v instanceof Boolean b && b;
    }

    @Nullable
    public static String selectedPreset(VillagerEditorScreen screen) {
        return (String) invoke(SELECTED_PRESET, screen);
    }

    @SuppressWarnings("unchecked")
    public static List<String> filteredSelection(VillagerEditorScreen screen) {
        Object v = invoke(FILTERED_SELECTION, screen);
        return v instanceof List<?> list ? (List<String>) list : List.of();
    }

    public static int itemsPerPage(VillagerEditorScreen screen) {
        Object v = invoke(ITEMS_PER_PAGE, screen);
        return v instanceof Integer i ? i : 17;
    }

    /** MCA's own picker-page test, so pickers added by other mods' page ids are recognised too. */
    public static boolean isSelectionPage(VillagerEditorScreen screen, String page) {
        Object v = invoke(IS_SELECTION_PAGE, screen);
        if (v instanceof Boolean b) {
            return b;
        }
        return page.equals("clothing") || page.equals("hair") || page.equals("skin")
                || (page.startsWith("hair_") && LayeredHair.Category.byNameOrNull(page.substring(5)) != null);
    }

    @Nullable
    public static LayeredHair.Category layeredCategory(VillagerEditorScreen screen) {
        Object v = invoke(LAYERED_CATEGORY, screen);
        return v instanceof LayeredHair.Category c ? c : null;
    }

    /**
     * MCA's page-tab highlight rule (Townstead injects into it to group its gene pages under Character), with a
     * plain equality fallback.
     */
    public static boolean isMainPageSelected(VillagerEditorScreen screen, String mainPage, String currentPage) {
        Object v = invoke1(IS_MAIN_PAGE_SELECTED, screen, mainPage);
        if (v instanceof Boolean b) {
            return b;
        }
        return mainPage.equals(currentPage);
    }

    @Nullable
    private static MethodHandle fieldGetter(Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return LOOKUP.unreflectGetter(f);
        } catch (ReflectiveOperationException | RuntimeException e) {
            McaGuiPlusMod.LOGGER.warn("MCA GUI+: {}.{} not found; the feature that reads it is off ({})",
                    owner.getSimpleName(), name, e.toString());
            return null;
        }
    }

    @Nullable
    private static MethodHandle fieldSetter(Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return LOOKUP.unreflectSetter(f);
        } catch (ReflectiveOperationException | RuntimeException e) {
            McaGuiPlusMod.LOGGER.warn("MCA GUI+: {}.{} setter not found ({})",
                    owner.getSimpleName(), name, e.toString());
            return null;
        }
    }

    @Nullable
    private static MethodHandle methodHandle(Class<?> owner, String name, Class<?>... params) {
        try {
            Method m = owner.getDeclaredMethod(name, params);
            m.setAccessible(true);
            return LOOKUP.unreflect(m);
        } catch (ReflectiveOperationException | RuntimeException e) {
            McaGuiPlusMod.LOGGER.warn("MCA GUI+: {}.{}() not found; the feature that calls it is off ({})",
                    owner.getSimpleName(), name, e.toString());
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
}
