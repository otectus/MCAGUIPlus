package com.otectus.mcaguiplus.client.screen;

/**
 * Pure, resolution-independent geometry for the MCA GUI+ editor (no Minecraft classes, unit tested).
 * <p>
 * Three zones as in Origins GUI+: a header bar, a centre stage and a page dock. The centre holds the 3D preview
 * stage, the editor panel framing MCA's fixed 175 px control column, and an optional character sheet. Picker
 * pages replace the centre with one wide catalog panel; Destiny's location and story pages use one wide
 * narrative panel. Windows shorter than {@link #DOCK_MIN_HEIGHT} move the page tiles into a vertical rail so
 * MCA's control column (about {@link #CONTENT_NEED} px tall) still fits; on those windows the picker controls
 * sit in a footer row instead of the dock.
 */
public final class EditorLayout {
    /** MCA's control column width (VillagerEditorScreen.DATA_WIDTH). */
    public static final int CONTENT_W = 175;
    /** Extra width a Townstead control column takes for its scrollbar. */
    public static final int CONTENT_SLACK = 6;
    public static final int EDITOR_PAD_X = 8;
    public static final int EDITOR_PAD_Y = 6;
    public static final int EDITOR_W = CONTENT_W + CONTENT_SLACK + EDITOR_PAD_X * 2;
    /** Townstead 0.7.6/0.8.1 RootPicker height, measured from its editor-content origin. */
    public static final int TOWNSTEAD_ROOT_CONTENT_H = 185;
    /** Townstead's Features strip (20 px + gap) and scrolling gene column (148 px). */
    public static final int TOWNSTEAD_CHARACTER_CONTENT_H = 172;
    /** Height MCA's tallest page (villager General with Townstead's naming and life rows) needs. */
    public static final int CONTENT_NEED = Math.max(200, Math.max(TOWNSTEAD_ROOT_CONTENT_H, TOWNSTEAD_CHARACTER_CONTENT_H));
    public static final int EDITOR_TITLE_H = 24;
    public static final int DOCK_MIN_HEIGHT = 340;
    /** Preferred catalog width before space can be allocated to a separate preview stage. */
    public static final int PICKER_GRID_W = 380;
    public static final int ROW_H = 20;
    public static final int ROW_GAP = 4;
    public static final int RAIL_W = 24;
    /** Page tile size in the rail; dock tiles use {@link #DOCK_TILE}. */
    public static final int TILE = 20;
    public static final int DOCK_TILE = 26;

    public enum Kind {
        /** Stage + editor panel (+ character sheet). */
        MAIN,
        /** A picker grid across the whole centre. */
        SELECTION,
        /** Destiny location and story pages: one wide panel (+ stage when there is room). */
        NARRATIVE
    }

    public static final class Rect {
        public static final Rect EMPTY = new Rect(0, 0, 0, 0);

        public final int x;
        public final int y;
        public final int w;
        public final int h;

        public Rect(int x, int y, int w, int h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        public int right() { return x + w; }
        public int bottom() { return y + h; }
        public int cx() { return x + w / 2; }
        public int cy() { return y + h / 2; }
        public boolean isEmpty() { return w <= 0 || h <= 0; }

        public boolean contains(double px, double py) {
            return !isEmpty() && px >= x && px < right() && py >= y && py < bottom();
        }

        public boolean intersects(Rect o) {
            return !isEmpty() && !o.isEmpty() && x < o.right() && right() > o.x && y < o.bottom() && bottom() > o.y;
        }

        public Rect inset(int d) {
            return new Rect(x + d, y + d, Math.max(0, w - d * 2), Math.max(0, h - d * 2));
        }

        @Override
        public String toString() {
            return "Rect[" + x + "," + y + " " + w + "x" + h + "]";
        }
    }

    public final int screenW;
    public final int screenH;
    public final Kind kind;
    /** True when page tiles sit in a bottom dock; false when they sit in a left rail. */
    public final boolean dockMode;

    public final Rect header;
    public final Rect title;
    /** Right-hand header controls, picker pages only: search field, gender pair, extra button. */
    public final Rect search;
    public final Rect genderA;
    public final Rect genderB;
    public final Rect extraBtn;

