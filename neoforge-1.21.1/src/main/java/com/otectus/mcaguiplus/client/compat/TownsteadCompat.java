package com.otectus.mcaguiplus.client.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.Set;

/**
 * Optional, reflection-only hooks into Townstead (a third-party MCA expansion), cached as {@link MethodHandle}s
 * once on first use. Absent Townstead, or a Townstead without these classes, camera and sheet remain unchanged.
 */
public final class TownsteadCompat {
    private static final String FOCUS = "com.aetherianartificer.townstead.client.gui.character.EditorPreviewFocus";
    private static final String ROOT_STORE = "com.aetherianartificer.townstead.client.root.RootClientStore";
    private static final String ROOT_CATALOG = "com.aetherianartificer.townstead.client.root.RootCatalogClient";
    private static final String ROOT_ENTRY = "com.aetherianartificer.townstead.root.RootCatalogEntry";
    private static final String CHARACTER_RESOLVER = "com.aetherianartificer.townstead.client.gui.character.CharacterEditorResolver";
    private static final String INVIS_FADE = "com.aetherianartificer.townstead.client.species.InvisFade";
    private static final MethodHandles.Lookup LOOKUP = MethodHandles.publicLookup();
    private static boolean resolved;
    @Nullable private static MethodHandle zoomNow;
    @Nullable private static MethodHandle heightNow;
    @Nullable private static MethodHandle resolveRoot;
    @Nullable private static MethodHandle findRoot;
    @Nullable private static MethodHandle rootName;
    @Nullable private static MethodHandle rootSpecies;
    @Nullable private static MethodHandle rootAncestry;
    @Nullable private static MethodHandle rootLineage;
    @Nullable private static MethodHandle rootBackstory;
    @Nullable private static MethodHandle expressedGenes;
    @Nullable private static MethodHandle resolveCharacter;
    @Nullable private static MethodHandle characterByPage;
    @Nullable private static MethodHandle characterLabel;
    @Nullable private static Map<?, ?> invisFadeStates;

    public record RootInfo(String id, String name, String species, String ancestry, String lineage, String backstory) {}

    private TownsteadCompat() {}

    public static boolean loaded() {
        ModList list = ModList.get();
        return list != null && list.isLoaded("townstead");
    }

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

    public static float focusZoom() {
        resolve();
        return invokeStaticFloat(zoomNow, 1.0F);
    }

    public static float focusHeight() {
        resolve();
        return invokeStaticFloat(heightNow, 0.5F);
    }

    public static boolean isCharacterPage(@Nullable String page) {
        return page != null && (page.equals("townstead_character") || page.startsWith("townstead_char:"));
    }

    public static String catalogPage(String page) {
        return isCharacterPage(page) ? "townstead_character" : page;
    }

    @Nullable
    public static Component characterPageTitle(@Nullable LivingEntity entity, String page) {
        if (entity == null || !page.startsWith("townstead_char:")) {
            return null;
        }
        resolve();
        Object expressed = invokeStatic1(expressedGenes, entity);
        Object layout = invokeStatic2(resolveCharacter, rootEntry(entity), expressed == null ? Set.of() : expressed);
        Object tab = invokeInstance1(characterByPage, layout, page);
        Object label = invokeInstance0(characterLabel, tab);
        return label instanceof Component c ? c : null;
    }

