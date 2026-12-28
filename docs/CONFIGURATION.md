# Configuration

MCA GUI+ uses a single client-side configuration file (`ForgeConfigSpec` on Forge `1.20.1`, `ModConfigSpec` on NeoForge `1.21.1`) with identical sections, option names, and defaults on both platforms. Because the mod is client-only, there are no common or server config files and no server synchronization.

| File | Location | Platforms | Applies to | When changes take effect |
|---|---|---|---|---|
| **Client** | `config/mcaguiplus-client.toml` | Forge `1.20.1` & NeoForge `1.21.1` | Local Minecraft client only | **Screen toggles:** next time you open that screen · **Layout & preview options:** next layout calculation or screen open |

> [!NOTE]
> **Pack Makers (`defaultconfigs/`):** Both Forge's and NeoForge's `defaultconfigs/` folders primarily copy **server** (`ModConfig.Type.SERVER`) configs into new world saves. To ship preset MCA GUI+ defaults in a modpack on either loader, place your edited `mcaguiplus-client.toml` directly in the pack's `config/` folder instead.

---

## Client Config Reference (`config/mcaguiplus-client.toml`)

### `[screens]` — Per-Screen Replacement Toggles

Disable any entry below to keep MCA Reborn's original vanilla layout for that specific screen while leaving the rest of MCA GUI+ active.

| Key | Type | Default | Valid Values | Effect |
|---|---|---|---|---|
| `enableEditor` | Boolean | `true` | `true` / `false` | Replaces MCA's full `VillagerEditorScreen` (`/mca editor`, Villager Editor item, and full self-editing) with `PlusVillagerEditorScreen`. |
| `enableLimitedEditor` | Boolean | `true` | `true` / `false` | Replaces MCA's `LimitedVillagerEditorScreen` (name and player-model selection only) with `PlusLimitedEditorScreen`. |
| `enableDestiny` | Boolean | `true` | `true` / `false` | Replaces MCA's `DestinyScreen` (new-world character creation, story, and starting location) with `PlusDestinyScreen`. |
| `enableCombAndNeedle` | Boolean | `true` | `true` / `false` | Replaces both MCA's `CombScreen` (`mca:comb`) and `NeedleScreen` (`mca:needle_and_thread`) pickers with `PlusCombScreen` and `PlusNeedleScreen`. |

### `[layout]` — Character Sheet & Preview Defaults

| Key | Type | Default | Valid Values | Effect |
|---|---|---|---|---|
| `showCharacterSheet` | Boolean | `true` | `true` / `false` | Shows the live scrollable **Character Sheet** (Identity/Root metadata, Personality, Traits, Appearance swatches, Relations, and Genetics meters) on the right side of main editor screens whenever the window is wide enough (`>= 120 px` stage + `>= 150 px` sheet alongside the `197 px` editor panel). |
| `autoRotatePreview` | Boolean | `true` | `true` / `false` | Sets the initial state of the **Spin** toggle when opening an editor screen (`24°/s` idle rotation; pauses for 4 seconds and faces the camera whenever you drag, zoom, or edit). Can still be toggled per screen with the **Spin** button. |
| `followMouseByDefault` | Boolean | `true` | `true` / `false` | Sets the initial state of the **Follow** toggle when opening an editor screen (preview entity turns its head toward your cursor while not dragging). Can still be toggled per screen with the **Follow** button. |

---

## Default `config/mcaguiplus-client.toml`

```toml
[screens]
	#Replace MCA's villager editor (villager editor item, /mca editor) with the MCA GUI+ layout.
	enableEditor = true
	#Replace MCA's limited player editor (name and model only) with the MCA GUI+ layout.
	enableLimitedEditor = true
	#Replace MCA's Destiny (character creation and starting location) screen with the MCA GUI+ layout.
	enableDestiny = true
	#Replace the comb and needle-and-thread pickers with the MCA GUI+ layout.
	enableCombAndNeedle = true

[layout]
	#Show the character sheet (personality, traits, appearance and genetics summary) when the window is wide enough.
	showCharacterSheet = true
	#Slowly turn the 3D preview while idle. It pauses for a few seconds after you drag, scroll or edit; the Spin button toggles it per screen.
	autoRotatePreview = true
	#Let the preview's head follow the cursor (the Follow button toggles it per screen).
	followMouseByDefault = true
```

---

## Commands & Global Keybinds

- **Commands:** **This mod adds no commands.** All editor commands (`/mca editor`, etc.) and their permission levels remain registered and handled directly by MCA Reborn.
- **Global Keybinds:** **This mod registers no global `KeyMapping` entries.** Camera rotation (`A`/`D` or `Left`/`Right`), camera reset (`R`), page stepping (`Page Up`/`Page Down`), picker search (`Ctrl+F` or `/`), and picker exit (`Esc`) operate purely inside open MCA GUI+ screens so they never collide with in-world controls.
