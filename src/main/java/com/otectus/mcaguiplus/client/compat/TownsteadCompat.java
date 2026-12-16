package com.otectus.mcaguiplus.client.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;

/**
 * Optional, reflection-only hooks into Townstead (a third-party MCA expansion). Townstead's gene sliders ask its
 * {@code EditorPreviewFocus} to zoom the preview onto the edited body part; MCA's own preview never reads it, so
 * MCA GUI+ honours it in its stage. Absent Townstead, or a Townstead without that class, the camera is unchanged.
 */
public final class TownsteadCompat {
    private static final String FOCUS = "com.aetherianartificer.townstead.client.gui.character.EditorPreviewFocus";
    private static final String ROOT_STORE = "com.aetherianartificer.townstead.client.root.RootClientStore";
    private static final String ROOT_CATALOG = "com.aetherianartificer.townstead.client.root.RootCatalogClient";
    private static final String ROOT_ENTRY = "com.aetherianartificer.townstead.root.RootCatalogEntry";
    private static final String CHARACTER_RESOLVER = "com.aetherianartificer.townstead.client.gui.character.CharacterEditorResolver";
    private static final String INVIS_FADE = "com.aetherianartificer.townstead.client.species.InvisFade";
    private static boolean resolved;
    @Nullable
    private static Method zoomNow;
    @Nullable
    private static Method heightNow;
    @Nullable private static Method resolveRoot;
    @Nullable private static Method findRoot;
    @Nullable private static Method rootName;
    @Nullable private static Method rootSpecies;
    @Nullable private static Method rootAncestry;
    @Nullable private static Method rootLineage;
    @Nullable private static Method rootBackstory;
    @Nullable private static Method expressedGenes;
    @Nullable private static Method resolveCharacter;
    @Nullable private static Method characterByPage;
    @Nullable private static Method characterLabel;
    @Nullable private static Map<?, ?> invisFadeStates;

    /** Display metadata synced by Townstead for the Root currently worn by an entity. */
    public record RootInfo(String id, String name, String species, String ancestry, String lineage, String backstory) {}

    private TownsteadCompat() {}

    public static boolean loaded() {
        ModList list = ModList.get();
        return list != null && list.isLoaded("townstead");
    }

    /**
     * Temporarily removes Townstead's cached invisibility-fade state for {@code entityId} so a paused GUI preview
     * renders immediately at full (or racial) opacity rather than staying stuck at 0% fade. Pair with
     * {@link #restoreInvisFade(int, Object)} in a {@code finally} block.
     */
    @SuppressWarnings("unchecked")
    @Nullable
    public static Object suspendInvisFade(int entityId) {
        resolve();
        Map<Object, Object> states = (Map<Object, Object>) invisFadeStates;
        if (states == null) {
            return null;
        }
        try {
            return states.remove(entityId);
        } catch (RuntimeException e) {
            invisFadeStates = null;
            return null;
        }
    }

    /** Restores the {@code InvisFade} entry returned by {@link #suspendInvisFade(int)}, or drops any preview-created entry. */
    @SuppressWarnings("unchecked")
    public static void restoreInvisFade(int entityId, @Nullable Object previous) {
        Map<Object, Object> states = (Map<Object, Object>) invisFadeStates;
        if (states == null) {
            return;
        }
        try {
            if (previous != null) {
                states.put(entityId, previous);
            } else {
                states.remove(entityId);
            }
        } catch (RuntimeException e) {
            invisFadeStates = null;
        }
    }

    /** Townstead's current focus zoom (1 when idle). */
    public static float focusZoom() {
        resolve();
        return invokeFloat(zoomNow, 1.0F);
    }

    /** Townstead's current focus height as a fraction of the body (0.5 when idle). */
    public static float focusHeight() {
        resolve();
        return invokeFloat(heightNow, 0.5F);
    }

    /** Townstead groups its generated gene pages under one Character/Features dock page. */
    public static boolean isCharacterPage(@Nullable String page) {
        return page != null && (page.equals("townstead_character") || page.startsWith("townstead_char:"));
    }

    /** Stable page id used for the dock icon and description of a generated Townstead character page. */
    public static String catalogPage(String page) {
        return isCharacterPage(page) ? "townstead_character" : page;
    }

