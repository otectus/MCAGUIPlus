package com.otectus.mcaguiplus;

import com.otectus.mcaguiplus.client.screen.CatalogOverlay;
import com.otectus.mcaguiplus.client.screen.EditorLayout;
import com.otectus.mcaguiplus.client.screen.EditorLayout.Kind;
import com.otectus.mcaguiplus.client.screen.EditorLayout.Rect;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Geometry checks across the GUI-scaled window sizes players actually get (1080p and 1440p at GUI scales 2-4,
 * the 854x480 default window, and ultrawide).
 */
class EditorLayoutTest {
    private static final int[][] SIZES = {
            {320, 240}, {427, 240}, {480, 270}, {640, 360}, {683, 384}, {854, 480}, {960, 540},
            {1280, 720}, {1920, 1080}, {1280, 540}, {853, 480}, {720, 405}
    };

    private static void inside(Rect r, int w, int h, String what) {
        if (r.isEmpty()) {
            return;
        }
        assertTrue(r.x >= 0 && r.y >= 0 && r.right() <= w && r.bottom() <= h, what + " off screen: " + r + " in " + w + "x" + h);
    }

    private static void disjoint(List<Rect> rects, String ctx) {
        for (int i = 0; i < rects.size(); i++) {
            for (int j = i + 1; j < rects.size(); j++) {
                assertFalse(rects.get(i).intersects(rects.get(j)), ctx + ": " + rects.get(i) + " overlaps " + rects.get(j));
            }
        }
    }

    @Test
    void mainPagesKeepZonesApartAndFitMcaColumn() {
        for (int[] s : SIZES) {
            for (boolean sheet : new boolean[]{true, false}) {
                for (boolean nav : new boolean[]{true, false}) {
                    EditorLayout l = EditorLayout.compute(s[0], s[1], Kind.MAIN, nav, sheet, false);
                    String ctx = s[0] + "x" + s[1] + " sheet=" + sheet + " nav=" + nav;
                    for (Rect r : new Rect[]{l.header, l.stage, l.stageRow, l.editor, l.editorRow, l.sheet, l.sheetRow, l.dock, l.rail,
                            l.leftArrow, l.rightArrow}) {
                        inside(r, s[0], s[1], ctx);
                    }
                    List<Rect> zones = new ArrayList<>(List.of(l.header, l.editor, l.editorRow));
                    for (Rect r : new Rect[]{l.stage, l.stageRow, l.sheet, l.sheetRow, l.dock, l.rail, l.leftArrow, l.rightArrow}) {
                        if (!r.isEmpty()) {
                            zones.add(r);
                        }
                    }
                    disjoint(zones, ctx);
                    // MCA's 175 px column (plus a Townstead scrollbar) sits inside the editor panel.
                    assertTrue(l.contentX >= l.editor.x && l.contentX + EditorLayout.CONTENT_W + EditorLayout.CONTENT_SLACK <= l.editor.right(), ctx);
                    if (s[1] >= 270) {
                        assertTrue(l.contentBottom - l.contentTop >= EditorLayout.CONTENT_NEED,
                                ctx + " content height " + (l.contentBottom - l.contentTop));
                    }
                    assertEquals(s[1] >= EditorLayout.DOCK_MIN_HEIGHT, l.dockMode, ctx);
                    if (nav) {
                        assertFalse(l.tiles.isEmpty(), ctx + " has no page tiles");
                    }
                }
            }
        }
    }

    @Test
    void wideWindowsShowStageAndSheet() {
        EditorLayout l = EditorLayout.compute(960, 540, Kind.MAIN, true, true, false);
        assertFalse(l.stage.isEmpty());
        assertFalse(l.sheet.isEmpty());
        assertTrue(l.editorTitle);
        assertTrue(l.stage.w >= 120 && l.sheet.w >= 150);
    }

