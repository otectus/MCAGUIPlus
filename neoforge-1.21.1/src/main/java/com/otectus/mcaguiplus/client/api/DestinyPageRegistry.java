package com.otectus.mcaguiplus.client.api;

import com.otectus.mcaguiplus.McaGuiPlusMod;
import net.conczin.mca.client.gui.DestinyScreen;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Client-only registry for {@link DestinyPageContributor} instances.
 */
public final class DestinyPageRegistry {
    private static final List<DestinyPageContributor> CONTRIBUTORS = new CopyOnWriteArrayList<>();
    private static final Set<Class<?>> LOGGED_FAILURES = ConcurrentHashMap.newKeySet();

    private DestinyPageRegistry() {}

    public static void register(DestinyPageContributor contributor) {
        Objects.requireNonNull(contributor, "contributor");
        if (!CONTRIBUTORS.contains(contributor)) {
            CONTRIBUTORS.add(contributor);
        }
    }

    public static void unregister(DestinyPageContributor contributor) {
        if (contributor != null) {
            CONTRIBUTORS.remove(contributor);
            LOGGED_FAILURES.remove(contributor.getClass());
        }
    }

    /** Returns the first contributor active for {@code screen}, or {@code null} when none apply. */
    @Nullable
    public static DestinyPageContributor activeFor(@Nullable DestinyScreen screen) {
        if (screen == null || CONTRIBUTORS.isEmpty()) {
            return null;
        }
        for (DestinyPageContributor contributor : CONTRIBUTORS) {
            try {
                if (contributor.isActive(screen)) {
                    return contributor;
                }
            } catch (RuntimeException e) {
                if (LOGGED_FAILURES.add(contributor.getClass())) {
                    McaGuiPlusMod.LOGGER.warn(
                            "MCA GUI+: DestinyPageContributor {} threw in isActive(); skipping contributor",
                            contributor.getClass().getName(), e);
                }
            }
        }
        return null;
    }

    public static boolean hasAny() {
        return !CONTRIBUTORS.isEmpty();
    }
}
