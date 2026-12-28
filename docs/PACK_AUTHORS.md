# Pack Authors & Theming Guide

This guide covers everything modpack authors, resource-pack artists, and companion-mod developers need to bundle, configure, visually restyle, and extend **MCA GUI+** (`0.1.5`) on **Forge `1.20.1`** and **NeoForge `1.21.1`**.

---

## Modpack & Distribution Notes

- **Client-Only Jar:**
  - **Forge `1.20.1`:** Bundle `mcaguiplus-0.1.5.jar` in client modpack exports alongside **MCA Reborn `7.7.1+`** (`[7.7.1,8)`).
  - **NeoForge `1.21.1`:** Bundle `mcaguiplus-neoforge-0.1.5-1.21.1.jar` in client modpack exports alongside **MCA Reborn `7.8.1+`** (`[7.8.1,8)`).
  - Dedicated server packs do **not** need MCA GUI+ (though both jars isolate all client code safely so accidental server inclusion will not crash).
- **Pre-Seeding Config:** Because MCA GUI+ only has a `CLIENT` config (`config/mcaguiplus-client.toml`), place your customized defaults directly in your pack's `config/` folder—not `defaultconfigs/`.
- **Datapack Status:** MCA GUI+ ships **zero server datapack files**—no recipes, item/block tags, loot tables, advancements, or worldgen JSONs.
- **Resource Pack & KubeJS Overrides:** All visual styling lives in client resources under `assets/mcaguiplus/`. Pack makers can ship overrides in a standard resource pack (`"pack_format": 15` on Minecraft `1.20.1`; `"pack_format": 34` on Minecraft `1.21.1`) or directly inside `kubejs/assets/mcaguiplus/` without duplicating untouched sprites or language keys.

---

## Theme Layering (`assets/mcaguiplus/gui/theme.json`)

On startup and resource reload (`F3+T`), `GuiThemeLoader` reads every `assets/mcaguiplus/gui/theme.json` in the resource stack from **lowest priority** (built-in mod resources) to **highest priority** (resource packs and KubeJS).

Each layer merges selectively onto lower layers:

- Sprites and colors you omit are inherited from lower layers.
- A layer can declare `"conditions"` so it only applies when specific resource packs or mods are active.
- Each layer's sprites inherit that layer's `"texture"` and `"texture_size"` unless overridden per sprite, preventing sprites from accidentally sampling another layer's atlas.

### Top-Level Schema

| Field | Type | Default / Behavior | Description |
|---|---|---|---|
| `conditions` | Object *(optional)* | Applied unconditionally if omitted | Skips the entire layer unless every entry in `packs_enabled` is active and every mod ID in `mods_loaded` is loaded. |
| `texture` | ResourceLocation *(optional)* | None | Default atlas PNG inherited by sprites declared in this layer. |
| `texture_size` | `[width, height]` *(optional)* | `[256, 256]` | Default atlas pixel dimensions for sprites declared in this layer. |
| `sprites` | Object *(optional)* | `{}` | Map of sprite IDs to sprite objects (or `{"remove": true}` to delete an inherited sprite). |
| `colors` | Object *(optional)* | `{}` | Map of color keys to `#RRGGBB`, `#AARRGGBB`, `0xRRGGBB`, or `0xAARRGGBB` hex strings. |
| `text_shadow` | Boolean *(optional)* | `false` in built-in theme | Enables drop shadow on standard panel, dock, and Character Sheet text. |
| `stage_text_shadow` | Boolean *(optional)* | `true` in built-in theme | Enables drop shadow on text and badges drawn over the 3D Preview Stage (and picker `Current` badges). |

### `conditions` Object

| Key | Type | Example | Rule |
|---|---|---|---|
| `packs_enabled` | Array of pack IDs | `["file/Runecraft Textures"]` | Every listed `PackResources.packId()` must be currently enabled. |
| `mods_loaded` | Array of mod IDs | `["townstead"]` | Every listed mod ID must be loaded via Forge / NeoForge `ModList`. |

### Sprite Object Schema

