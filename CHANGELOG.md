# Changelog

## [0.1.3] - 2026-12-15

- The built-in theme now uses dark panels and light lettering. Packs that replace only sprites should check text contrast and update their palette if needed.

- **Fixed:** the three mixins that let Townstead's Roots, Aspects, and Character pages use the full panel height (`RootPickerMixin`, `AspectPageMixin`, `ControlColumnMixin`) are now optional. A Townstead update that reshapes those pages costs the extra height instead of stopping the game.

## [0.1.2] - 2026-12-05

- **Fixed:** Cleared and restored `entity.isInvisible()` and Townstead's cached `InvisFade` state around `EditorPreview.drawFigure(...)` so **Player** and **Vanilla** model previews in MCA Destiny (where MCA applies Invisibility while character creation is open) and in `/mca editor` render visibly instead of fading to 0% opacity with only held items showing.

## [0.1.1] - 2026-12-04

- **Fixed:** Cleared and restored `hurtTime` and `deathTime` while rendering the 3D stage figure in `EditorPreview` so paused editor and Destiny screens never show the player or villager frozen with a red damage-flash overlay (for example, when a race or Townstead Root lowers max health on the same tick Destiny opens).

## [0.1.0] - 2026-12-04 - First release

- **Five-screen MCA Reborn editor overhaul:**
  - Replaced MCA's exact editor classes via `ScreenEvent.Opening` at `EventPriority.LOW` (`PlusVillagerEditorScreen`, `PlusLimitedEditorScreen`, `PlusDestinyScreen`, `PlusCombScreen`, and `PlusNeedleScreen`, generated from `tools/gen_screens.py`).
  - Delegated page building through `EditorSkin` using a virtual screen frame so MCA and add-on mixins continue to build every page, filter selections, apply changes, and synchronize with the server unchanged.
  - Preserved Destiny's narrative (`destiny` and `story`) pages with a wide framed `narrative` / `narrative_well` layout and optional side-by-side 3D preview.
  - Framed MCA's 175 px control column in a dark `editor_well` for contrast, added a header icon/title/divider when space permits, organized footer actions (`Presets`, `Export Skin`, `Done`), and relocated stray preview-column widgets (such as Townstead's UUID field) onto the stage.
- **Interactive 3D preview stage:**
  - Rendered live villager and player models through Minecraft's entity renderer (`InventoryScreen.renderEntityInInventory`) in `EditorPreview`, preserving MCA bodies, clothing, hair layers, and Townstead attachments.
  - Added 360° drag rotation, scroll-wheel zoom (`0.6x`–`2.2x`), `A`/`D` and `Left`/`Right` key rotation, `R` camera reset, **Spin** (pauses 4 seconds and faces the camera on edits), **Follow** (cursor head-tracking), and **Reset** controls.
  - Added block-height and age-state badges, side-by-side **Original** vs. **Preview** comparison on the Presets page, live **Trying on** hover previews on picker pages, depth-buffer cleanup, and session fallback on render errors.
- **Live scrollable Character Sheet:**
  - Added `CharacterSheet` beside the editor panel (toggled via `showCharacterSheet`, shown automatically when window width permits).
  - Displays a header (spawn egg or player head icon, name, age/gender/profession summary), Townstead **Root** metadata (name, species, ancestry, lineage, and wrapped backstory with tooltip), **Personality**, **Traits** cards with hover tooltips, **Appearance** details with colour swatches (skin, hair, eyes, and separate left/right eye swatches for heterochromia), **Relations** (Father, Mother, Spouse, Hearts, and Mood), and 10 **Genetics** meters (`Size`, `Width`, `Breast`, `Melanin`, `Hemoglobin`, `Eumelanin`, `Pheomelanin`, `Eye Brightness`, `Voice`, `Voice Tone`).
- **Responsive layout, page dock, and tiled pickers:**
  - Implemented resolution-independent layout math in `EditorLayout`: wide windows show a bottom horizontal dock (`PageTile`, `<` / `>` `GlyphButton` arrows at `>= 640px`, and `current / total` counter); windows shorter than `340px` GUI height switch to a left vertical icon rail and compact picker footer.
  - Implemented `CatalogOverlay` for `clothing`, `skin`, `hair`, and `hair_*` layered-hair pickers with non-overlapping responsive cells down to `320×240`, hover framing, `tile_current` highlight on the worn entry, `Ctrl+F` / `/` search focusing, and `Esc` exit via Done.
- **Townstead optional compatibility:**
  - Added `TownsteadCompat` (guarded reflection, zero hard dependencies) for `EditorPreviewFocus` gene-slider camera zoom, live Root metadata on the Character Sheet, and `townstead_char:*` tab grouping and live labels under `townstead_character`.
  - Added `@Pseudo` mixins (`RootPickerMixin`, `AspectPageMixin`, `ControlColumnMixin`) so Townstead's Roots, Aspects, and Character gene control columns expand to use the available editor panel height.
- **Resource-pack theming, page icons, and client config:**
  - Implemented `GuiTheme` and `GuiThemeLoader` for layered `assets/mcaguiplus/gui/theme.json` overrides with `conditions` (`packs_enabled`, `mods_loaded`), 20 nine-slice sprites, alias fallbacks, and 22 `ThemeColor` slots matching Origins GUI+.
  - Added `PageCatalog` (`assets/mcaguiplus/gui/pages.json`) for configurable dock item icons and `tools/generate_gui_theme.py` (`vanilla` and `stoneborn` generators).
  - Added `config/mcaguiplus-client.toml` (`enableEditor`, `enableLimitedEditor`, `enableDestiny`, `enableCombAndNeedle`, `showCharacterSheet`, `autoRotatePreview`, `followMouseByDefault`).
- **Tests:**
  - Added JUnit 5 suites (`EditorLayoutTest`, `CatalogCellsTest`, `ResourcesTest`, `TownsteadCompatTest`) covering layout invariants from `320×240` to `1920×1080`, picker grid bounds, built-in theme/language completeness, and Townstead page grouping.