    /** Townstead's configured label for a generated character page, if its live Root supplies one. */
    @Nullable
    public static Component characterPageTitle(@Nullable LivingEntity entity, String page) {
        if (entity == null || !page.startsWith("townstead_char:")) {
            return null;
        }
        resolve();
        Object expressed = call(expressedGenes, null, entity);
        Object layout = call(resolveCharacter, null, rootEntry(entity), expressed == null ? Set.of() : expressed);
        Object tab = call(characterByPage, layout, page);
        Object label = call(characterLabel, tab);
        return label instanceof Component c ? c : null;
    }

    /** Live Root metadata for the preview entity, or {@code null} when Townstead/Roots data is unavailable. */
    @Nullable
    public static RootInfo rootInfo(@Nullable LivingEntity entity) {
        if (entity == null) {
            return null;
        }
        resolve();
        Object idValue = call(resolveRoot, null, entity);
        if (!(idValue instanceof String id) || id.isBlank()) {
            return null;
        }
        Object root = call(findRoot, null, id);
        if (root == null) {
            return null;
        }
        return new RootInfo(id, string(rootName, root), string(rootSpecies, root), string(rootAncestry, root),
                string(rootLineage, root), string(rootBackstory, root));
    }

    private static void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        if (!loaded()) {
            return;
        }
        try {
            Class<?> c = Class.forName(INVIS_FADE);
            Field statesField = c.getDeclaredField("STATES");
            statesField.setAccessible(true);
            Object value = statesField.get(null);
            invisFadeStates = value instanceof Map<?, ?> m ? m : null;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            invisFadeStates = null;
        }
        try {
            Class<?> c = Class.forName(FOCUS);
            zoomNow = c.getMethod("zoomNow");
            heightNow = c.getMethod("heightNow");
        } catch (ReflectiveOperationException | LinkageError e) {
            zoomNow = null;
            heightNow = null;
        }
        try {
            Class<?> store = Class.forName(ROOT_STORE);
            Class<?> catalog = Class.forName(ROOT_CATALOG);
            Class<?> entry = Class.forName(ROOT_ENTRY);
            resolveRoot = store.getMethod("resolve", LivingEntity.class);
            findRoot = catalog.getMethod("origin", String.class);
            rootName = entry.getMethod("name");
            rootSpecies = entry.getMethod("speciesName");
            rootAncestry = entry.getMethod("ancestryName");
            rootLineage = entry.getMethod("lineageName");
            rootBackstory = entry.getMethod("backstory");
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return;
        }
        try {
            Class<?> entry = Class.forName(ROOT_ENTRY);
            Class<?> resolver = Class.forName(CHARACTER_RESOLVER);
            Class<?> resolvedLayout = Class.forName(CHARACTER_RESOLVER + "$Resolved");
            Class<?> tab = Class.forName(CHARACTER_RESOLVER + "$Tab");
            expressedGenes = Class.forName(ROOT_STORE).getMethod("expressedGenes", LivingEntity.class);
            resolveCharacter = resolver.getMethod("resolveOrDefault", entry, Set.class);
            characterByPage = resolvedLayout.getMethod("byPage", String.class);
            characterLabel = tab.getMethod("label");
        } catch (ReflectiveOperationException | LinkageError e) {
            resolveCharacter = characterByPage = characterLabel = null;
        }
    }

    private static float invokeFloat(@Nullable Method m, float fallback) {
        if (m == null) {
            return fallback;
        }
        try {
            Object v = m.invoke(null);
            return v instanceof Float f && Float.isFinite(f) ? f : fallback;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return fallback;
        }
    }

    @Nullable
    private static Object rootEntry(LivingEntity entity) {
        Object id = call(resolveRoot, null, entity);
        return id instanceof String s && !s.isBlank() ? call(findRoot, null, s) : null;
    }

    @Nullable
    private static Object call(@Nullable Method method, @Nullable Object target, Object... args) {
        if (method == null || (target == null && !java.lang.reflect.Modifier.isStatic(method.getModifiers()))) {
            return null;
        }
        try {
            return method.invoke(target, args);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static String string(@Nullable Method method, Object target) {
        Object value = call(method, target);
        return value instanceof String s ? s : "";
    }
}
