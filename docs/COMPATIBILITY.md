# Compatibility & Integrations

MCA GUI+ is built to drop cleanly into existing **MCA Reborn** modpacks on **Forge `1.20.1`** and **NeoForge `1.21.1`** without altering gameplay logic, server packets, or third-party screen extensions.

---

## Client, Server, and Multiplayer Behavior

- **Purely Client-Side & Dedicated-Server Safe:**
  - **Forge `1.20.1`:** Declares `displayTest="IGNORE_ALL_VERSION"` in `META-INF/mods.toml`, marks all `mods.toml` dependencies as `side="CLIENT"`, and routes client hooks through `DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientHooks::register)`.
  - **NeoForge `1.21.1`:** Common `@Mod("mcaguiplus")` (`McaGuiPlusMod`) registers only `ModConfig.Type.CLIENT`, while `@Mod(value = "mcaguiplus", dist = Dist.CLIENT)` (`McaGuiPlusClient`) isolates every client hook and screen class, and all `META-INF/neoforge.mods.toml` dependencies declare `side="CLIENT"`. Even if accidentally dropped onto a dedicated server, zero `net.minecraft.client.*` classes are loaded.
- **Dedicated Servers:** Servers do **not** need MCA GUI+ installed. Clients running MCA GUI+ can connect to any compatible Forge `1.20.1` or NeoForge `1.21.1` server running MCA Reborn, and players with or without MCA GUI+ can play together seamlessly.
- **No Network Channel or Save Data:** All edits made inside MCA GUI+ screens still run through MCA Reborn's own widgets and `syncVillagerData()` packets. Nothing is written to world saves or player NBT by MCA GUI+.

---

## Platform Matrix: Forge `1.20.1` vs. NeoForge `1.21.1`

While both `0.1.5` builds share the same UI architecture, config schema, `theme.json` format, and `DestinyPageContributor` API, each variant adapts specifically to its target MCA Reborn series:

| Area | Forge `1.20.1` (`mcaguiplus-0.1.5.jar`) | NeoForge `1.21.1` (`mcaguiplus-neoforge-0.1.5-1.21.1.jar`) |
|---|---|---|
| **Java & Loader** | Java `17` · Forge `47+` (`[47,)`, built on `47.4.23`) | Java `21` · NeoForge `21.1.x` (`[21.1,21.2)`, built on `21.1.250`) |
| **Required MCA Reborn** | **`7.7.1+`** (`[7.7.1,8)`, built on `7.7.6+1.20.1`) | **`7.8.1+`** (`[7.8.1,8)`, built on `7.8.5+1.21.1`) |
| **Resource `pack_format`** | `15` | `34` (`supported_formats` `34`–`48`) |
| **Picker Pages** | `clothing`, `skin`, `hair`, and `hair_*` layered hair (`8+9` / `6`-wide grids) | Adds **`eyes_catalog`** ("Choose Eyes") and adapts dynamically to MCA `7.8.5` gallery capacities alongside `8+9` / `6`-wide grids |
| **Picker Gender Header** | Two-button **Masculine / Feminine** pair | Supports MCA `7.8.5`'s multi-button **All / Neutral / Female / Male** gender filter bar (`genderBar`) and hides MCA's redundant internal view-cycle button |
| **Character Sheet Appearance** | Model (self), Skin, Clothes (`Casual` for `none`), Hair, and Skin/Hair/Eye swatches | Adds **Arms** (`Slim` / `Wide`) and **Eyes** (eye texture style) rows alongside Model, Skin, Clothes, Hair, and `VillagerAppearance` swatches |
| **Built-In `pages.json` Icons** | 11 entries (`default`, `general`, `body`, `head`, `personality`, `traits`, `debug`, `presets`, `origins`, `aspects`, `townstead_character`) | 13 entries (adds `"eyes"` and `"eyes_catalog"` mapped to `minecraft:ender_eye`) |

---

## MCA Reborn Screen Isolation & Fallback Safety

- **Rejected Legacy Versions:** Older **MCA `7.6.x`** releases and **`7.7.0` betas** on `1.20.1` (or `< 7.8.1` on `1.21.1`) are **not compatible** because MCA reworked editor internals, layered hair, and appearance galleries across `7.7.1+` and `7.8.1+`.
- **Exact-Class Matching:** `ClientHooks` only replaces MCA's exact five classes (`VillagerEditorScreen`, `LimitedVillagerEditorScreen`, `DestinyScreen`, `CombScreen`, `NeedleScreen`). If another mod opens a **subclass** of one of those screens, MCA GUI+ leaves it untouched.
- **Low-Priority Event Ordering:** `ClientHooks` listens on `ScreenEvent.Opening` at `EventPriority.LOW`. Mods that cancel, defer, or wrap MCA's Destiny or editor screens at higher priority (for example, **RunecraftCore** deferring Destiny during character creation) keep priority.
- **Safe Reflection Guard (`McaEditorAccess`):** At class load and screen open, MCA GUI+ verifies that MCA exposes the required private fields and methods (`villagerUUID`, `playerUUID`, `hoveredClothingId`, `clothingPage`, `getSelectionItemsPerPage`, `getLayeredHairCategory`, plus `renderPreviewEntity` + `getFilteredSelection` on `1.20.1` or `getFilteredSelectionSize`/`getFilteredSelectionIdentifier` with `getFilteredSelection` fallback on `1.21.1`). If any required hook is missing or throws an error, MCA GUI+ logs a warning/error and leaves MCA's native screen open.
- **Non-Editor MCA Screens Untouched:** Villager interaction wheels, dialogue screens, trading, blueprint/town management, family tree, and whistle GUIs are not modified. Add-ons that expand villager conversation or quests (such as **MCA: Conversations**, **MCA: Quests**, **MCA: Reputation**, **MCA: Crime**, or **MCA: Kingdoms**) work alongside MCA GUI+ without overlap.
- **Client-Only Destiny Contributor API (`0.1.5+`):** Companion client mods can register a `com.otectus.mcaguiplus.client.api.DestinyPageContributor` via `DestinyPageRegistry.register(...)` to prepend/reorder Destiny tabs, host custom pages and right-hand sheets, fold concise **Identity** rows into the top of the native Character Sheet, customize the 3D stage preview (`DestinyPreviewSpec`), highlight incomplete tabs with coral dock markers, and run a step-through **Next** → final-step **Accept** validation/commit gate before resuming MCA's native Destiny step. Standalone MCA GUI+ has zero contributors registered and keeps all native pages and flows unchanged. See [Pack Authors](PACK_AUTHORS.md#destiny-contributor-java-api-015) for API details.

