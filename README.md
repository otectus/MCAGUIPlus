# MCA GUI+

Client-side overhaul of the **MCA Reborn** villager and character editor screens for **Minecraft 1.20.1 (Forge)** and **Minecraft 1.21.1 (NeoForge)**, built in the layout and visual language of **[Origins GUI+](https://github.com/otectus/OriginsGUIPlus)**.

MCA GUI+ is purely client-side (`displayTest="IGNORE_ALL_VERSION"` on Forge 1.20.1, `@Mod(..., dist = Dist.CLIENT)` isolation on NeoForge 1.21.1, and `side="CLIENT"` dependencies on both), leaves MCA Reborn and its add-ons in charge of every page, control, and server packet, and works on any compatible Forge 1.20.1 or NeoForge 1.21.1 MCA server without needing to be installed server-side.

## Supported Platforms (`0.1.5`)

| Platform | Minecraft | Loader | Java | Required MCA Reborn | Release Artifact |
|---|---|---|---|---|---|
| **Forge 1.20.1** (root) | `1.20.1` (`[1.20.1,1.21)`) | Forge `47+` (`[47,)`, built on `47.4.23`) | Java `17` | `7.7.1+` (`[7.7.1,8)`, built on `7.7.6+1.20.1`) | `mcaguiplus-0.1.5.jar` |
| **NeoForge 1.21.1** (`neoforge-1.21.1/`) | `1.21.1` (`[1.21.1,1.22)`) | NeoForge `21.1.x` (`[21.1,21.2)`, built on `21.1.250`) | Java `21` | `7.8.1+` (`[7.8.1,8)`, built on `7.8.5+1.21.1`) | `mcaguiplus-neoforge-0.1.5-1.21.1.jar` |

## Screenshots

### Built-In Theme

**Character Editor — Three-zone layout (3D preview stage, framed editor column, live Character Sheet, and bottom page dock):**
![Character Editor](screenshots/01-villager-editor-character.png)

**Comb (Hairstyle Picker) — Responsive tiled grid with active selection frame, header search/gender/Advanced Hair controls, and side-by-side 3D stage:**
![Hairstyle Picker via Comb](screenshots/02-hairstyle-picker-comb.png)

**Needle & Thread (Clothing Picker) — Non-overlapping outfit catalog with live hover try-on:**
![Clothing Picker via Needle & Thread](screenshots/03-clothing-picker-needle.png)

**Destiny — Fresh-world character creation with MCA banner and live Character Sheet:**
![Destiny Character Creation](screenshots/04-destiny-creation.png)

**Destiny Starting Locations — Wide narrative layout paired with the 3D preview stage:**
![Destiny Starting Locations](screenshots/05-destiny-locations.png)

### Custom Resource-Pack Theme (Stoneborn + Townstead)

**Villager Editor (Stoneborn + Townstead) — Custom Stoneborn atlas/colours, Townstead surname/age/birthday rows, UUID badge, and live Root metadata in the Character Sheet:**
![Stoneborn Villager Editor](screenshots/06-stoneborn-villager-editor.png)

**Townstead Roots Page (Stoneborn) — Full-height Roots & Genes view inside the framed editor panel:**
![Stoneborn Townstead Roots](screenshots/07-stoneborn-townstead-roots.png)

**Clothing Picker (Stoneborn) — Restyled picker tiles, search bar, and preview stage:**
![Stoneborn Clothing Picker](screenshots/08-stoneborn-clothing-picker.png)

## Covered Screens

MCA GUI+ replaces MCA's exact screen classes when opened (`EventPriority.LOW`, so mods that defer or replace screens first—such as RunecraftCore—keep priority):

- **Villager & Self Editor** (`VillagerEditorScreen`) — `/mca editor`, Villager Editor item, and full character customization
- **Limited Player Editor** (`LimitedVillagerEditorScreen`) — name and model selection
- **Destiny Screen** (`DestinyScreen`) — fresh-world character creation, story, and starting location
- **Comb** (`CombScreen`) — direct hairstyle picker
- **Needle & Thread** (`NeedleScreen`) — direct clothing picker

Third-party subclasses of MCA's screens are left untouched, and if a required reflection hook is missing, MCA's original screen stays active.

## Layout & Features

- **Top Header Bar:** Displays the bold page title and contextual subtitle (villager name, `Your Character`, `Create your character`, `Comb`, or `Needle & Thread`), plus MCA's banner on Destiny's non-picker pages when space allows. On picker pages, the header right-aligns the search field, gender filter buttons (Masculine/Feminine on 1.20.1; multi-button gender filter bar on 1.21.1 MCA 7.8.5), and the Library or Advanced Hair button.
- **Interactive 3D Preview Stage (Left Column):**
  - Renders the edited villager (or the player when MCA's non-villager player model is active, including on Destiny narrative pages) through Minecraft's entity renderer (`InventoryScreen.renderEntityInInventory`), so MCA bodies, clothing, layered hair, and Townstead race attachments appear as they do in-world.
  - Supports 360° click-and-drag rotation, scroll-wheel zoom (`0.6x`–`2.2x`), **Spin** (idle auto-rotation; pauses for 4 seconds and smoothly turns back to face the camera whenever you edit), **Follow** (cursor head-tracking), and **Reset** camera.
  - Shows a block-height badge and villager age-state badge, wrapped multi-line stage hints, proportional framing for extreme tiny/tall silhouettes, a side-by-side **Original** vs. **Preview** comparison on the **Presets** page, and a live **Trying on** hover preview on picker pages.
  - Isolates transient entity rendering errors per view with a `"Preview unavailable"` indicator and automatic recovery on page switch, hover selection change, camera reset, or screen reopen (only structural `LinkageError` mismatches latch for the session).
- **Framed Editor Panel (Centre Column):**
  - Wraps MCA's fixed 175 px control column in a themed dark `editor_well` so white text drawn by MCA and add-ons remains legible across themes.
  - Displays the active page's icon, heading, and divider when vertical space allows, anchors Presets / Export Skin / Done cleanly in the footer row, and relocates stray preview-column widgets (such as Townstead's UUID line) into the stage.
- **Live Character Sheet (Right Column):**
  - Optional scrollable summary panel (`showCharacterSheet`, shown automatically when the window is wide enough) that updates live with every edit.
  - Displays a header (spawn egg or player head icon, name, age/gender/profession summary), optional Destiny contributor **Identity** rows, **Root** metadata when Townstead is present (Root name, species, ancestry, lineage, and wrapped backstory with a full-text hover tooltip), **Personality** (villagers), **Traits** as cards with hover tooltips, **Appearance** (model, arm style and eye texture on NeoForge 1.21.1, skin, clothes with jobless outfits shown as Casual, hair, and colour swatches for skin, hair, and eyes—including separate right/left eye swatches for heterochromia—with `#RRGGBB` tooltips), **Relations** (Father, Mother, Spouse, Hearts with you, and Mood for villagers), and 10 **Genetics** meters (`Size`, `Width`, `Breast`, `Melanin`, `Hemoglobin`, `Eumelanin`, `Pheomelanin`, `Eye Brightness`, `Voice`, `Voice Tone`) with percentage tooltips.
- **Page Dock & Compact Rail:**
  - Shows every page tile along a bottom horizontal dock (icon + label when wide, icon-only when narrow), framed when selected, with page title and description tooltips, side `<` / `>` navigation arrows on windows `>= 640px` wide, and a `current / total` counter.
  - Windows shorter than `340px` GUI height automatically move page tiles into a left vertical icon rail (and move picker controls into a footer bar) so MCA's control column always fits cleanly.
- **Responsive Tiled Pickers:**
  - Clothing, Skin, Hair, Layered Hair (`hair_*`), and (on NeoForge 1.21.1) **Eyes** (`eyes_catalog`) pickers arrange entries into non-overlapping responsive cells down to `320×240` (classic 8+9 / 6-wide layered rows, plus dynamic gallery capacities on MCA 7.8.5), highlighting hovered entries, marking the currently equipped entry with `tile_current`, an accent underline, and a **Current** badge, restricting selection to primary left-click, removing duplicate MCA camera buttons when the 3D stage controls are active, and exiting cleanly on `Esc` via Done.
- **Destiny Narrative Layout & Contributor API (`0.1.5+`):**
  - Renders Destiny's starting-location (`destiny`) and story (`story`) pages in a wide framed narrative panel (`narrative` + `narrative_well`), paired with the 3D preview stage when horizontal space allows.
  - Exposes a client-only Destiny contributor API (`com.otectus.mcaguiplus.client.api.DestinyPageRegistry`, `DestinyPageContributor`, `DestinyContext`) allowing companion mods to register custom Destiny tabs, custom right-hand sheets, Character Sheet **Identity** summaries, 3D stage preview overrides, dock attention markers, and a step-through `Next` → final-step `Accept` gate.
- **Resource-Pack & KubeJS Themeable:**
  - Ships a dark-panel, light-lettering built-in theme (`0.1.3+`, `assets/mcaguiplus/gui/theme.json` + `vanilla.png`) and shares the same nine-slice sprite format as **Origins GUI+**, allowing one art pack to style both mods. See [Pack Authors & Theming](docs/PACK_AUTHORS.md).

## Controls

| Input | Action |
|---|---|
| Left-click & drag on 3D preview | Rotate preview 360° |
| Mouse wheel over 3D preview | Zoom preview (`0.6x`–`2.2x`) |
| Primary left-click on picker tile | Equip hovered outfit, hairstyle, skin, or eye style |
| `A` / `D` or `Left` / `Right` (not typing, non-picker pages) | Rotate preview |
| `R` (cursor over preview, not typing, non-picker pages) | Reset camera rotation and zoom |
| `Page Up` / `Page Down` (not typing, main pages with navigation) | Previous / Next editor page |
| `Ctrl+F`, or `/` (not typing, picker pages) | Focus picker search box |
| `Esc` (picker pages) | Activate Done and exit picker |
| Mouse wheel / drag scrollbar on Character Sheet | Scroll Character Sheet |

## Compatibility & Optional Integrations

- **Preserves MCA & Add-On Logic:** Every MCA GUI+ screen subclasses the corresponding MCA screen (`PlusVillagerEditorScreen`, `PlusLimitedEditorScreen`, `PlusDestinyScreen`, `PlusCombScreen`, `PlusNeedleScreen`) and delegates page building through `EditorSkin` using a virtual screen frame. MCA and third-party mixins still build every widget and keep full ownership of filtering, paging, appearance changes, and server synchronization.
- **Townstead (optional, zero hard dependencies):**
  - Guarded reflection (`TownsteadCompat`) honours Townstead's `EditorPreviewFocus` body-part camera zoom when adjusting gene sliders, reads live Root metadata (`RootClientStore` / `RootCatalogClient`) for the Character Sheet, suspends/restores `InvisFade` during paused previews, and maps generated `townstead_char:*` tabs to the `townstead_character` dock entry with live Root-configured tab titles (`CharacterEditorResolver`).
  - Plugin-gated optional `@Pseudo` mixins (`TownsteadMixinPlugin`: `RootPickerMixin`, `AspectPageMixin`, `ControlColumnMixin`) allow Townstead's Roots, Aspects, and Character gene control columns to expand to the full available height of the MCA GUI+ editor panel and are skipped cleanly whenever Townstead is not installed.
- **Origins GUI+ & Runecraft Textures (Stoneborn):** Shares the nine-slice `theme.json` schema and sprite generator (`tools/generate_gui_theme.py`), including a conditional `stoneborn` preset for packs using the Runecraft Textures resource pack.

## Configuration

Client config file: `config/mcaguiplus-client.toml` (identical on Forge 1.20.1 and NeoForge 1.21.1)

| Section | Option | Default | Description |
|---|---|---|---|
| `[screens]` | `enableEditor` | `true` | Replace MCA's villager editor (`/mca editor`, Villager Editor item) with MCA GUI+. |
| `[screens]` | `enableLimitedEditor` | `true` | Replace MCA's limited player editor (name and model only) with MCA GUI+. |
| `[screens]` | `enableDestiny` | `true` | Replace MCA's Destiny screen with MCA GUI+. |
| `[screens]` | `enableCombAndNeedle` | `true` | Replace the Comb and Needle & Thread pickers with MCA GUI+. |
| `[layout]` | `showCharacterSheet` | `true` | Show the live Character Sheet beside the editor when the window is wide enough. |
| `[layout]` | `autoRotatePreview` | `true` | Slowly turn the 3D preview while idle (the **Spin** button toggles it per screen). |
| `[layout]` | `followMouseByDefault` | `true` | Let the preview's head follow the cursor (the **Follow** button toggles it per screen). |

## Theming & Page Icons

Every panel, well, card, tile, scrollbar, text field, badge, pedestal, meter, and colour slot is defined in `assets/mcaguiplus/gui/theme.json`, and dock page item icons are defined in `assets/mcaguiplus/gui/pages.json`. Resource packs (`pack_format: 15` on 1.20.1, `pack_format: 34` on 1.21.1) and KubeJS (`kubejs/assets/mcaguiplus/...`) can override individual sprites, colours, or page icons without duplicating unchanged assets, and `tools/generate_gui_theme.py` can regenerate both the default `vanilla` atlas and the conditional `stoneborn` pack override.

See [docs/PACK_AUTHORS.md](docs/PACK_AUTHORS.md) for the up-to-date `0.1.5` sprite, alias, dark-theme colour table, condition, page-icon, and Destiny contributor API reference.

## Documentation

Full player and modpack guides live in the [documentation hub](docs/README.md) (start with [Getting Started](docs/GETTING_STARTED.md)):

- [Getting Started](docs/GETTING_STARTED.md) — Forge 1.20.1 & NeoForge 1.21.1 requirements, covered MCA screens, controls, and first 10 minutes
- [Editor, Pickers, & Character Sheet](docs/EDITOR_AND_PICKERS.md) — 3D preview stage, dark editor well, live Character Sheet, page dock/rail, tiled pickers (including 1.21.1 eyes), and Destiny narrative layout
- [Configuration](docs/CONFIGURATION.md) — complete `config/mcaguiplus-client.toml` reference and zero-commands note
- [Compatibility & Integrations](docs/COMPATIBILITY.md) — multiplayer safety, MCA `7.7.1+` / `7.8.1+` isolation, Destiny contributor API, Townstead integration, Origins GUI+ parity, and Stoneborn (`Runecraft Textures`) support
- [Pack Authors & Theming](docs/PACK_AUTHORS.md) — `theme.json` layering, all 20 sprites, 22 dark-theme color slots, `pages.json` icons, `generate_gui_theme.py`, Destiny contributor API, and copy-pasteable JSON/TOML templates
- [FAQ & Troubleshooting](docs/FAQ.md) — screen scope, platform requirements, responsive layout scaling, transient preview recovery, resource pack reload checks, and bug reports

## Requirements & Building

- **Forge 1.20.1 (root directory):**
  - Requires Java `17`, Minecraft `1.20.1`, Forge `47+` (`47.4.23`), and **MCA Reborn `7.7.1+`** (`[7.7.1,8)`, compiled against `7.7.6+1.20.1` via `Dependencies/minecraft-comes-alive-7.7.6+1.20.1-universal.jar` or Modrinth Maven fallback).
  - Run `./gradlew test build` to produce and verify `build/libs/mcaguiplus-0.1.5.jar`.
- **NeoForge 1.21.1 (`neoforge-1.21.1/`):**
  - Requires Java `21`, Minecraft `1.21.1`, NeoForge `21.1.x` (`21.1.250`), and **MCA Reborn `7.8.1+`** (`[7.8.1,8)`, compiled against `7.8.5+1.21.1` via `neoforge-1.21.1/Dependencies/mca-neoforge-7.8.5+1.21.1.jar` or Conczin Maven fallback).
  - Run `./gradlew test build` inside `neoforge-1.21.1/` to produce and verify `neoforge-1.21.1/build/libs/mcaguiplus-neoforge-0.1.5+1.21.1.jar`.
- **Developer Notes:**
  - The five Forge screen adapter classes can be regenerated from `tools/gen_screens.py`.
  - On Forge 1.20.1, because MCA's Forge mixins carry hard-coded SRG names without a refmap, MCA cannot load in a ForgeGradle dev client. Building the root project with `-PwithDevCapture` packages the verification-only `src/devclient` tour (`DevCaptureHook`) into a `devcapture`-classified jar for automated screenshots in a production client; this test jar is never shipped.

## License

See [LICENSE](LICENSE) (GNU General Public License v3.0; note `gradle.properties` metadata currently specifies `MIT`).