    public final Rect leftArrow;
    public final Rect rightArrow;
    public final Rect rail;
    public final Rect dock;
    /** Tile strip inside the dock or rail. */
    public final Rect tiles;

    public final Rect stage;
    public final Rect stageRow;
    public final Rect editor;
    public final Rect editorRow;
    public final Rect sheet;
    public final Rect sheetRow;
    public final Rect catalog;
    /** Picker controls: inside the dock, or a footer row on short windows. */
    public final Rect footer;
    public final Rect narrative;

    /** Left edge and top of MCA's control column inside the editor panel. */
    public final int contentX;
    public final int contentTop;
    public final int contentBottom;
    public final boolean editorTitle;

    private EditorLayout(Builder b) {
        this.screenW = b.w;
        this.screenH = b.h;
        this.kind = b.kind;
        this.dockMode = b.dockMode;
        this.header = b.header;
        this.title = b.title;
        this.search = b.search;
        this.genderA = b.genderA;
        this.genderB = b.genderB;
        this.extraBtn = b.extraBtn;
        this.leftArrow = b.leftArrow;
        this.rightArrow = b.rightArrow;
        this.rail = b.rail;
        this.dock = b.dock;
        this.tiles = b.tiles;
        this.stage = b.stage;
        this.stageRow = b.stageRow;
        this.editor = b.editor;
        this.editorRow = b.editorRow;
        this.sheet = b.sheet;
        this.sheetRow = b.sheetRow;
        this.catalog = b.catalog;
        this.footer = b.footer;
        this.narrative = b.narrative;
        this.contentX = b.contentX;
        this.contentTop = b.contentTop;
        this.contentBottom = b.contentBottom;
        this.editorTitle = b.editorTitle;
    }

    private static final class Builder {
        int w, h;
        Kind kind;
        boolean dockMode;
        Rect header = Rect.EMPTY, title = Rect.EMPTY, search = Rect.EMPTY, genderA = Rect.EMPTY, genderB = Rect.EMPTY,
                extraBtn = Rect.EMPTY, leftArrow = Rect.EMPTY, rightArrow = Rect.EMPTY, rail = Rect.EMPTY, dock = Rect.EMPTY,
                tiles = Rect.EMPTY, stage = Rect.EMPTY, stageRow = Rect.EMPTY, editor = Rect.EMPTY, editorRow = Rect.EMPTY,
                sheet = Rect.EMPTY, sheetRow = Rect.EMPTY, catalog = Rect.EMPTY, footer = Rect.EMPTY, narrative = Rect.EMPTY;
        int contentX, contentTop, contentBottom;
        boolean editorTitle;
    }