---

## Townstead (Optional Integration)

MCA GUI+ has **no hard dependency** on Townstead (`neoforge.mods.toml` declares an optional `[0.8,0.9)` ordering hint on `1.21.1`), and automatically enables six enhancements whenever `townstead` is loaded:

1. **Plugin-Gated Full-Height Townstead Columns (`TownsteadMixinPlugin` + `@Pseudo` Mixins):**
   - `RootPickerMixin` (`com.aetherianartificer.townstead.client.gui.root.RootPicker#build`)
   - `AspectPageMixin` (`com.aetherianartificer.townstead.client.gui.aspect.AspectPage#build`)
   - `ControlColumnMixin` (`com.aetherianartificer.townstead.client.gui.character.ControlColumn#<init>(IIII)V`)
   - Gated by `TownsteadMixinPlugin` (`required: false`, `defaultRequire: 0`), these three mixins are completely skipped when `townstead` is absent—and if a future Townstead update reshapes one of those signatures, MCA GUI+ gracefully falls back to Townstead's default height (`172–185 px`) instead of crashing. When matched, they expand Townstead's Roots picker, Aspects page, and Character gene columns to fill the full available height inside MCA GUI+'s framed editor panel (`EditorSkin.availableHeight`) while preserving Townstead's `6 px` scrollbar slack (`CONTENT_SLACK = 6`).
2. **Gene-Slider Camera Focus (`TownsteadCompat.focusZoom` / `focusHeight`):**
   - Reads Townstead's `EditorPreviewFocus.zoomNow()` and `heightNow()` via guarded reflection so adjusting a Townstead gene slider zooms the 3D Preview Stage smoothly onto the targeted body part.
3. **Live Root Metadata in Character Sheet (`TownsteadCompat.rootInfo`):**
   - Reads `RootClientStore.resolve(entity)` and `RootCatalogClient.origin(id)` to render a dedicated **Root** section at the top of the Character Sheet showing the character's Root name, **Species**, **Ancestry**, **Lineage**, and wrapped **Backstory** (with full-text hover tooltip).
4. **Grouped `townstead_char:*` Dock Tabs (`TownsteadCompat.isCharacterPage` / `characterPageTitle`):**
   - Uses MCA's `isMainPageSelected` hook (where Townstead groups its generated `townstead_char:*` pages under `townstead_character`) so generated gene pages map cleanly to the `townstead_character` dock icon and description while displaying live Root-configured tab titles from `CharacterEditorResolver`.
5. **Stray Preview-Column Widget Relocation:**
   - Relocates Townstead's villager UUID badge (and any other widget placed in MCA's old preview column) onto the 3D Preview Stage directly beneath the top badges.
6. **Destiny & Editor Invisibility-Fade Suspension:**
   - Uses `TownsteadCompat.suspendInvisFade` / `restoreInvisFade` on Townstead's `InvisFade.STATES` map—paired with saving, clearing, and restoring `entity.isInvisible()`, `hurtTime`, and `deathTime` in `EditorPreview`—so invisible or newly created characters (such as during paused Destiny setup) render clearly at full opacity without mutating world invisibility state.

---

## Stoneborn (`Runecraft Textures`) & Origins GUI+

### Shared `theme.json` Schema with Origins GUI+
MCA GUI+ uses the exact same nine-slice `theme.json` sprite format, alias chain, and color-slot philosophy as **Origins GUI+**, extending it only with MCA-specific elements (`well` / `editor_well` / `narrative_well`, `meter_fill` / `meter_track`, and `tile_current`). Resource packs and KubeJS overrides can style both mods consistently from a single art direction.

### Stoneborn / Runecraft Textures Support
MCA GUI+ includes a built-in `stoneborn` preset in its theme generator (`tools/generate_gui_theme.py`) designed specifically for packs using the **Runecraft Textures** (Stoneborn-style) resource pack:

- **Conditional Activation:** The generated Stoneborn `theme.json` declares:
  ```json
  "conditions": {
    "packs_enabled": ["file/Runecraft Textures"]
  }
  ```
  It remains inactive whenever Runecraft Textures is disabled, and activates automatically on resource reload when the pack is enabled.
- **Shader-Safe Palette:** Runecraft Textures' GUI ink shader rewrites dark neutral grey text colors. The Stoneborn preset therefore uses explicit warm parchment and gilded gold hex values (such as `#F2D27A` titles, `#EAE2D0` body text, and `#E0B230` headings/meters) with `text_shadow: true`, keeping every label crisp and uncorrupted.
- **High-Contrast Wells:** Both the built-in dark theme (`0.1.3+`) and the Stoneborn theme wrap MCA's `175 px` control column in a dark `editor_well` (`well`) so white widget text drawn by MCA and Townstead stays readable across custom frames.

See [Pack Authors](PACK_AUTHORS.md) for the complete `theme.json`, `pages.json`, Stoneborn generation workflow, and `DestinyPageContributor` API reference.
