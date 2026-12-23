package com.otectus.mcaguiplus;

import com.otectus.mcaguiplus.client.api.DestinyPageContributor;
import com.otectus.mcaguiplus.client.api.DestinyPageRegistry;
import forge.net.conczin.mca.client.gui.DestinyScreen;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class DestinyPageRegistryTest {

    @Test
    void emptyRegistryHasNoActiveContributorAndPreservesDefaults() {
        assertFalse(DestinyPageRegistry.hasAny());
        assertNull(DestinyPageRegistry.activeFor(null));
    }

    @Test
    void registerUnregisterAndAcceptStateContracts() {
        DestinyPageContributor stub = new DestinyPageContributor() {
            @Override
            public boolean isActive(DestinyScreen screen) {
                return false;
            }
        };
        DestinyPageRegistry.register(stub);
        try {
            assertTrue(DestinyPageRegistry.hasAny());
            assertEquals(List.of("general", "body", "traits"), stub.transformPages(null, List.of("general", "body", "traits")));
            assertNull(stub.initialPage(null, List.of("general")));
            assertFalse(stub.useNextUntilFinalPage(null));
            assertTrue(stub.attentionPages(null, "general").isEmpty());
            assertFalse(stub.handlesPage(null, "general"));
            assertTrue(stub.evaluateAccept(null, "general").enabled());
            assertFalse(stub.interceptAccept(null, () -> {}));
        } finally {
            DestinyPageRegistry.unregister(stub);
        }
        assertFalse(DestinyPageRegistry.hasAny());

        DestinyPageContributor.AcceptState disabled = DestinyPageContributor.AcceptState.disabled(
                Component.literal("Pick a race"), "runecraftcore:race");
        assertFalse(disabled.enabled());
        assertFalse(disabled.busy());
        assertEquals("runecraftcore:race", disabled.problemPageId());

        DestinyPageContributor.AcceptState busy = DestinyPageContributor.AcceptState.committing(
                Component.literal("Confirming"));
        assertFalse(busy.enabled());
        assertTrue(busy.busy());
    }

    @Test
    void throwingContributorIsSkippedGracefullyAndSubsequentActiveContributorWins() throws Exception {
        AtomicInteger throwCalls = new AtomicInteger();
        DestinyPageContributor broken = new DestinyPageContributor() {
            @Override
            public boolean isActive(DestinyScreen screen) {
                throwCalls.incrementAndGet();
                throw new IllegalStateException("simulated third-party failure");
            }
        };
        DestinyPageContributor healthy = new DestinyPageContributor() {
            @Override
            public boolean isActive(DestinyScreen screen) {
                return true;
            }
        };
        DestinyScreen dummyScreen = allocateDummyDestinyScreen();
        DestinyPageRegistry.register(broken);
        DestinyPageRegistry.register(healthy);
        try {
            assertSame(healthy, DestinyPageRegistry.activeFor(dummyScreen));
            assertSame(healthy, DestinyPageRegistry.activeFor(dummyScreen));
            assertEquals(2, throwCalls.get(), "throwing contributor should be skipped without aborting lookup");
        } finally {
            DestinyPageRegistry.unregister(broken);
            DestinyPageRegistry.unregister(healthy);
        }
    }

    private static DestinyScreen allocateDummyDestinyScreen() throws Exception {
        Field f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        Unsafe unsafe = (Unsafe) f.get(null);
        return (DestinyScreen) unsafe.allocateInstance(DestinyScreen.class);
    }
}
