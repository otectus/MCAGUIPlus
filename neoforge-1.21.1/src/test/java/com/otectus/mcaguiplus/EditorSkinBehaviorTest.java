package com.otectus.mcaguiplus;

import com.otectus.mcaguiplus.client.screen.EditorPreview;
import com.otectus.mcaguiplus.client.screen.EditorSkin;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EditorSkinBehaviorTest {

    @Test
    void pickerPageRecognisesEyesCatalogAndLayeredHair() {
        assertTrue(EditorSkin.isPickerPage("clothing"));
        assertTrue(EditorSkin.isPickerPage("hair"));
        assertTrue(EditorSkin.isPickerPage("skin"));
        assertTrue(EditorSkin.isPickerPage("eyes_catalog"));
        assertTrue(EditorSkin.isPickerPage("hair_bangs"));
        assertFalse(EditorSkin.isPickerPage("eyes"));
        assertFalse(EditorSkin.isPickerPage("body"));
        assertFalse(EditorSkin.isPickerPage(null));
    }

    @Test
    void finalStepDerivesDynamicallyFromActivePageList() {
        String[] nativePages = {"general", "body", "traits"};
        assertFalse(EditorSkin.isFinalStep("general", nativePages, 0));
        assertFalse(EditorSkin.isFinalStep("body", nativePages, 1));
        assertTrue(EditorSkin.isFinalStep("traits", nativePages, 2));

        String[] extendedPages = {"general", "body", "traits", "runecraftcore:race", "runecraftcore:class"};
        assertFalse(EditorSkin.isFinalStep("traits", extendedPages, 2));
        assertFalse(EditorSkin.isFinalStep("runecraftcore:race", extendedPages, 3));
        assertTrue(EditorSkin.isFinalStep("runecraftcore:class", extendedPages, 4));

        String[] singlePage = {"general"};
        assertTrue(EditorSkin.isFinalStep("general", singlePage, 0));
    }

    @Test
    void onlyPrimaryLeftClickSelectsCatalogEntries() {
        assertTrue(EditorSkin.shouldSelectCatalogEntry(0, 0));
        assertTrue(EditorSkin.shouldSelectCatalogEntry(0, 12));
        assertFalse(EditorSkin.shouldSelectCatalogEntry(1, 0));
        assertFalse(EditorSkin.shouldSelectCatalogEntry(2, 0));
        assertFalse(EditorSkin.shouldSelectCatalogEntry(0, -1));
    }

    @Test
    void previewRuntimeFailureIsIsolatedPerInstanceAndResetsOnContextOrPageChange() {
        AtomicBoolean linkage = new AtomicBoolean(false);
        EditorPreview.FailureState screenA = new EditorPreview.FailureState(linkage);
        EditorPreview.FailureState screenB = new EditorPreview.FailureState(linkage);

        assertTrue(screenA.recordFailure(new RuntimeException("transient shader error")));
        assertTrue(screenA.isFailed());
        assertFalse(screenA.recordFailure(new RuntimeException("repeat")));
        assertFalse(screenB.isFailed(), "reopened screen must recover cleanly");

        screenA.updateContext("eyes_catalog:mca:skins/eyes/1.png");
        assertFalse(screenA.isFailed());
        assertTrue(screenA.recordFailure(new RuntimeException("bad eye texture")));
        screenA.updateContext("eyes_catalog:mca:skins/eyes/2.png");
        assertFalse(screenA.isFailed());
    }

    @Test
    void previewLinkageErrorLatchesAcrossInstances() {
        AtomicBoolean linkage = new AtomicBoolean(false);
        EditorPreview.FailureState screenA = new EditorPreview.FailureState(linkage);
        EditorPreview.FailureState screenB = new EditorPreview.FailureState(linkage);

        assertTrue(screenA.recordFailure(new NoSuchMethodError("abi mismatch")));
        assertTrue(screenA.isFailed());
        assertTrue(screenB.isFailed());
        screenB.clearTransient();
        assertTrue(screenB.isFailed());
    }
}
