# Theming & Customization Reference

MCA GUI+ is styled entirely from resource-pack JSON definitions and sprite atlases, using the same nine-slice `theme.json` format as **Origins GUI+**. Resource packs and KubeJS (`kubejs/assets/mcaguiplus/...`) only need to list the sprites, colours, or page icons they want to override.

## How Theme Layering Works

On resource reload, `GuiThemeLoader` reads every `assets/mcaguiplus/gui/theme.json` in the resource stack from lowest priority (built-in mod assets) to highest priority (resource packs and KubeJS):

```json
{
  "conditions": {
    "packs_enabled": ["file/Runecraft Textures"],
    "mods_loaded": ["townstead"]
  },
  "texture": "mypack:textures/gui/mcaguiplus_atlas.png",
  "texture_size": [256, 256],
  "sprites": {
    "panel": { "uv": [0, 0, 16, 16], "border": 4 },
    "divider": { "uv": [87, 0, 8, 2], "border": 0, "tile": true }
  },
  "colors": {
    "title": "#F2D27A",
    "text": "#EAE2D0"
  },
  "text_shadow": true,
  "stage_text_shadow": true
}
```

### Top-Level Fields

| Field | Type | Description |
|---|---|---|
| `conditions` | Object *(optional)* | Skips the layer unless every pack ID in `packs_enabled` is active and every mod ID in `mods_loaded` is loaded. |
| `texture` | ResourceLocation *(optional)* | Default atlas texture inherited by all sprites declared in this `theme.json` layer. |
| `texture_size` | `[width, height]` *(optional)* | Default atlas dimensions in pixels (defaults to `[256, 256]`). |
| `sprites` | Object *(optional)* | Map of sprite names to sprite definitions (or `{"remove": true}` to delete an inherited sprite). |
| `colors` | Object *(optional)* | Map of `ThemeColor` keys to `#RRGGBB`, `#AARRGGBB`, or `0x...` hex values. |
| `text_shadow` | Boolean *(optional)* | Whether standard UI text renders with a drop shadow (`false` in built-in vanilla theme). |
| `stage_text_shadow` | Boolean *(optional)* | Whether text drawn on the 3D preview stage renders with a drop shadow (`true` in built-in vanilla theme). |

### Sprite Object Schema

| Field | Type | Description |
|---|---|---|
| `uv` | `[u, v, width, height]` | Source rectangle in pixels on the atlas texture. |
| `border` | Integer or `[left, top, right, bottom]` | Nine-slice corner/edge border widths in pixels (defaults to `0`). Corners keep their size; edges and centre stretch, or repeat when `tile` is `true`. |
| `tile` | Boolean *(optional)* | When `true`, repeats edges and centre instead of stretching (default `false`). |
| `texture` | ResourceLocation *(optional)* | Per-sprite texture override (if set without `texture_size`, `texture_size` defaults to `[256, 256]`). |
| `texture_size` | `[width, height]` *(optional)* | Per-sprite atlas dimensions. |
| `remove` | Boolean *(optional)* | Set `{"remove": true}` to remove an inherited sprite from lower-priority layers. |

## Built-In Sprites & Alias Chain

If a pack omits a specific sprite, `GuiTheme` walks up the alias chain (up to depth 6) until it finds a defined sprite.

### Built-In Sprites (`assets/mcaguiplus/gui/theme.json`)

| Sprite | Built-In UV | Border | Purpose |
|---|---|---|---|
| `panel` | `[0, 0, 16, 16]` | `4` | Base window frame (fallback for `header`, `details`, `dock`) |
| `slot` | `[17, 0, 8, 8]` | `1` | Inset slot frame (Character Sheet header icon, fallback for `card`, `tile`, `scroll_track`, `swatch`) |
| `stage` | `[26, 0, 16, 64]` | `1` | Dark 3D preview stage backdrop (fallback for `well`) |
| `well` | `[43, 0, 16, 32]` | `1` | Dark inset well for white text (fallback for `editor_well`, `narrative_well`) |
| `field` | `[60, 0, 8, 8]` | `1` | Picker search box frame (unfocused) |
| `field_focused` | `[69, 0, 8, 8]` | `1` | Picker search box frame (focused) |
| `card` | `[78, 0, 8, 8]` | `1` | Character Sheet trait card |
| `divider` | `[87, 0, 8, 2]` | `0` (`tile: true`) | Horizontal rule beneath panel and section headings |
| `scroll_track` | `[96, 0, 8, 8]` | `1` | Character Sheet scrollbar track |
| `scroll_thumb` | `[105, 0, 8, 16]` | `2` | Character Sheet scrollbar thumb |
| `scroll_thumb_hover` | `[114, 0, 8, 16]` | `2` | Character Sheet scrollbar thumb when hovered or dragged |
| `tile` | `[123, 0, 8, 8]` | `1` | Dock page tile and picker entry tile (default) |
| `tile_hover` | `[132, 0, 8, 8]` | `1` | Dock page tile and picker entry tile (hovered) |
| `tile_selected` | `[141, 0, 9, 9]` | `3` | Selection border around the active dock page tile |
| `tile_current` | `[151, 0, 9, 9]` | `3` | Highlight border around the currently worn picker entry |
| `badge` | `[161, 0, 8, 8]` | `1` | Pill frame for stage badges (height, age state, preset labels) |
| `pedestal` | `[170, 0, 48, 10]` | `0` | Ground shadow/pedestal beneath the 3D preview figure |
| `meter_fill` | `[219, 0, 8, 4]` | `1` | Genetics meter fill bar (tinted by `colors.meter_fill`) |
| `glyph_left` | `[228, 0, 7, 9]` | `0` | Natural-size left navigation arrow glyph |
| `glyph_right` | `[236, 0, 7, 9]` | `0` | Natural-size right navigation arrow glyph |
| `background` *(optional)* | — | — | When defined, drawn full-screen instead of Minecraft's default screen background |

