# Editor, Pickers, & Character Sheet

MCA GUI+ restructures MCA Reborn's customization screens into consistent, theme-driven zones while letting MCA and add-ons build every widget inside them. This page documents every zone, layout mode, platform-specific addition, and interactive readout.

---

## Main Editor Workspace

When you open the full **Villager Editor**, **Self Editor**, **Limited Editor**, or the character-setup pages of **Destiny**, the screen divides into four clear zones:

```text
+-----------------------------------------------------------------------+
| Header Bar: Bold Page Title + Subtitle (+ MCA Destiny Banner)         |
+--------------------+---------------------------+----------------------+
|                    |  [Icon] Page Title        | [Icon] Name          |
|  3D Preview Stage  |  -----------------------  |        Age · Job     |
|  [Height]   [Age]  |  Dark Editor Well         | -------------------- |
|                    |  (MCA 175px controls)     |  Identity / Root     |
|   3D Entity View   |                           |  Personality         |
|     [Pedestal]     |                           |  Traits Cards        |
|                    |                           |  Appearance+Swatches |
|                    |                           |  Relations           |
|                    |                           |  10 Genetics Meters  |
+--------------------+---------------------------+----------------------+
| [Spin][Follow][Rst]| [Presets] [Export Skin]   |  [Done / Next/Accept]|
+--------------------+---------------------------+----------------------+
|  [<]           [Tile] [Tile] [Tile] [Tile] [Tile]           1 / N [>] |
+-----------------------------------------------------------------------+
```

### 1. Top Header Bar
- Displays the active page title in bold alongside a contextual subtitle (`Your Character`, `<Screen Title> · <Villager Name>`, `Create your character`, `Comb`, or `Needle & Thread`).
- On **Destiny**'s non-picker pages, displays MCA's banner (`mca:textures/banner.png`) on the right side of the header when horizontal space permits.

### 2. Interactive 3D Preview Stage (Left Column)
The stage renders the edited villager—or your own player entity when editing yourself with MCA's **Player** or **Vanilla** model active (including on Destiny's `destiny` and `story` narrative pages)—through Minecraft's `InventoryScreen.renderEntityInInventory`, preserving MCA bodies, clothing, layered hair, and Townstead attachments. Around each preview render, `EditorPreview` saves, temporarily clears (`0` / `false`), and restores `hurtTime`, `deathTime`, `isInvisible()`, and Townstead's `InvisFade` state so invisible or mid-fade characters display cleanly without mutating live entity state.

- **Camera Controls:**
  - **Drag left/right:** 360° yaw rotation (`hasDragged` hides the `"Drag to rotate"` hint after your first drag).
  - **Mouse wheel:** Zooms from `0.6x` to `2.2x`.
  - **Keyboard (`A`/`D` or `Left`/`Right`):** Smoothly rotates at `120°/s` while no text box is focused.
  - **Reset (`R` over stage or Reset button):** Snaps yaw back to `0°`, zoom back to `1.0x`, and clears any transient preview render error.
- **Stage Footer Controls:**
  - **Spin (`Spin: On` / `Spin: Off`):** Slowly turns the character (`24°/s`) while idle. Editing any widget, dragging, zooming, or switching pages pauses Spin for **4 seconds** and smoothly eases the character back to face the camera so you can see your change immediately.
  - **Follow (`Follow: On` / `Follow: Off`):** Lets the character's head track your cursor when not dragging.
  - **Reset:** Faces the camera and resets zoom.
- **Badges, Multi-Line Hints, & Extreme-Scale Framing:**
  - **Height badge (top-left):** Current bounding-box height in blocks (`%.2f blocks`).
  - **Age-state badge (top-right):** Current villager age state (omitted when editing yourself, unless supplied by a Destiny contributor).
  - **Wrapped bottom hints:** Stage hints (such as MCA's non-villager player-model offspring note) wrap automatically up to 3 lines inside the stage width so text never clips past the frame.
  - **Extreme-scale framing (`0.1.5+`):** Fits both very tall figures and tiny silhouettes (`< 0.95` blocks tall) inside the vertical stage bounds while keeping both face and feet legible on the pedestal at reset zoom.
  - **Stray preview widgets:** Widgets that MCA add-ons place in MCA's old preview column (such as Townstead's villager UUID badge) are automatically centered underneath the stage badges so they never collide with the figure.
- **Presets Comparison:** On the **Presets** page (when a preset preview is active), the stage splits side by side into **Original** (left) and **Preview** (right) on separate pedestals.
- **Per-View Render Error Recovery (`0.1.5+`):** If entity rendering throws a transient runtime exception (for example due to an incompatible custom renderer on one outfit or layer), MCA GUI+ clears the depth buffer, shows **`Preview unavailable`** on the stage, and **automatically retries** as soon as you switch pages, hover a different picker tile, reset the camera, or reopen the screen. Only structural `LinkageError` mismatches disable previews for the remainder of the client session.