    @Nullable
    public static RootInfo rootInfo(@Nullable LivingEntity entity) {
        if (entity == null) {
            return null;
        }
        resolve();
        Object idValue = invokeStatic1(resolveRoot, entity);
        if (!(idValue instanceof String id) || id.isBlank()) {
            return null;
        }
        Object root = invokeStatic1(findRoot, id);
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
            zoomNow = LOOKUP.unreflect(c.getMethod("zoomNow"));
            heightNow = LOOKUP.unreflect(c.getMethod("heightNow"));
        } catch (ReflectiveOperationException | LinkageError e) {
            zoomNow = null;
            heightNow = null;
        }
        try {
            Class<?> store = Class.forName(ROOT_STORE);
            Class<?> catalog = Class.forName(ROOT_CATALOG);
            Class<?> entry = Class.forName(ROOT_ENTRY);
            resolveRoot = LOOKUP.unreflect(store.getMethod("resolve", LivingEntity.class));
            findRoot = LOOKUP.unreflect(catalog.getMethod("origin", String.class));
            rootName = LOOKUP.unreflect(entry.getMethod("name"));
            rootSpecies = LOOKUP.unreflect(entry.getMethod("speciesName"));
            rootAncestry = LOOKUP.unreflect(entry.getMethod("ancestryName"));
            rootLineage = LOOKUP.unreflect(entry.getMethod("lineageName"));
            rootBackstory = LOOKUP.unreflect(entry.getMethod("backstory"));
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return;
        }
        try {
            Class<?> entry = Class.forName(ROOT_ENTRY);
            Class<?> resolver = Class.forName(CHARACTER_RESOLVER);
            Class<?> resolvedLayout = Class.forName(CHARACTER_RESOLVER + "$Resolved");
            Class<?> tab = Class.forName(CHARACTER_RESOLVER + "$Tab");
            expressedGenes = LOOKUP.unreflect(Class.forName(ROOT_STORE).getMethod("expressedGenes", LivingEntity.class));
            resolveCharacter = LOOKUP.unreflect(resolver.getMethod("resolveOrDefault", entry, Set.class));
            characterByPage = LOOKUP.unreflect(resolvedLayout.getMethod("byPage", String.class));
            characterLabel = LOOKUP.unreflect(tab.getMethod("label"));
        } catch (ReflectiveOperationException | LinkageError e) {
            resolveCharacter = characterByPage = characterLabel = null;
        }
    }

    private static float invokeStaticFloat(@Nullable MethodHandle h, float fallback) {
        if (h == null) {
            return fallback;
        }
        try {
            Object v = h.invoke();
            return v instanceof Float f && Float.isFinite(f) ? f : fallback;
        } catch (Throwable t) {
            if (t instanceof Error err) {
                throw err;
            }
            return fallback;
        }
    }

    @Nullable
    private static Object rootEntry(LivingEntity entity) {
        Object id = invokeStatic1(resolveRoot, entity);
        return id instanceof String s && !s.isBlank() ? invokeStatic1(findRoot, s) : null;
    }

    @Nullable
    private static Object invokeStatic1(@Nullable MethodHandle h, @Nullable Object a) {
        if (h == null) {
            return null;
        }
        try {
            return h.invoke(a);
        } catch (Throwable t) {
            if (t instanceof Error err) {
                throw err;
            }
            return null;
        }
    }

    @Nullable
    private static Object invokeStatic2(@Nullable MethodHandle h, @Nullable Object a, @Nullable Object b) {
        if (h == null) {
            return null;
        }
        try {
            return h.invoke(a, b);
        } catch (Throwable t) {
            if (t instanceof Error err) {
                throw err;
            }
            return null;
        }
    }

    @Nullable
    private static Object invokeInstance0(@Nullable MethodHandle h, @Nullable Object target) {
        if (h == null || target == null) {
            return null;
        }
        try {
            return h.invoke(target);
        } catch (Throwable t) {
            if (t instanceof Error err) {
                throw err;
            }
            return null;
        }
    }

    @Nullable
    private static Object invokeInstance1(@Nullable MethodHandle h, @Nullable Object target, @Nullable Object a) {
        if (h == null || target == null) {
            return null;
        }
        try {
            return h.invoke(target, a);
        } catch (Throwable t) {
            if (t instanceof Error err) {
                throw err;
            }
            return null;
        }
    }

    private static String string(@Nullable MethodHandle handle, Object target) {
        Object value = invokeInstance0(handle, target);
        return value instanceof String s ? s : "";
    }
}
