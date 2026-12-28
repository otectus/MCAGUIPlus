# FAQ & Troubleshooting

## Scope, Platforms, & Screen Replacement

**Which Minecraft versions and mod loaders are supported?**  
MCA GUI+ `0.1.5` supports two platforms:
- **Forge `1.20.1`** (`mcaguiplus-0.1.5.jar`) — requires **Forge `47+`**, **Java `17`**, and **MCA Reborn `7.7.1+`** (`[7.7.1,8)`).
- **NeoForge `1.21.1`** (`mcaguiplus-neoforge-0.1.5-1.21.1.jar`) — requires **NeoForge `21.1.x`**, **Java `21`**, and **MCA Reborn `7.8.1+`** (`[7.8.1,8)`).
There is currently no Fabric version.

**Does MCA GUI+ change villager dialogue, interaction wheels, or trading screens?**  
No. MCA GUI+ only replaces MCA Reborn's five character creation, customization, and wardrobe screens (`VillagerEditorScreen`, `LimitedVillagerEditorScreen`, `DestinyScreen`, `CombScreen`, and `NeedleScreen`). Villager interaction menus, dialogue screens, and add-ons such as **MCA: Conversations** or **MCA: Quests** continue to work unchanged.

**MCA's old screen opened instead of MCA GUI+. Why?**  
Check these four things in order:
1. **MCA Reborn version:** Ensure you are running **MCA Reborn `7.7.1+`** on Forge `1.20.1` (`7.6.x` and `7.7.0` betas are incompatible) or **MCA Reborn `7.8.1+`** on NeoForge `1.21.1`.
2. **Config toggle:** Open `config/mcaguiplus-client.toml` and confirm the matching `[screens]` option (`enableEditor`, `enableLimitedEditor`, `enableDestiny`, or `enableCombAndNeedle`) is `true`.
3. **Another mod deferred or subclassed the screen:** MCA GUI+ listens at `EventPriority.LOW` and only replaces MCA's exact screen classes. If another mod cancels Destiny (for example, RunecraftCore during initial character setup) or opens its own subclass of an MCA screen, MCA GUI+ defers to it.
4. **Reflection fallback:** Search `logs/latest.log` for `MCA GUI+:`. If a required private field or method on `VillagerEditorScreen` could not be resolved, MCA GUI+ intentionally leaves MCA's native screen active rather than crashing.

**Do servers need MCA GUI+ installed?**  
No. MCA GUI+ is strictly client-side (`displayTest="IGNORE_ALL_VERSION"` on Forge `1.20.1`, `@Mod(..., dist = Dist.CLIENT)` isolation on NeoForge `1.21.1`, and `side="CLIENT"` dependencies on both) and connects cleanly to any compatible Forge `1.20.1` or NeoForge `1.21.1` server running MCA Reborn.

---

## Layout, Character Sheet, & Preview Stage

**Why is the Character Sheet missing on the right?**  
First check that `showCharacterSheet = true` in `config/mcaguiplus-client.toml`. Even when enabled, MCA GUI+ only displays the Character Sheet when your scaled window width can fit the 3D Stage (`>= 120 px`), the Editor Panel (`197 px`), and the Character Sheet (`>= 150 px`) without cramping controls. Try maximizing your Minecraft window or lowering **GUI Scale** under **Options → Video Settings**.

**Why did the bottom Page Dock turn into small icons on the left?**  
When your scaled GUI height is below `340 px`, MCA GUI+ automatically switches from the bottom **Page Dock** to the compact left **Rail** (and moves picker controls into a slim footer bar) so MCA's `175 px` control column always fits cleanly. Increase your window height or reduce **GUI Scale** to bring back the labeled bottom dock.

**Why does the 3D stage say `Preview unavailable`?**  
In `0.1.5+`, if rendering the villager or player model throws a runtime exception inside `InventoryScreen.renderEntityInInventory` (typically caused by a broken custom layer, hair, or equipment renderer from another mod on a specific selection), MCA GUI+ isolates the failure to the current view, clears the depth buffer, and displays **`Preview unavailable`** instead of crashing or blanking previews for your entire game session. Switching editor pages, hovering a different picker item, pressing `R` / **Reset**, or reopening the screen automatically retries the preview. (Only structural `LinkageError` binary mismatches disable previews for the remainder of the client session.) Check `logs/latest.log` for `MCA GUI+: preview rendering failed` to identify the offending renderer.

**Why does the character keep spinning or snapping back to face me?**  
**Spin** (`autoRotatePreview = true`) slowly turns the model while idle, and **Follow** (`followMouseByDefault = true`) turns its head toward your cursor. Whenever you click or drag in the editor panel, MCA GUI+ pauses Spin for 4 seconds and turns the model forward so you can clearly see your edit. Click the **Spin** or **Follow** buttons beneath the stage to toggle them temporarily, or set them to `false` in `config/mcaguiplus-client.toml`.