    /**
     * @param pageNav     the screen shows page tiles (MCA's page selection)
     * @param sheetWanted the character sheet is enabled in the config
     * @param extraHeaderButton a picker page has a Library / Advanced Hair button
     */
    public static EditorLayout compute(int screenW, int screenH, Kind kind, boolean pageNav, boolean sheetWanted,
                                       boolean extraHeaderButton) {
        Builder b = new Builder();
        int w = Math.max(320, screenW);
        int h = Math.max(200, screenH);
        b.w = w;
        b.h = h;
        b.kind = kind;
        b.dockMode = h >= DOCK_MIN_HEIGHT;

        boolean compactMain = kind == Kind.MAIN && h < 260;
        int pad = compactMain ? 2 : h < 280 ? 4 : (b.dockMode ? 10 : 6);
        int gap = compactMain ? 2 : b.dockMode ? 8 : 4;
        int headerH = b.dockMode ? 28 : 22;
        int dockH = 42;
        boolean narrow = w < 560;

        b.header = new Rect(pad, pad, w - pad * 2, headerH);
        int controlY = b.header.y + (headerH - 20) / 2;

        boolean tilesShown = pageNav && kind == Kind.MAIN;
        boolean hasDock = b.dockMode && (tilesShown || kind == Kind.SELECTION);
        if (hasDock) {
            b.dock = new Rect(pad, h - pad - dockH, w - pad * 2, dockH);
        }

        // Header: title on the left, picker controls on the right.
        int cursorRight = b.header.right() - 4;
        if (kind == Kind.SELECTION) {
            if (extraHeaderButton) {
                int ew = narrow ? 64 : 84;
                b.extraBtn = new Rect(cursorRight - ew, controlY, ew, 20);
                cursorRight = b.extraBtn.x - 4;
            }
            int gw = narrow ? 52 : 70;
            b.genderB = new Rect(cursorRight - gw, controlY, gw, 20);
            b.genderA = new Rect(b.genderB.x - gw, controlY, gw, 20);
            cursorRight = b.genderA.x - 4;
            int minTitle = narrow ? 70 : 120;
            int sw = Math.max(60, Math.min(narrow ? 110 : 160, cursorRight - (b.header.x + 8) - minTitle));
            b.search = new Rect(cursorRight - sw, controlY + 1, sw, 18);
            cursorRight = b.search.x - 6;
        }
        b.title = new Rect(b.header.x + 8, b.header.y, Math.max(40, cursorRight - (b.header.x + 8)), headerH);

        int centerTop = b.header.bottom() + gap;
        int centerBottom = hasDock ? b.dock.y - gap : h - pad;

        int span = Math.min(w - pad * 2, 1000);
        int left = (w - span) / 2;
        int right = left + span;
        int innerLeft = left;
        int innerRight = right;
        int colGap = narrow ? 6 : 8;

        boolean arrows = hasDock && tilesShown && w >= 640;
        if (arrows) {
            int aw = 22;
            int ah = 34;
            int ay = centerTop + (centerBottom - ROW_H - ROW_GAP - centerTop - ah) / 2;
            b.leftArrow = new Rect(left, ay, aw, ah);
            b.rightArrow = new Rect(right - aw, ay, aw, ah);
            innerLeft = b.leftArrow.right() + colGap;
            innerRight = b.rightArrow.x - colGap;
        }
        if (tilesShown && !b.dockMode) {
            b.rail = new Rect(left, centerTop, RAIL_W, centerBottom - centerTop);
            innerLeft = b.rail.right() + colGap;
        }
        if (hasDock) {
            // Symmetric margins keep the tiles centred on the dock; the right margin holds the page counter.
            int margin = 58;
            int ty = b.dock.y + (dockH - DOCK_TILE) / 2;
            b.tiles = new Rect(b.dock.x + margin, ty, Math.max(DOCK_TILE, b.dock.w - margin * 2), DOCK_TILE);
        } else if (!b.rail.isEmpty()) {
            b.tiles = new Rect(b.rail.x + 2, b.rail.y + 4, RAIL_W - 4, b.rail.h - 8);
        }
        int innerW = Math.max(160, innerRight - innerLeft);

        switch (kind) {
            case SELECTION -> {
                // Reserve space for the catalog first, then use spare width for the hover preview.
                int stageW = Math.min(320, innerW - PICKER_GRID_W - colGap);
                boolean stageShown = stageW >= 140;
                int catX = stageShown ? innerLeft + stageW + colGap : innerLeft;
                int catW = stageShown ? innerW - stageW - colGap : innerW;
                if (hasDock) {
                    b.catalog = new Rect(catX, centerTop, catW, centerBottom - centerTop);
                    b.footer = new Rect(b.dock.x + 6, b.dock.y + (dockH - ROW_H) / 2, b.dock.w - 12, ROW_H);
                    if (stageShown) {
                        int rowY = centerBottom - ROW_H;
                        b.stage = new Rect(innerLeft, centerTop, stageW, rowY - ROW_GAP - centerTop);
                        b.stageRow = new Rect(innerLeft, rowY, stageW, ROW_H);
                    }
                } else {
                    int rowY = centerBottom - ROW_H;
                    b.catalog = new Rect(catX, centerTop, catW, rowY - ROW_GAP - centerTop);
                    b.footer = new Rect(innerLeft, rowY, innerW, ROW_H);
                    if (stageShown) {
                        b.stage = new Rect(innerLeft, centerTop, stageW, rowY - ROW_GAP - centerTop);
                    }
                }
            }
            case NARRATIVE -> {
                int rowY = centerBottom - ROW_H;
                int panelH = rowY - ROW_GAP - centerTop;
                int narrMin = 330;
                int stageW = Math.min(300, innerW - narrMin - colGap);
                if (stageW >= 110) {
                    int narrW = Math.min(innerW - stageW - colGap, 640);
                    int total = stageW + colGap + narrW;
                    int gx = innerLeft + (innerW - total) / 2;
                    b.stage = new Rect(gx, centerTop, stageW, panelH);
                    b.stageRow = new Rect(gx, rowY, stageW, ROW_H);
                    b.narrative = new Rect(b.stage.right() + colGap, centerTop, narrW, centerBottom - centerTop);
                } else {
                    int narrW = Math.min(innerW, 640);
                    b.narrative = new Rect(innerLeft + (innerW - narrW) / 2, centerTop, narrW, centerBottom - centerTop);
                }
            }
            default -> {
                int rowY = centerBottom - ROW_H;
                int panelTop = centerTop;
                int panelH = rowY - ROW_GAP - panelTop;
                int rest = innerW - EDITOR_W - colGap;
                int stageW;
                int sheetW = 0;
                int stageMin = 120;
                int sheetMin = 150;
                if (sheetWanted && rest - colGap >= stageMin + sheetMin) {
                    stageW = clamp(Math.round((rest - colGap) * 0.5F), stageMin, 340);
                    sheetW = Math.min(rest - colGap - stageW, 400);
                    if (sheetW < sheetMin) {
                        stageW -= sheetMin - sheetW;
                        sheetW = sheetMin;
                    }
                } else {
                    stageW = Math.min(rest, 380);
                }
                boolean stageShown = stageW >= 60;
                int total = (stageShown ? stageW + colGap : 0) + EDITOR_W + (sheetW > 0 ? colGap + sheetW : 0);
                int gx = innerLeft + Math.max(0, (innerW - total) / 2);
                if (stageShown) {
                    b.stage = new Rect(gx, panelTop, stageW, panelH);
                    b.stageRow = new Rect(gx, rowY, stageW, ROW_H);
                    gx = b.stage.right() + colGap;
                }
                b.editor = new Rect(gx, panelTop, EDITOR_W, panelH);
                b.editorRow = new Rect(gx, rowY, EDITOR_W, ROW_H);
                if (sheetW > 0) {
                    b.sheet = new Rect(b.editor.right() + colGap, panelTop, sheetW, panelH);
                    b.sheetRow = new Rect(b.sheet.x, rowY, sheetW, ROW_H);
                }
                b.editorTitle = panelH - EDITOR_PAD_Y * 2 >= CONTENT_NEED + EDITOR_TITLE_H;
                b.contentX = b.editor.x + EDITOR_PAD_X;
                int verticalPadding = clamp((panelH - TOWNSTEAD_ROOT_CONTENT_H) / 2, 0, EDITOR_PAD_Y);
                b.contentTop = b.editor.y + verticalPadding + (b.editorTitle ? EDITOR_TITLE_H : 0);
                b.contentBottom = b.editor.bottom() - verticalPadding;
            }
        }
        return new EditorLayout(b);
    }

    /** Tile i of n in the dock (horizontal, centred) or rail (vertical), before scrolling. */
    public Rect tile(int i, int n) {
        if (tiles.isEmpty() || n <= 0) {
            return Rect.EMPTY;
        }
        if (dockMode) {
            int roomPerTile = (tiles.w + 6) / n - 6;
            int width = roomPerTile >= 70 ? Math.min(100, roomPerTile) : DOCK_TILE;
            int step = width + 6;
            int total = n * step - 6;
            int startX = tiles.x + Math.max(0, (tiles.w - total) / 2);
            return new Rect(startX + i * step, tiles.y, width, DOCK_TILE);
        }
        int step = TILE + 2;
        return new Rect(tiles.x, tiles.y + i * step, TILE, TILE);
    }

    /** Splits a control row into {@code n} equal slots with 3 px gaps. */
    public static Rect slot(Rect row, int i, int n) {
        if (row.isEmpty() || n <= 0) {
            return Rect.EMPTY;
        }
        int gapW = 3;
        int each = (row.w - gapW * (n - 1)) / n;
        int x = row.x + i * (each + gapW);
        int width = i == n - 1 ? row.right() - x : each;
        return new Rect(x, row.y, width, row.h);
    }

    static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