| Field | Type | Default | Description |
|---|---|---|---|
| `uv` | `[u, v, width, height]` | Required | Source rectangle in pixels on the atlas PNG (`width > 0`, `height > 0`). |
| `border` | Integer or `[left, top, right, bottom]` | `0` | Nine-slice corner/edge border width in pixels (`left + right <= width`, `top + bottom <= height`). Corners stay fixed; edges and center stretch (or repeat when `tile: true`). |
| `tile` | Boolean *(optional)* | `false` | Repeats edges and center using `blitRepeating` instead of stretching. |
| `texture` | ResourceLocation *(optional)* | Layer's `texture` | Per-sprite atlas texture override. |
| `texture_size` | `[width, height]` *(optional)* | `[256, 256]` if `texture` set on sprite, else layer's `texture_size` | Per-sprite atlas dimensions. |
| `remove` | Boolean *(optional)* | `false` | Set `{"remove": true}` to remove an inherited sprite from lower layers. |

---

## Built-In Sprites & Alias Chains

Built-in atlas: `mcaguiplus:textures/gui/theme/vanilla.png` (`256×256`, dark pewter/slate panels since `0.1.3`).

| Sprite | Built-In UV | Border | Tile | Purpose |
|---|---|---|---|---|
| `panel` | `[0, 0, 16, 16]` | `3` | `false` | Base window frame (fallback for `header`, `details`, `dock`) |
| `slot` | `[17, 0, 8, 8]` | `1` | `false` | Inset slot frame (Character Sheet icon slot; fallback for `card`, `tile`, `scroll_track`, `swatch`) |
| `stage` | `[26, 0, 16, 64]` | `1` | `false` | Dark 3D Preview Stage backdrop (fallback for `well`) |
| `well` | `[43, 0, 16, 32]` | `1` | `false` | Dark inset backdrop for white MCA/Townstead text (fallback for `editor_well`, `narrative_well`) |
| `field` | `[60, 0, 8, 8]` | `1` | `false` | Picker search input frame (unfocused) |
| `field_focused` | `[69, 0, 8, 8]` | `1` | `false` | Picker search input frame (focused) |
| `card` | `[78, 0, 8, 8]` | `1` | `false` | Character Sheet Trait card frame |
| `divider` | `[87, 0, 8, 2]` | `0` | `true` | Horizontal rule beneath panel and Character Sheet headings |
| `scroll_track` | `[96, 0, 8, 8]` | `1` | `false` | Character Sheet scrollbar track |
| `scroll_thumb` | `[105, 0, 8, 16]` | `2` | `false` | Character Sheet scrollbar thumb |
| `scroll_thumb_hover` | `[114, 0, 8, 16]` | `2` | `false` | Character Sheet scrollbar thumb when hovered or dragged |
| `tile` | `[123, 0, 8, 8]` | `1` | `false` | Page Dock, Rail, and picker catalog entry tile |
| `tile_hover` | `[132, 0, 8, 8]` | `1` | `false` | Hovered Page Dock or picker entry tile |
| `tile_selected` | `[141, 0, 9, 9]` | `3` | `false` | Active selection frame around the current Page Dock/Rail tile |
| `tile_current` | `[151, 0, 9, 9]` | `3` | `false` | Highlight frame around the currently equipped picker entry |
| `badge` | `[161, 0, 8, 8]` | `1` | `false` | Pill backdrop for stage badges (height, age state, Original/Preview/Trying on) |
| `pedestal` | `[170, 0, 48, 10]` | `0` | `false` | Ground shadow ellipse beneath 3D preview entities |
| `meter_fill` | `[219, 0, 8, 4]` | `1` | `false` | Genetics meter fill bar (multiplied by `colors.meter_fill`) |
| `glyph_left` | `[228, 0, 7, 9]` | `0` | `false` | Natural-size left navigation arrow inside `GlyphButton` |
| `glyph_right` | `[236, 0, 7, 9]` | `0` | `false` | Natural-size right navigation arrow inside `GlyphButton` |
| `background` *(optional)* | *(none built-in)* | — | — | When defined by a pack, drawn full-screen instead of Minecraft's default darkened/blurred screen background |