**Why does Clothes show `Casual` on the Character Sheet for jobless outfits?**  
MCA Reborn stores jobless outfits under an internal `none` folder (`mca:skins/clothing/normal/.../none/...`). MCA GUI+ displays `none` as `Casual` (translated via `gui.mcaguiplus.sheet.casual`) for readability.

**Why do `Arms` and `Eyes` rows appear on the Character Sheet in `1.21.1` but not `1.20.1`?**  
MCA Reborn `7.8.x` on NeoForge `1.21.1` introduced per-character Slim/Wide arm toggles and a dedicated `eyes` / `eyes_catalog` appearance system, which MCA GUI+ `0.1.5` exposes in both the Character Sheet and the tiled **Choose Eyes** picker.

---

## Pickers (`Comb`, `Needle & Thread`, Hair, Skin, Clothes, & Eyes)

**How do I quickly search or close a picker without clicking Done?**  
Press `Ctrl+F` (or `/` when the search box isn't already focused) to jump straight into the header search bar, and press `Esc` at any time on a picker page to trigger **Done** and save/exit cleanly.

**Why didn't right-clicking a hairstyle or outfit equip it?**  
Since `0.1.5`, catalog cells only equip on a **primary left-click** so right-clicking or middle-clicking while browsing never overwrites your active appearance accidentally.

**Why doesn't the 3D preview appear next to the picker grid?**  
The side-by-side **Trying on** preview stage requires at least `140 px` of spare width next to a `>= 380 px` catalog grid. On very narrow windows or high GUI scales, MCA GUI+ prioritizes keeping all catalog cells legible and non-overlapping (and keeps MCA's compact preview controls in the footer bar when the side stage is hidden).

---

## Resource Packs, Stoneborn, & Townstead

**How do I enable the Stoneborn / Runecraft Textures style?**  
Enable the **Runecraft Textures** resource pack, then generate or install a Stoneborn override under `assets/mcaguiplus/` (for example into `kubejs/`) using `python3 tools/generate_gui_theme.py stoneborn <assets_root_parent>`. Because the Stoneborn `theme.json` checks `"conditions": { "packs_enabled": ["file/Runecraft Textures"] }`, it turns on automatically whenever that pack is active. See [Pack Authors](PACK_AUTHORS.md) and [Compatibility](COMPATIBILITY.md).

**My custom `theme.json` or `pages.json` changes didn't show up.**  
- Press `F3+T` in-game to reload client resource packs.
- Verify the file path is `assets/mcaguiplus/gui/theme.json` or `assets/mcaguiplus/gui/pages.json` and that `pack.mcmeta` uses `"pack_format": 15` on Minecraft `1.20.1` or `"pack_format": 34` on Minecraft `1.21.1`.
- Remember that since `0.1.3`, the built-in theme uses dark panels with light text colors (`#E3DFD4` / `#EDE8DD`). If your pack replaces panel sprites with light textures, override `"colors"` in `theme.json` as well so labels remain high-contrast.
- Check `logs/latest.log` for `Skipping malformed MCA GUI+ theme layer` or `Skipping malformed MCA GUI+ pages.json`.
- If your `theme.json` uses `"conditions"`, verify every `packs_enabled` pack ID matches Minecraft's exact internal pack ID (for folder/zip packs, usually `"file/<Pack Name>"`) and every `mods_loaded` ID is active.

**Do Townstead Roots, Aspects, or gene tabs require any extra setup?**  
No. Whenever **Townstead** is installed, MCA GUI+ automatically enables its optional plugin-gated layout mixins (`TownsteadMixinPlugin`), honours gene-slider camera focus, shows Root metadata on the Character Sheet, and groups `townstead_char:*` tabs cleanly in the dock. When Townstead is not installed, those mixins are skipped cleanly with zero warnings or errors.

---

## Reporting a Bug

Include the following in any issue report:
1. **Platform & Versions:** Minecraft (`1.20.1` Forge or `1.21.1` NeoForge), Forge/NeoForge build, **MCA Reborn** version, **MCA GUI+** (`0.1.5`), and **Townstead** (if installed).
2. **Screen & Resolution:** Which editor screen was open (`Villager Editor`, `Limited Editor`, `Destiny`, `Comb`, or `Needle & Thread`), your window size, and your **GUI Scale**.
3. **Resource Packs:** Active resource packs (especially **Runecraft Textures** or custom `theme.json` / `pages.json` overrides).
4. **Logs & Config:** `logs/latest.log` and `config/mcaguiplus-client.toml`.