### Sprite Alias Fallbacks

| Requested Sprite | Alias Chain |
|---|---|
| `header`, `details`, `dock` | → `panel` |
| `editor`, `sheet`, `catalog`, `narrative` | → `details` → `panel` |
| `rail` | → `dock` → `panel` |
| `editor_well`, `narrative_well` | → `well` → `stage` |
| `card`, `tile`, `scroll_track`, `swatch` | → `slot` |
| `tile_hover` | → `tile` → `slot` |
| `tile_current` | → `tile_selected` |
| `scroll_thumb_hover` | → `scroll_thumb` |
| `field_focused` | → `field` |
| `meter_track` | → `scroll_track` → `slot` |

## Colour Slots

All 22 colour keys defined in `ThemeColor`:

| Key | Built-In `theme.json` Default | Used For |
|---|---|---|
| `title` | `#404040` | Header bar page title |
| `subtitle` | `#6B6B6B` | Header subtitle and Character Sheet summary line |
| `text` | `#404040` | General body text and dock tile labels |
| `text_muted` | `#6B6B6B` | Muted messages (e.g., loading text) |
| `heading` | `#2B2B2B` | Editor panel title and Character Sheet section headings |
| `sheet_name` | `#2B2B2B` | Character Sheet header character name |
| `sheet_label` | `#6B6B6B` | Character Sheet row and gene meter labels |
| `sheet_value` | `#404040` | Character Sheet row values |
| `card_title` | `#2B2B2B` | Character Sheet trait card and Root titles |
| `card_text` | `#4A4A4A` | Character Sheet trait card and Root backstory text |
| `empty_text` | `#6B6B6B` | Empty picker search message and `None` placeholders |
| `counter` | `#404040` | Dock page counter (`X / N`) |
| `stage_text` | `#E0E0E0` | Primary text drawn on the dark 3D stage |
| `stage_hint` | `#A0A0A0` | Stage drag/hover hint lines |
| `badge_text` | `#FFFFFF` | Default stage badge text (`Original`) |
| `badge_height` | `#AED4FF` | Stage height badge text |
| `badge_age` | `#FFE08A` | Stage age-state and `Preview` badge text |
| `field_text` | `#E0E0E0` | Picker search box text |
| `field_hint` | `#707070` | Picker search box placeholder (`Search...`) |
| `meter_fill` | `#5DA0E0` | Tint applied to `meter_fill` on Genetics bars |
| `catalog_current` | `#FFD84A` | Accent colour reserved for current catalog entry labels |
| `destiny_title` | `#E0E0E0` | Destiny "Who are you?" heading inside the dark `editor_well` *(Java fallback `#404040`)* |

## Customizing Page Icons & Labels

`PageCatalog` merges every `assets/mcaguiplus/gui/pages.json` in the resource stack (higher-priority packs override individual page entries):

```json
{
  "pages": {
    "default": { "icon": "minecraft:paper" },
    "general": { "icon": "minecraft:name_tag" },
    "body": { "icon": "mca:needle_and_thread" },
    "head": { "icon": "mca:comb" },
    "personality": { "icon": "mca:bouquet" },
    "traits": { "icon": "mca:family_tree" },
    "debug": { "icon": "minecraft:command_block" },
    "presets": { "icon": "minecraft:bookshelf" },
    "origins": { "icon": "minecraft:oak_sapling" },
    "aspects": { "icon": "minecraft:amethyst_shard" },
    "townstead_character": { "icon": "minecraft:armor_stand" }
  }
}
```

- For namespaced page IDs (e.g. `mymod:custom`), `PageCatalog` checks the full ID, then the namespace prefix before `:`, then Townstead's shared `townstead_character` mapping for `townstead_char:*` tabs, and finally `"default"`.
- Page titles check `gui.mcaguiplus.page.<id>` first, falling back to MCA's `gui.villager_editor.page.<id>` or a prettified ID. Tooltip descriptions read `gui.mcaguiplus.page.<id>.desc` (falling back to `townstead_character` for generated Townstead tabs).

## Theme Atlas Generator (`tools/generate_gui_theme.py`)

Requires Python 3 and Pillow (`PIL`):

```bash
# Regenerate built-in vanilla theme + atlas under src/main/resources/assets/mcaguiplus/
python3 tools/generate_gui_theme.py vanilla src/main/resources

# Generate a conditional Stoneborn override (active only when "Runecraft Textures" is enabled)
python3 tools/generate_gui_theme.py stoneborn path/to/modpack/kubejs
```

Running the generator paints the `256×256` atlas PNG and writes the matching `theme.json` with synchronized UVs in one step.