### Sprite Alias Fallbacks

If a higher-priority pack defines only generic sprites (like `panel`, `details`, `slot`, or `well`), `GuiTheme` walks up the alias chain (up to depth 6) automatically:

| Requested Sprite | Fallback Chain |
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

---

## Color Slots (`ThemeColor`)

> [!IMPORTANT]
> Since **`0.1.3`**, the built-in theme uses **dark panels and light lettering** (`#E3DFD4`, `#EDE8DD`, `#BDBAB1`). Resource packs that override only sprites with light textures without setting explicit `"colors"` should verify label contrast and override `"colors"` accordingly.

All 22 color keys supported under `"colors"` in `theme.json`:

| Key | Built-In `theme.json` (`0.1.3+`) | Java Fallback | Used For |
|---|---|---|---|
| `title` | `#E3DFD4` | `#E3DFD4` | Top header bar page title |
| `subtitle` | `#BDBAB1` | `#BDBAB1` | Top header subtitle and Character Sheet summary line |
| `text` | `#E3DFD4` | `#E3DFD4` | Dock tile labels and Personality description text |
| `text_muted` | `#BDBAB1` | `#BDBAB1` | Loading status message and Identity detail lines |
| `heading` | `#EDE8DD` | `#EDE8DD` | Editor panel heading and Character Sheet section headers |
| `sheet_name` | `#EDE8DD` | `#EDE8DD` | Character Sheet header character name |
| `sheet_label` | `#BDBAB1` | `#BDBAB1` | Character Sheet row labels and Genetics gene names |
| `sheet_value` | `#E3DFD4` | `#E3DFD4` | Character Sheet row values |
| `card_title` | `#EDE8DD` | `#EDE8DD` | Trait card titles, Personality name, and Townstead Root name |
| `card_text` | `#D6D2C9` | `#D6D2C9` | Trait card descriptions and Townstead Root backstory |
| `empty_text` | `#BDBAB1` | `#BDBAB1` | Empty picker search result text and `None` / `No traits` placeholders |
| `counter` | `#E3DFD4` | `#E3DFD4` | Bottom dock page counter (`X / N`) |
| `stage_text` | `#E3DFD4` | `#E3DFD4` | Primary text over the dark 3D stage |
| `stage_hint` | `#BDBAB1` | `#BDBAB1` | `"Drag to rotate"`, `"Hover an entry to try it on"`, `"Preview unavailable"`, and player-model hint |
| `badge_text` | `#E3DFD4` | `#E3DFD4` | Default stage badge text (`Original`, `Trying on`) |
| `badge_height` | `#ACBBC7` | `#ACBBC7` | Stage block-height badge text |
| `badge_age` | `#D0B58A` | `#D0B58A` | Stage age-state and `Preview` badge text |
| `field_text` | `#E3DFD4` | `#E3DFD4` | Picker search input text |
| `field_hint` | `#BDBAB1` | `#BDBAB1` | Picker search placeholder (`Search...`) |
| `meter_fill` | `#ACBBC7` | `#ACBBC7` | RGB tint multiplied onto `meter_fill` Genetics bars |
| `catalog_current` | `#C7B58E` | `#C7B58E` | Accent color for the picker `Current` badge and bottom underline on worn entries |
| `destiny_title` | `#E3DFD4` | `#E3DFD4` | Large `"Who are you?"` heading drawn inside Destiny's dark `editor_well` |

---

## Customizing Dock Icons & Page Labels (`pages.json` & Lang)

### Dock Page Icons (`assets/mcaguiplus/gui/pages.json`)
`PageCatalog` merges every `assets/mcaguiplus/gui/pages.json` in the resource stack. Higher-priority packs only need to list page IDs whose icon they want to change:

| Page Key | Built-In Icon | Platform | Covers |
|---|---|---|---|
| `default` | `minecraft:paper` | Both | Fallback for unknown pages (uses `minecraft:paper` if missing or invalid) |
| `general` | `minecraft:name_tag` | Both | General page |
| `body` | `mca:needle_and_thread` | Both | Body page |
| `head` | `mca:comb` | Both | Head page |
| `eyes` | `minecraft:ender_eye` | NeoForge `1.21.1` | MCA `7.8+` Eyes page |
| `eyes_catalog` | `minecraft:ender_eye` | NeoForge `1.21.1` | MCA `7.8+` Choose Eyes gallery page |
| `personality` | `mca:bouquet` | Both | Personality page |
| `traits` | `mca:family_tree` | Both | Traits page |
| `debug` | `minecraft:command_block` | Both | Debug page |
| `presets` | `minecraft:bookshelf` | Both | Presets page |
| `origins` | `minecraft:oak_sapling` | Both | Townstead Roots page |
| `aspects` | `minecraft:amethyst_shard` | Both | Townstead Aspects page |
| `townstead_character` | `minecraft:armor_stand` | Both | Shared fallback icon for Townstead `townstead_char:*` tabs |

**Lookup Order (`PageCatalog.icon`):**
1. Exact page ID (`e.g. "mymod:custom"`).
2. Namespace prefix before `:` (`e.g. "mymod"`).
3. Townstead stable mapping (`"townstead_character"` for `"townstead_char:*"`).
4. `"default"` (and finally `minecraft:paper` if that item is missing or `minecraft:air`).

### Page Titles & Tooltip Descriptions (`lang/en_us.json`)
- **Titles:** `PageCatalog.title(page)` checks `gui.mcaguiplus.page.<id>` first, then MCA's `gui.villager_editor.page.<id>`, then a prettified version of the ID (unless overridden dynamically by an active `DestinyPageContributor` or Townstead `CharacterEditorResolver`).
- **Descriptions:** `PageCatalog.description(page)` checks `gui.mcaguiplus.page.<id>.desc` first, falling back to `gui.mcaguiplus.page.townstead_character.desc` for generated Townstead tabs.

---

## Destiny Contributor Java API (`0.1.5+`)

Companion client mods on either **Forge `1.20.1`** or **NeoForge `1.21.1`** can extend MCA GUI+'s `PlusDestinyScreen` without mixins by implementing `com.otectus.mcaguiplus.client.api.DestinyPageContributor` and registering it on the client via `DestinyPageRegistry.register(contributor)`:

| Type | Package | Responsibility |
|---|---|---|
| `DestinyPageRegistry` | `com.otectus.mcaguiplus.client.api` | Thread-safe client registry (`register`, `unregister`, `activeFor(DestinyScreen)`, `hasAny`). Exceptions in `isActive` are logged once and skipped safely. |
| `DestinyPageContributor` | `com.otectus.mcaguiplus.client.api` | Extension interface for adding/reordering Destiny pages (`transformPages`, `initialPage`, `handlesPage`), rendering custom center wells (`buildPage`, `renderPage`, `renderPageOverlay`) and custom right sheets (`renderCustomSheet`), folding rows into the native Character Sheet's **Identity** section (`sheetIdentitySummary` → `SheetSummaryEntry`), overriding 3D stage rendering/badges (`customizePreview` → `DestinyPreviewSpec`), and gating progression (`useNextUntilFinalPage`, `evaluateAccept` → `AcceptState`, `attentionPages`, `interceptAccept`). |
| `DestinyContext` | `com.otectus.mcaguiplus.client.api` | Live screen handle exposing `screen()`, `playerUuid()`, `villager()`, `visualization()`, `villagerData()`, `orderedPages()`, `layout()`, `editorContentRect()`, `stageRect()`, `sheetRect()`, `theme()`, `openPage(id)`, `rebuildCurrentPage()`, `noteEdit()`, `resetPreviewCamera()`, `addPageWidget(...)`, `refreshAcceptState()`, `syncVillagerData()`, and `enterNativeDestinyStep()`. |

When no contributor is registered—or `isActive(screen)` returns `false`—MCA GUI+ runs its standalone Destiny flow unchanged.