### 3. Framed Editor Panel (Center Column)
- Wraps MCA's fixed `175 px` control column inside a dark `editor_well` sprite (`5 px` inset) so white text drawn by MCA and add-ons stays readable across themes.
- Displays the active page's item icon, bold title, and horizontal divider at the top of the panel whenever vertical space allows (`panel height - 12 >= 224` GUI pixels).
- Anchors footer actions cleanly:
  - When the Character Sheet is visible, **Done** (or **Next** / **Accept** in Destiny) sits under the Character Sheet while **Presets** and **Export Skin** share the row under the Editor Panel.
  - When the Character Sheet is hidden or disabled, **Presets**, **Export Skin**, and **Done** / **Accept** share the row under the Editor Panel.

### 4. Live Character Sheet (Right Column)
When `showCharacterSheet` is enabled in config and the window is wide enough to fit both the Stage (`>= 120 px`) and Character Sheet (`>= 150 px`) alongside the Editor Panel (`197 px`), the scrollable Character Sheet updates live with every change:

![Visual Clothing Picker grid showcasing clickable outfit thumbnails and search filtering](/screenshots/docs/mca-gui-plus/visual-clothing-picker-grid.webp "Search and preview village outfits visually across 3D character portraits.")

| Section | Visibility | What It Shows |
|---|---|---|
| **Header** | Always | Inset `slot` with player head (self) or male/female MCA villager spawn egg, bold name (or `Unnamed`), and summary (`<Age> <Gender> · <Profession or Player>`). |
| **Identity** | Destiny contributor active with summary rows (`0.1.5+`) | Concise contributor-supplied identity rows (label, value, and optional muted detail line) at the top of the sheet. |
| **Root** | Townstead installed & entity has a Root *(and not superseded by Identity)* | Root name, **Species**, **Ancestry**, **Lineage** (non-blank rows), and up to 3 wrapped lines of **Backstory** (hover for full backstory tooltip when truncated). |
| **Personality** | Villagers only | Active MCA personality name and wrapped description (or `None`). |
| **Traits** | Always | Alphabetically sorted **Trait** cards (`card` sprite), each showing up to 3 description lines with a full-text tooltip if truncated (or `No traits`). |
| **Appearance** | Always | **Model** (when editing self), **Arms** (`Slim` / `Wide`, on NeoForge `1.21.1` / MCA `7.8+`), prettified **Skin**, **Clothes** (MCA's `none` profession folder is shown as `Casual`), **Hair** (`hairStyleId` or `hairBase`), **Eyes** (prettified eye style texture, on NeoForge `1.21.1` / MCA `7.8+`), plus `14×14` **colour swatches** for Skin colour, Hair colour, and Eye colour—splitting into **Right eye** and **Left eye** swatches when the **Heterochromia** trait is active. Hover any swatch for its `#RRGGBB` hex code. |
| **Relations** | Villagers only | **Father**, **Mother**, and **Spouse** names (when present in villager data), **Hearts with you**, and current **Mood**. |
| **Genetics** | Always | 10 live meter bars (`Size`, `Width`, `Breast`, `Melanin`, `Hemoglobin`, `Eumelanin`, `Pheomelanin`, `Eye Brightness`, `Voice`, `Voice Tone`). Hover any bar for its `0%–100%` percentage tooltip. |

---

## Page Dock & Responsive Window Scaling

MCA GUI+ adapts smoothly from `1920×1080` ultrawide down to `320×240` minimum scaled windows:

![Compact left icon rail layout of the MCA GUI+ Villager Editor on short GUI heights](/screenshots/docs/mca-gui-plus/villager-editor-compact-rail.webp "When scaled GUI height drops below 340 px, page tiles automatically move into a vertical left icon rail.")

| Window Dimension | Mode | Behavior |
|---|---|---|
| **GUI height `>= 340 px`** | **Bottom Page Dock** | Page tiles sit in a `42 px` tall horizontal dock at the bottom with a `current / total` counter on the right. Tiles expand to `70–100 px` wide with **item icon + label** when horizontal space permits, or collapse cleanly to `26×26 px` icon tiles when tight. |
| **GUI width `>= 640 px`** *(in Dock mode)* | **Side Navigation Arrows** | Adds `<` and `>` `GlyphButton` arrows flanking the main workspace to step pages backward and forward (wrapping around). |
| **GUI height `< 340 px`** | **Compact Left Rail** | Moves page tiles into a `24 px` wide vertical `20×20 px` icon rail on the left so MCA's control column retains full height. On picker screens, moves picker paging/Done controls into a compact `20 px` footer bar. |
| **Narrow GUI width** | **Progressive Collapse** | First narrows the Stage and Character Sheet; if total width cannot fit `120 px` Stage + `150 px` Sheet beside the Editor Panel, hides the Character Sheet and gives the remaining width (up to `380 px`) to the Stage. Below `60 px` Stage width, focuses solely on the Editor Panel. |

---

## Responsive Tiled Pickers (`Comb`, `Needle & Thread`, Skin, Hair, Clothes, & 1.21.1 Eyes)

Opening **Clothes** (`clothing`), **Skin** (`skin`), **Hair** (`hair`), **Layered Hair** (`hair_*`), **Eyes** (`eyes_catalog` on NeoForge `1.21.1` / MCA `7.8+`), **Comb**, or **Needle & Thread** switches the workspace to **Selection Mode**:

![Visual Hairstyle Picker modal rendering dozens of clickable 3D villager bust previews](/screenshots/docs/mca-gui-plus/visual-hairstyle-picker-grid.webp "Browse every hairstyle visually as live rendered previews instead of guessing numeric IDs.")

- **Header Controls:** Right-aligned inside the top header bar are the themed **Search** box (`Ctrl+F` or `/`), gender filter toggles (**Masculine** / **Feminine** on Forge `1.20.1`; MCA `7.8.5`'s multi-button **All / Neutral / Female / Male** gender filter strip on NeoForge `1.21.1`), and the **Advanced Hair** (or **Library**) button when available. If both **Advanced Hair** and **Library** appear on the same screen, **Advanced Hair** stays in the header and **Library** docks neatly in the bottom bar.
- **Non-Overlapping Grid (`CatalogOverlay`):**
  - **Normal Pickers (`clothing`, `skin`, `hair`, and 1.21.1 `eyes_catalog`):** Preserves MCA's classic 17-entry page structure as **rows of 8 and 9** (and dynamically adapts to any custom `itemsPerPage` gallery capacity on NeoForge `1.21.1` MCA `7.8.5`), scaling cell sizes up to `64×108 px` on large screens and shrinking proportionally down to `320×240` with zero overlap.
  - **Layered Hair (`hair_*`):** Displays up to **6 entries** in a single centered row up to `76×136 px` per cell. `hair_back` automatically rotates previews `180°` so you can see the back of the head.
  - **Equipped Highlight (`Current` Badge + `tile_current`, `0.1.5+`):** Frames the currently worn outfit, skin, hairstyle, or eye style in `tile_current` with a bottom accent rule and a **`Current`** badge (`colors.catalog_current`) whenever cell width permits, while hovered cells switch to `tile_hover` and boost preview scale slightly.
  - **Primary Left-Click Selection (`0.1.5+`):** Only a primary left-click (`button == 0`) on a cell equips that item; right-clicks and middle-clicks are ignored so you never overwrite an outfit accidentally.
- **Live "Trying On" Stage:** Whenever the window has enough horizontal room (`stageW >= 140 px` beside a `>= 380 px` catalog grid), a 3D Preview Stage sits to the left of the grid. Hovering any catalog tile previews that outfit, skin, hairstyle, or eye texture live on your character with a **Trying on** badge and prettified style name!
- **Footer / Dock Bar:** Holds **Clothing Lock** (when present), `<<` / page counter / `>>` pagination, and **Done** (`Esc`). Whenever the 3D Preview Stage's own **Spin / Follow / Reset** row is visible (`0.1.5+`), MCA's duplicate `-` / `+` / `<` / `>` / follow camera buttons are removed automatically; on narrow windows without a side stage, MCA's preview buttons remain neatly arranged in the footer.

---

## Destiny Narrative & Location Pages

On **Destiny**, switching to the **Location** (`destiny`) or **Your Story** (`story`) pages activates **Narrative Mode**:

![Restyled Destiny Who Are You screen with aligned Feminine, Masculine, and model selectors](/screenshots/docs/mca-gui-plus/destiny-character-creation-screen.webp "Unified Destiny screen styling at character creation.")

- Centers a wide framed `narrative` panel (`330–640 px` wide) backed by a dark `narrative_well` inset for high-contrast reading and selection buttons.
- When horizontal space allows (`stageW >= 110 px`), keeps your **3D Preview Stage** visible alongside the narrative panel with its **Spin / Follow / Reset** controls—rendering your active Villager, Player, or Vanilla skin model accurately.
- When a companion mod registers a `DestinyPageContributor` (`0.1.5+`), additional creation tabs can appear in the Page Dock with optional step-through **Next** → final-step **Accept** navigation and coral attention dots on tabs that still require a selection before starting your journey.
