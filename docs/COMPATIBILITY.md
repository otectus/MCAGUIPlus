# Compatibility & Integrations

MCA GUI+ is built to drop cleanly into existing **MCA Reborn** modpacks without altering gameplay logic, server packets, or third-party screen extensions.

---

## Client, Server, and Multiplayer Behavior

- **Purely Client-Side (`IGNORESERVERONLY`):** MCA GUI+ registers Forge's `DisplayTest.IGNORESERVERONLY` extension point and marks all `mods.toml` dependencies as `side="CLIENT"`.
- **Dedicated Servers:** Servers do **not** need MCA GUI+ installed. Clients running MCA GUI+ can connect to any Forge `1.20.1` server running MCA Reborn `7.7+`, and players with or without MCA GUI+ can play together seamlessly.
- **No Network Channel or Save Data:** All edits made inside MCA GUI+ screens still run through MCA Reborn's own widgets and `syncVillagerData()` packets. Nothing is written to world saves or player NBT by MCA GUI+.

---

## MCA Reborn (`7.7+`) Compatibility & Screen Isolation

- **Version Requirement:** Built against MCA Reborn `7.7.1-beta.6-1.20.1` (`versionRange="[7.7,)"`). Older **MCA `7.6.x`** releases are **not compatible** because MCA `7.7` changed editor internals (including layered hair and preview methods).
- **Exact-Class Matching:** `ClientHooks` only replaces MCA's exact five classes (`VillagerEditorScreen`, `LimitedVillagerEditorScreen`, `DestinyScreen`, `CombScreen`, `NeedleScreen`). If another mod opens a **subclass** of one of those screens, MCA GUI+ leaves it untouched.
- **Low-Priority Event Ordering:** `ClientHooks` listens on `ScreenEvent.Opening` at `EventPriority.LOW`. Mods that cancel, defer, or wrap MCA's Destiny or editor screens at higher priority (for example, **RunecraftCore** deferring Destiny during character creation) keep priority.
- **Safe Reflection Guard (`McaEditorAccess`):** At screen open, MCA GUI+ verifies that MCA exposes the required private fields and methods (`villagerUUID`, `playerUUID`, `renderPreviewEntity`, `hoveredClothingId`, `getFilteredSelection`, `getSelectionItemsPerPage`, `clothingPage`, `getLayeredHairCategory`). If any hook is missing or throws an error, MCA GUI+ logs a warning/error and leaves MCA's native screen open.
- **Non-Editor MCA Screens Untouched:** Villager interaction wheels, dialogue screens, trading, blueprint/town management, family tree, and whistle GUIs are not modified. Add-ons that expand villager conversation or quests (such as **MCA: Conversations**, **MCA: Quests**, **MCA: Reputation**, **MCA: Crime**, or **MCA: Kingdoms**) work alongside MCA GUI+ without overlap.
- **Client-Only Destiny Contributor API (`0.1.5+`):** Companion mods can optionally register a `com.otectus.mcaguiplus.client.api.DestinyPageContributor` via `DestinyPageRegistry` to prepend/reorder Destiny tabs, host custom pages and sheets, fold concise identity summaries into the native Character Sheet, customize the 3D stage preview, and gate the unified **Accept** button before resuming MCA's native Destiny step. Standalone MCA GUI+ has zero contributors registered and keeps all native pages and flows unchanged.

---

## Townstead (Optional Integration)

MCA GUI+ has **no hard dependency** on Townstead, but automatically enables six enhancements whenever `townstead` is loaded:

1. **Full-Height Townstead Columns (`@Pseudo` Mixins):**
   - `RootPickerMixin` (`com.aetherianartificer.townstead.client.gui.root.RootPicker#build`)
   - `AspectPageMixin` (`com.aetherianartificer.townstead.client.gui.aspect.AspectPage#build`)
   - `ControlColumnMixin` (`com.aetherianartificer.townstead.client.gui.character.ControlColumn#<init>(IIII)V`)
   - These three `@Pseudo` mixins are marked optional (`0.1.3+`) so if a Townstead update reshapes those pages, MCA GUI+ gracefully gives up the extra panel height instead of failing to launch. They normally expand Townstead's Roots picker, Aspects page, and Character gene columns from Townstead's fixed height (`172–185 px`) to fill the full available height inside MCA GUI+'s framed editor panel (`EditorSkin.availableHeight`), while keeping Townstead's own `6 px` scrollbar slack (`CONTENT_SLACK = 6`).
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
- **High-Contrast Wells:** Both the vanilla and Stoneborn themes wrap MCA's `175 px` control column in a dark `editor_well` (`well`) so white widget text drawn by MCA and Townstead stays readable over both light vanilla panels and textured dark stone frames.

See [Pack Authors](PACK_AUTHORS.md) for the complete `theme.json`, `pages.json`, and Stoneborn generation workflow.