---

## Stoneborn & Atlas Generator (`tools/generate_gui_theme.py`)

The source repository includes a reproducible Python 3 + Pillow (`PIL`) generator (`tools/generate_gui_theme.py`) that paints a `256×256` atlas PNG and writes synchronized `uv` coordinates into `theme.json`:

```bash
# Regenerate the built-in vanilla theme + atlas under src/main/resources/assets/mcaguiplus/
python3 tools/generate_gui_theme.py vanilla src/main/resources

# Generate a conditional Stoneborn override (active only when "Runecraft Textures" is enabled)
python3 tools/generate_gui_theme.py stoneborn path/to/modpack/kubejs
```

When run with `stoneborn`, it generates `assets/mcaguiplus/textures/gui/theme/stoneborn.png` and `assets/mcaguiplus/gui/theme.json` gated by `"conditions": { "packs_enabled": ["file/Runecraft Textures"] }`, with gilded dark stone frames, `text_shadow: true`, and warm gold/parchment colors immune to Runecraft Textures' neutral-grey ink shader.

---

## Copy-Pasteable Templates

### 1. Resource Pack `pack.mcmeta` (`1.20.1` & `1.21.1`)

**Minecraft `1.20.1` (Forge):**
```json
{
  "pack": {
    "pack_format": 15,
    "description": "Custom MCA GUI+ theme and page icons (1.20.1)"
  }
}
```

**Minecraft `1.21.1` (NeoForge):**
```json
{
  "pack": {
    "pack_format": 34,
    "supported_formats": {
      "min_inclusive": 34,
      "max_inclusive": 48
    },
    "description": "Custom MCA GUI+ theme and page icons (1.21.1)"
  }
}
```

### 2. Conditional Stoneborn-Style `assets/mcaguiplus/gui/theme.json`

Use this pattern in a modpack's `kubejs/assets/mcaguiplus/gui/theme.json` or a resource pack to activate a custom atlas and shader-safe palette only when **Runecraft Textures** is active:

```json
{
  "conditions": {
    "packs_enabled": ["file/Runecraft Textures"]
  },
  "texture": "mcaguiplus:textures/gui/theme/stoneborn.png",
  "texture_size": [256, 256],
  "sprites": {
    "panel": { "uv": [0, 0, 32, 32], "border": 8 },
    "slot": { "uv": [33, 0, 8, 8], "border": 1 },
    "stage": { "uv": [42, 0, 32, 64], "border": 7 },
    "well": { "uv": [75, 0, 16, 32], "border": 2 },
    "field": { "uv": [92, 0, 8, 8], "border": 1 },
    "field_focused": { "uv": [101, 0, 8, 8], "border": 1 },
    "card": { "uv": [110, 0, 16, 16], "border": 3 },
    "divider": { "uv": [127, 0, 8, 2], "border": 0, "tile": true },
    "scroll_track": { "uv": [136, 0, 8, 8], "border": 1 },
    "scroll_thumb": { "uv": [145, 0, 8, 16], "border": 2 },
    "scroll_thumb_hover": { "uv": [154, 0, 8, 16], "border": 2 },
    "tile": { "uv": [163, 0, 8, 8], "border": 1 },
    "tile_hover": { "uv": [172, 0, 8, 8], "border": 1 },
    "tile_selected": { "uv": [181, 0, 9, 9], "border": 3 },
    "tile_current": { "uv": [191, 0, 9, 9], "border": 3 },
    "badge": { "uv": [201, 0, 8, 8], "border": 1 },
    "pedestal": { "uv": [0, 65, 48, 10], "border": 0 },
    "meter_fill": { "uv": [49, 65, 8, 4], "border": 1 },
    "glyph_left": { "uv": [58, 65, 7, 9], "border": 0 },
    "glyph_right": { "uv": [66, 65, 7, 9], "border": 0 }
  },
  "colors": {
    "title": "#F2D27A",
    "subtitle": "#B8AC94",
    "text": "#EAE2D0",
    "text_muted": "#B8AC94",
    "heading": "#E0B230",
    "sheet_name": "#F4E7C4",
    "sheet_label": "#B8AC94",
    "sheet_value": "#EAE2D0",
    "card_title": "#F4E7C4",
    "card_text": "#D8CFBC",
    "empty_text": "#B8AC94",
    "counter": "#EAE2D0",
    "stage_text": "#EAE2D0",
    "stage_hint": "#B8AC94",
    "badge_text": "#F4E7C4",
    "badge_height": "#F2D27A",
    "badge_age": "#C9E8B0",
    "field_text": "#EAE2D0",
    "field_hint": "#8E846F",
    "meter_fill": "#E0B230",
    "catalog_current": "#E0B230",
    "destiny_title": "#F2D27A"
  },
  "text_shadow": true,
  "stage_text_shadow": true
}
```

