package com.otectus.mcaguiplus.client.screen;

import com.otectus.mcaguiplus.client.compat.McaEditorAccess;
import com.otectus.mcaguiplus.client.theme.GuiTheme;
import com.otectus.mcaguiplus.client.theme.ThemeColor;
import forge.net.conczin.mca.client.gui.VillagerEditorScreen;
import forge.net.conczin.mca.entity.VillagerEntityMCA;
import forge.net.conczin.mca.resources.data.skin.LayeredHair;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Themed, responsive cells for MCA's picker entries. */
public final class CatalogOverlay {
    private static final int PANEL_INSET = 6;
    private static final int CELL_GAP = 4;
    private static final int NORMAL_FIRST_ROW = 8;
    private static final int NORMAL_COLUMNS = 9;
    private static final int LAYERED_COLUMNS = 6;
    private static final int NORMAL_CELL_W = 64;
    private static final int NORMAL_CELL_H = 108;
    private static final int LAYERED_CELL_W = 76;
    private static final int LAYERED_CELL_H = 136;

    public record Cell(int index, EditorLayout.Rect rect) {}

    /**
     * Cell rectangles for the current picker page. MCA displays 17 normal entries as rows of 8 and 9, or six
     * layered-hair entries in one row. Its original render and hover bounds overlap; these cells preserve the row
     * counts and preferred sizes while shrinking to, and centring within, the supplied catalog panel.
     */
    public static List<Cell> cells(EditorLayout.Rect catalog, boolean layered, int total, int page, int perPage) {
        if (catalog.isEmpty() || total <= 0 || perPage <= 0 || page < 0) {
            return List.of();
        }

        long firstIndex = (long) page * perPage;
        if (firstIndex >= total || firstIndex > Integer.MAX_VALUE) {
            return List.of();
        }
        int onPage = (int) Math.min(perPage, total - firstIndex);
        int firstRow = Math.min(onPage, layered ? LAYERED_COLUMNS : NORMAL_FIRST_ROW);
        int secondRow = Math.max(0, onPage - firstRow);
        int rows = secondRow == 0 ? 1 : 2;
        int columns = layered ? LAYERED_COLUMNS : NORMAL_COLUMNS;

        EditorLayout.Rect inner = catalog.inset(PANEL_INSET);
        int availableCellW = (inner.w - CELL_GAP * (columns - 1)) / columns;
        int availableCellH = (inner.h - CELL_GAP * (rows - 1)) / rows;
        int cellW = Math.min(layered ? LAYERED_CELL_W : NORMAL_CELL_W, availableCellW);
        int cellH = Math.min(layered ? LAYERED_CELL_H : NORMAL_CELL_H, availableCellH);
        if (cellW <= 0 || cellH <= 0) {
            return List.of();
        }

        int gridH = rows * cellH + (rows - 1) * CELL_GAP;
        int gridY = inner.y + (inner.h - gridH) / 2;
        List<Cell> out = new ArrayList<>();
        for (int i = 0; i < onPage; i++) {
            int row = i < firstRow ? 0 : 1;
            int column = row == 0 ? i : i - firstRow;
            int inRow = row == 0 ? firstRow : secondRow;
            int rowW = inRow * cellW + (inRow - 1) * CELL_GAP;
            int rowX = inner.x + (inner.w - rowW) / 2;
            int x = rowX + column * (cellW + CELL_GAP);
            int y = gridY + row * (cellH + CELL_GAP);
            out.add(new Cell((int) firstIndex + i, new EditorLayout.Rect(x, y, cellW, cellH)));
        }
        return List.copyOf(out);
    }

    private List<Cell> cells = List.of();
    private int currentIndex = -1;
    private boolean empty = true;

    /** Snapshots the current page geometry and worn entry before preview rendering or input. */
    public List<String> prepare(VillagerEditorScreen screen, VillagerEntityMCA villager, String page, EditorLayout.Rect catalog) {
        List<String> selection = McaEditorAccess.filteredSelection(screen);
        prepare(screen, villager, page, catalog, selection);
        return selection;
    }

    /** Snapshots the current page geometry and worn entry using an already-fetched selection list. */
    public void prepare(VillagerEditorScreen screen, VillagerEntityMCA villager, String page,
                        EditorLayout.Rect catalog, List<String> selection) {
        boolean layered = page.startsWith("hair_");
        int perPage = McaEditorAccess.itemsPerPage(screen);
        int pageIndex = McaEditorAccess.selectionPage(screen);
        cells = cells(catalog, layered, selection.size(), pageIndex, perPage);
        empty = selection.isEmpty();
        String current = currentValue(screen, villager, page);
        currentIndex = current == null ? -1 : selection.indexOf(current);
    }

    /** Tiles under the previews; {@code hovered} is the global selection index returned by {@link #indexAt}. */
    public void renderUnder(GuiGraphics g, Font font, EditorLayout.Rect catalog, int hovered) {
        GuiTheme theme = GuiTheme.get();
        for (Cell c : cells) {
            EditorLayout.Rect r = c.rect();
            theme.draw(g, c.index() == hovered ? "tile_hover" : "tile", r.x + 1, r.y, r.w - 2, r.h);
        }
        if (empty) {
            Component empty = Component.translatable("gui.mcaguiplus.catalog.empty");
            GuiRenderUtils.centeredText(g, font, empty, catalog.cx(), catalog.cy() - font.lineHeight / 2, ThemeColor.EMPTY_TEXT);
        }
    }

    /** The current page's cells, shared by preview rendering and input. */
    public List<Cell> visibleCells() {
        return cells;
    }

    /** Returns the selection index under the pointer, or {@code -1} outside the catalog cells. */
    public int indexAt(double mouseX, double mouseY) {
        for (Cell cell : cells) {
            if (cell.rect().contains(mouseX, mouseY)) {
                return cell.index();
            }
        }
        return -1;
    }

    /** Frame and current-item indicator around the worn entry; call after MCA draws the grid. */
    public void renderOver(GuiGraphics g, Font font) {
        GuiTheme theme = GuiTheme.get();
        int accentColor = theme.color(ThemeColor.CATALOG_CURRENT);
        Component label = Component.translatable("gui.mcaguiplus.catalog.current");
        for (Cell c : cells) {
            if (c.index() == currentIndex) {
                EditorLayout.Rect r = c.rect();
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, 250.0F);
                theme.draw(g, "tile_current", r.x, r.y - 1, r.w, r.h + 2);
                if (r.w >= 8) {
                    g.fill(r.x + 3, r.bottom() - 2, r.right() - 3, r.bottom() - 1, accentColor);
                }
                if (font != null && font.width(label) + 6 <= r.w && r.h >= font.lineHeight + 8) {
                    int ly = r.bottom() - font.lineHeight - 3;
                    g.fill(r.x + 2, ly - 1, r.right() - 2, r.bottom() - 2, 0xB8000000);
                    g.drawString(font, label, r.cx() - font.width(label) / 2, ly, accentColor, theme.stageTextShadow());
                }
                g.pose().popPose();
            }
        }
    }

    private static String currentValue(VillagerEditorScreen screen, VillagerEntityMCA v, String page) {
        switch (page) {
            case "clothing":
                return v.getClothes();
            case "skin":
                return v.getSkin();
            case "hair":
                return v.getHairStyleId();
            default:
                LayeredHair.Category category = McaEditorAccess.layeredCategory(screen);
                return category == null ? null : Objects.toString(v.getLayeredHair(category), null);
        }
    }
}
