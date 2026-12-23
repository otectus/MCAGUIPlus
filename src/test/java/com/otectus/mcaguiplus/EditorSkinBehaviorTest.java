package com.otectus.mcaguiplus;

import com.otectus.mcaguiplus.client.screen.EditorPreview;
import com.otectus.mcaguiplus.client.screen.EditorSkin;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Behavioral regression tests for CG-012 (per-instance preview error isolation/recovery) and CG-015
 * (dynamic final-step resolution with contributed Destiny pages, left-click-only catalog selection).
 */
class EditorSkinBehaviorTest {

    @Test
    void finalStepDerivesDynamicallyFromActivePageList() {
        String[] nativePages = {"general", "body", "traits"};
        assertFalse(EditorSkin.isFinalStep("general", nativePages, 0));
        assertFalse(EditorSkin.isFinalStep("body", nativePages, 1));
        assertTrue(EditorSkin.isFinalStep("traits", nativePages, 2));

        // RunecraftCore / third-party contributor appends pages after "traits": "traits" must NOT be final.
        String[] extendedPages = {"general", "body", "traits", "runecraftcore:race", "runecraftcore:class"};
        assertFalse(EditorSkin.isFinalStep("traits", extendedPages, 2));
        assertFalse(EditorSkin.isFinalStep("runecraftcore:race", extendedPages, 3));
        assertTrue(EditorSkin.isFinalStep("runecraftcore:class", extendedPages, 4));

        // Contributed pages prepended before native pages: final step is still the last active page.
        String[] prependedPages = {"runecraftcore:race", "general", "body", "traits"};
        assertFalse(EditorSkin.isFinalStep("runecraftcore:race", prependedPages, 0));
        assertTrue(EditorSkin.isFinalStep("traits", prependedPages, 3));

        // Single-page Destiny config (body & traits disabled).
        String[] singlePage = {"general"};
        assertTrue(EditorSkin.isFinalStep("general", singlePage, 0));
    }

    @Test
    void onlyPrimaryLeftClickSelectsCatalogEntries() {
        assertTrue(EditorSkin.shouldSelectCatalogEntry(0, 0));
        assertTrue(EditorSkin.shouldSelectCatalogEntry(0, 12));
        assertFalse(EditorSkin.shouldSelectCatalogEntry(1, 0), "right-click must never select/equip");
        assertFalse(EditorSkin.shouldSelectCatalogEntry(2, 0), "middle-click must never select/equip");
        assertFalse(EditorSkin.shouldSelectCatalogEntry(0, -1), "click outside cells must not select");
    }

    @Test
    void previewRuntimeFailureIsIsolatedPerInstanceAndResetsOnContextOrPageChange() {
        AtomicBoolean linkage = new AtomicBoolean(false);
        EditorPreview.FailureState screenA = new EditorPreview.FailureState(linkage);
        EditorPreview.FailureState screenB = new EditorPreview.FailureState(linkage);

        assertFalse(screenA.isFailed());
        assertTrue(screenA.recordFailure(new RuntimeException("transient shader glitch")), "first failure should log");
        assertTrue(screenA.isFailed());
        assertFalse(screenA.recordFailure(new RuntimeException("repeat frame")), "repeat failure should not spam logs");

        // Reopening a new screen instance must recover cleanly.
        assertFalse(screenB.isFailed(), "transient runtime failure must not disable other screen instances");

        // Switching hovered skin or page recovers the same screen instance.
        screenA.updateContext("clothing:broken.png");
        assertFalse(screenA.isFailed(), "context change should clear transient failure");
        assertTrue(screenA.recordFailure(new RuntimeException("broken skin")));
        screenA.updateContext("clothing:broken.png");
        assertTrue(screenA.isFailed(), "same context must stay failed until context changes");
        screenA.updateContext("clothing:valid.png");
        assertFalse(screenA.isFailed(), "new selection must retry cleanly");

        // Page switch resets transient failure.
        assertTrue(screenA.recordFailure(new RuntimeException("transient")));
        screenA.clearTransient();
        assertFalse(screenA.isFailed());
    }

    @Test
    void previewLinkageErrorLatchesAcrossInstances() {
        AtomicBoolean linkage = new AtomicBoolean(false);
        EditorPreview.FailureState screenA = new EditorPreview.FailureState(linkage);
        EditorPreview.FailureState screenB = new EditorPreview.FailureState(linkage);

        assertTrue(screenA.recordFailure(new NoSuchMethodError("abi mismatch")));
        assertTrue(screenA.isFailed());
        assertTrue(screenA.isLinkageBroken());
        assertTrue(screenB.isFailed(), "structural linkage mismatch should stay latched across instances");
        assertFalse(screenB.recordFailure(new NoSuchMethodError("repeat")), "linkage failure logs once");
        screenB.clearTransient();
        assertTrue(screenB.isFailed(), "clearTransient must not undo a structural LinkageError latch");
    }
}