### 3. Minimal Partial Override (`assets/mcaguiplus/gui/theme.json`)

Override only the sprites and colors you want to tweak—everything else stays inherited from lower layers:

```json
{
  "texture": "mypack:textures/gui/mcaguiplus_custom.png",
  "texture_size": [256, 256],
  "sprites": {
    "panel": { "uv": [0, 0, 24, 24], "border": [6, 6, 6, 6] },
    "tile_current": { "uv": [25, 0, 9, 9], "border": 3 }
  },
  "colors": {
    "meter_fill": "#48C9B0",
    "catalog_current": "#52BE80"
  }
}
```

### 4. Custom Dock Icons (`assets/mcaguiplus/gui/pages.json`)

```json
{
  "pages": {
    "general": { "icon": "minecraft:writable_book" },
    "eyes": { "icon": "minecraft:spyglass" },
    "presets": { "icon": "minecraft:lectern" },
    "origins": { "icon": "minecraft:cherry_sapling" },
    "townstead_character": { "icon": "minecraft:player_head" }
  }
}
```

### 5. Language String Overrides (`assets/mcaguiplus/lang/en_us.json`)

```json
{
  "gui.mcaguiplus.page.general.desc": "Name, gender, voice, age and family.",
  "gui.mcaguiplus.page.body.desc": "Skin, proportions, clothes, hair and eyes.",
  "gui.mcaguiplus.page.head.desc": "Hair, eyes and face.",
  "gui.mcaguiplus.page.personality.desc": "How this villager talks and reacts.",
  "gui.mcaguiplus.page.traits.desc": "Inherited traits such as left-handedness or heterochromia.",
  "gui.mcaguiplus.page.debug.desc": "Profession, infection, hearts and mood.",
  "gui.mcaguiplus.page.origins.desc": "Townstead Roots: this character's people.",
  "gui.mcaguiplus.page.aspects.desc": "Townstead Aspects.",
  "gui.mcaguiplus.page.townstead_character.desc": "Townstead features inherited from this character's Root.",
  "gui.mcaguiplus.catalog.current": "Current",
  "gui.mcaguiplus.preview.unavailable": "Preview unavailable",
  "gui.mcaguiplus.preview.hover_hint": "Hover an entry to try it on",
  "gui.mcaguiplus.preview.trying": "Trying on",
  "gui.mcaguiplus.sheet.casual": "Casual"
}
```

### 6. Pre-Seeded Modpack Client Config (`config/mcaguiplus-client.toml`)

```toml
[screens]
	enableEditor = true
	enableLimitedEditor = true
	enableDestiny = true
	enableCombAndNeedle = true

[layout]
	showCharacterSheet = true
	autoRotatePreview = false
	followMouseByDefault = true
```

---

## World Upgrades & Safe Removal

- **Adding Mid-Save:** Completely safe on both Forge `1.20.1` and NeoForge `1.21.1`. MCA GUI+ alters only client-side GUI rendering and layout.
- **Removing Mid-Save:** Completely safe. Because MCA GUI+ adds zero blocks, items, entities, recipes, or world NBT tags, removing the jar restores MCA Reborn's native screens immediately with zero world corruption. (You may optionally delete `config/mcaguiplus-client.toml`.)