    @Test
    void mainContentFitsTownsteadRootsAndCharacterPages() {
        for (int[] size : SIZES) {
            EditorLayout l = EditorLayout.compute(size[0], size[1], Kind.MAIN, true, true, false);
            int contentH = l.contentBottom - l.contentTop;
            assertTrue(contentH >= EditorLayout.TOWNSTEAD_ROOT_CONTENT_H);
            assertTrue(contentH >= EditorLayout.TOWNSTEAD_CHARACTER_CONTENT_H);
        }
    }

    @Test
    void pageTilesDoNotOverlapAndStayInTheirStrip() {
        for (int[] s : SIZES) {
            EditorLayout l = EditorLayout.compute(s[0], s[1], Kind.MAIN, true, true, false);
            int n = 8;
            List<Rect> tiles = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                Rect t = l.tile(i, n);
                if (!l.dockMode && t.bottom() > l.tiles.bottom()) {
                    continue; // the rail only shows what fits
                }
                assertTrue(t.x >= l.tiles.x - 1 && t.right() <= (l.dockMode ? l.dock.right() : l.rail.right()), s[0] + "x" + s[1] + " tile " + t);
                tiles.add(t);
            }
            disjoint(tiles, s[0] + "x" + s[1] + " tiles");
        }
    }

    @Test
    void pickerHeaderControlsAndFooterFit() {
        for (int[] s : SIZES) {
            EditorLayout l = EditorLayout.compute(s[0], s[1], Kind.SELECTION, true, true, true);
            String ctx = s[0] + "x" + s[1];
            List<Rect> header = List.of(l.title, l.search, l.genderA, l.genderB, l.extraBtn);
            disjoint(header, ctx + " header");
            for (Rect r : header) {
                assertTrue(r.isEmpty() || (r.x >= l.header.x && r.right() <= l.header.right()), ctx + " header control " + r);
            }
            inside(l.catalog, s[0], s[1], ctx);
            inside(l.footer, s[0], s[1], ctx);
            assertFalse(l.catalog.intersects(l.footer), ctx);
            assertTrue(l.title.w >= 40, ctx);
        }
    }

    @Test
    void mcaPickerGridFitsTheCatalog() {
        for (int[] s : SIZES) {
            EditorLayout l = EditorLayout.compute(s[0], s[1], Kind.SELECTION, true, true, true);
            List<CatalogOverlay.Cell> cells = CatalogOverlay.cells(l.catalog, false, 40, 0, 17);
            for (CatalogOverlay.Cell c : cells) {
                assertTrue(c.rect().x >= l.catalog.x && c.rect().right() <= l.catalog.right(), s[0] + "x" + s[1] + " cell " + c);
                assertTrue(c.rect().y >= l.catalog.y && c.rect().bottom() <= l.catalog.bottom(), s[0] + "x" + s[1] + " cell " + c);
            }
            for (int i = 0; i < cells.size(); i++) {
                for (int j = i + 1; j < cells.size(); j++) {
                    assertFalse(cells.get(i).rect().intersects(cells.get(j).rect()),
                            s[0] + "x" + s[1] + " cells overlap: " + cells.get(i) + " and " + cells.get(j));
                }
            }
        }
    }

    @Test
    void narrativePagesFitTheStoryWidth() {
        for (int[] s : SIZES) {
            EditorLayout l = EditorLayout.compute(s[0], s[1], Kind.NARRATIVE, true, true, false);
            inside(l.narrative, s[0], s[1], s[0] + "x" + s[1]);
            assertFalse(l.narrative.intersects(l.stage), s[0] + "x" + s[1]);
            if (s[0] >= 427) {
                assertTrue(l.narrative.w >= 330 || l.stage.isEmpty(), s[0] + "x" + s[1] + " narrative " + l.narrative);
            }
        }
    }

    @Test
    void slotsSplitARowWithoutGapsAtTheEdges() {
        Rect row = new Rect(10, 20, 197, 20);
        Rect a = EditorLayout.slot(row, 0, 3);
        Rect c = EditorLayout.slot(row, 2, 3);
        assertEquals(row.x, a.x);
        assertEquals(row.right(), c.right());
        disjoint(List.of(a, EditorLayout.slot(row, 1, 3), c), "slots");
    }
}
