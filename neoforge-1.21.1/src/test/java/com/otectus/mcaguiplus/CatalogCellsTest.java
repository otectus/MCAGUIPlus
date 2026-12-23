package com.otectus.mcaguiplus;

import com.otectus.mcaguiplus.client.screen.CatalogOverlay;
import com.otectus.mcaguiplus.client.screen.EditorLayout;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogCellsTest {
    private static final EditorLayout.Rect STANDARD_CATALOG = new EditorLayout.Rect(20, 30, 420, 190);

    @Test
    void clothingPageUsesMcaEightAndNineRowShape() {
        List<CatalogOverlay.Cell> cells = CatalogOverlay.cells(STANDARD_CATALOG, false, 40, 0, 17);
        assertEquals(17, cells.size());
        assertEquals(cells.get(0).rect().y, cells.get(7).rect().y);
        assertTrue(cells.get(8).rect().y > cells.get(7).rect().bottom());
        assertEquals(cells.get(8).rect().y, cells.get(16).rect().y);
        assertEquals(41, cells.get(0).rect().w);
        assertEquals(87, cells.get(0).rect().h);
        assertDisjointAndInside(cells, STANDARD_CATALOG);
    }

    @Test
    void lastPageShowsOnlyTheRemainder() {
        List<CatalogOverlay.Cell> cells = CatalogOverlay.cells(STANDARD_CATALOG, false, 40, 2, 17);
        assertEquals(6, cells.size());
        assertEquals(34, cells.get(0).index());
        assertEquals(cells.get(0).rect().y, cells.get(5).rect().y);
        assertDisjointAndInside(cells, STANDARD_CATALOG);
    }

    @Test
    void layeredHairUsesOneWideRow() {
        List<CatalogOverlay.Cell> cells = CatalogOverlay.cells(STANDARD_CATALOG, true, 10, 0, 6);
        assertEquals(6, cells.size());
        assertEquals(64, cells.get(0).rect().w);
        assertEquals(136, cells.get(0).rect().h);
        assertEquals(68, cells.get(1).rect().x - cells.get(0).rect().x);
        assertDisjointAndInside(cells, STANDARD_CATALOG);
    }

    @Test
    void dynamic785GalleryCapacitiesStayDisjointAndInside() {
        for (int perPage : new int[]{4, 8, 12, 15, 20, 24}) {
            List<CatalogOverlay.Cell> cells = CatalogOverlay.cells(STANDARD_CATALOG, false, 50, 0, perPage);
            assertEquals(perPage, cells.size());
            assertDisjointAndInside(cells, STANDARD_CATALOG);
        }
    }

    @Test
    void normalCellsShrinkToNarrowCatalogWithoutOverlap() {
        EditorLayout.Rect catalog = new EditorLayout.Rect(4, 30, 312, 182);
        List<CatalogOverlay.Cell> cells = CatalogOverlay.cells(catalog, false, 40, 0, 17);
        assertEquals(17, cells.size());
        assertEquals(29, cells.get(0).rect().w);
        assertEquals(83, cells.get(0).rect().h);
        assertDisjointAndInside(cells, catalog);
    }

    @Test
    void cellsShrinkVerticallyForMinimumSupportedHeight() {
        EditorLayout.Rect catalog = new EditorLayout.Rect(4, 30, 312, 142);
        List<CatalogOverlay.Cell> cells = CatalogOverlay.cells(catalog, false, 17, 0, 17);
        assertEquals(63, cells.get(0).rect().h);
        assertDisjointAndInside(cells, catalog);
    }

    @Test
    void wideCatalogScalesCellsUpToReadableCap() {
        EditorLayout.Rect catalog = new EditorLayout.Rect(320, 46, 632, 434);
        List<CatalogOverlay.Cell> normal = CatalogOverlay.cells(catalog, false, 40, 0, 17);
        List<CatalogOverlay.Cell> layered = CatalogOverlay.cells(catalog, true, 10, 0, 6);
        assertEquals(64, normal.get(0).rect().w);
        assertEquals(108, normal.get(0).rect().h);
        assertEquals(76, layered.get(0).rect().w);
        assertEquals(136, layered.get(0).rect().h);
        assertDisjointAndInside(normal, catalog);
        assertDisjointAndInside(layered, catalog);
    }

    @Test
    void emptySelectionHasNoCells() {
        assertEquals(0, CatalogOverlay.cells(STANDARD_CATALOG, false, 0, 0, 17).size());
    }

    private static void assertDisjointAndInside(List<CatalogOverlay.Cell> cells, EditorLayout.Rect catalog) {
        for (int i = 0; i < cells.size(); i++) {
            EditorLayout.Rect cell = cells.get(i).rect();
            assertTrue(cell.x >= catalog.x && cell.y >= catalog.y);
            assertTrue(cell.right() <= catalog.right() && cell.bottom() <= catalog.bottom());
            for (int j = i + 1; j < cells.size(); j++) {
                assertFalse(cell.intersects(cells.get(j).rect()), cells.get(i) + " overlaps " + cells.get(j));
            }
        }
    }
}
