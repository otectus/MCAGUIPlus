# Getting Started

**MCA GUI+** is a purely client-side visual overhaul of **Minecraft Comes Alive (MCA Reborn)**'s character creation, villager customization, and wardrobe picker screens for **Minecraft `1.20.1` (Forge)** and **Minecraft `1.21.1` (NeoForge)**. Built in the clean modular style of [Origins GUI+](https://github.com/otectus/OriginsGUIPlus), it replaces MCA's cramped single-column layouts with a responsive three-zone workspace: an interactive **3D Preview Stage**, a framed **Editor Panel**, a live **Character Sheet**, and a **Page Dock** (or compact side rail on small windows).

Because MCA GUI+ only changes how those five screens look and lay out their widgets, MCA Reborn and its add-ons stay completely in charge of every option, preset, genetics value, and server packet. You can connect to any compatible Forge `1.20.1` or NeoForge `1.21.1` MCA Reborn server without installing MCA GUI+ on the server.

> [!NOTE]
> MCA GUI+ focuses exclusively on MCA's five **editor, character creation, and appearance picker** screens. Normal villager interaction menus, dialogue screens, and trading interfaces are left completely untouched.

---

## Requirements & Supported Platforms

MCA GUI+ `0.1.5` is officially published for **Forge `1.20.1`** and **NeoForge `1.21.1`**. There is currently no Fabric build.

| Platform | Minecraft | Mod Loader | Java | Required MCA Reborn (`mca`) | MCA GUI+ Jar (`0.1.5`) | Side |
|---|---|---|---|---|---|---|
| **Forge 1.20.1** | `1.20.1` (`[1.20.1,1.21)`) | Forge `47.0+` (`[47,)`, built on `47.4.23`) | **Java 17** | **`7.7.1+`** (`[7.7.1,8)`, built on `7.7.6+1.20.1`) | `mcaguiplus-0.1.5.jar` | **Client only** |
| **NeoForge 1.21.1** | `1.21.1` (`[1.21.1,1.22)`) | NeoForge `21.1.x` (`[21.1,21.2)`, built on `21.1.250`) | **Java 21** | **`7.8.1+`** (`[7.8.1,8)`, built on `7.8.5+1.21.1`) | `mcaguiplus-neoforge-0.1.5-1.21.1.jar` | **Client only** |

> [!IMPORTANT]
> Older **MCA Reborn `7.6.x`** releases and **`7.7.0` betas** on `1.20.1` (as well as `7.8.0` builds below `7.8.1` on `1.21.1`) are **not compatible** and are rejected by the mod metadata version range.

### Optional Companion Content

| Companion | Type | Side | What It Adds with MCA GUI+ |
|---|---|---|---|
| **Townstead** (`townstead`) | Mod (optional; `[0.8,0.9)` on 1.21.1) | Client & Server | Auto-detected; expands Roots, Aspects, and Character gene columns via plugin-gated optional mixins, honours gene-slider camera focus, and adds live **Root** metadata to the Character Sheet |
| **Runecraft Textures** *(Stoneborn resource pack)* | Resource Pack (optional) | **Client only** | Activates gilded Stoneborn frames and shader-safe gold/parchment lettering when paired with a Stoneborn `theme.json` override |
| **Origins GUI+** | Mod (optional) | **Client only** | Shares the exact same `theme.json` nine-slice sprite schema so one resource pack themes both mods consistently |

---

## Which Screens Are Overhauled

MCA GUI+ listens for screens opening at `EventPriority.LOW` (letting other mods that cancel or defer Destiny—such as RunecraftCore—act first) and replaces MCA's exact five editor classes:

![Restyled Destiny World arrival location selector screen with crisp buttons and cards](/screenshots/docs/mca-gui-plus/destiny-spawn-location-picker.webp "Select your starting village story or world location cleanly in Destiny.")

| MCA Feature / Item / Command | Original Screen | MCA GUI+ Screen | Config Toggle |
|---|---|---|---|
| **Villager & Self Editor** (`/mca editor` or Villager Editor item) | `VillagerEditorScreen` | `PlusVillagerEditorScreen` | `enableEditor` |
| **Limited Player Editor** (name & model selection only) | `LimitedVillagerEditorScreen` | `PlusLimitedEditorScreen` | `enableLimitedEditor` |
| **Destiny Screen** (new-world character creation & starting location) | `DestinyScreen` | `PlusDestinyScreen` | `enableDestiny` |
| **Comb** (`mca:comb`) | `CombScreen` | `PlusCombScreen` | `enableCombAndNeedle` |
| **Needle & Thread** (`mca:needle_and_thread`) | `NeedleScreen` | `PlusNeedleScreen` | `enableCombAndNeedle` |

Third-party subclasses of MCA screens are left untouched, and if an unexpected MCA update removes a required reflection hook, MCA's original screen stays active cleanly.

---

## Controls & Keyboard Shortcuts

 MCA GUI+ registers **zero global `KeyMapping` entries** in Minecraft's Options → Controls menu so it never conflicts with gameplay keybinds. All shortcuts below work contextually while an MCA GUI+ editor or picker screen is open:

| Input | Context | Action |
|---|---|---|
| **Left-click & drag** | Over 3D Preview Stage | Rotate the character preview 360° (pauses Spin for 4 seconds) |
| **Mouse wheel** | Over 3D Preview Stage | Zoom camera in and out (`0.6x` – `2.2x`) |
| **Primary left-click** | Over a catalog picker tile | Equip that hairstyle, outfit, skin, or eye style (right/middle clicks are ignored so you never equip items accidentally) |
| `A` / `D` or `Left` / `Right` | Non-picker pages (not typing in a text box) | Rotate the preview left or right |
| `R` | Cursor over 3D Preview Stage (non-picker pages, not typing) | Reset camera rotation to front (`0°`), zoom to `1.0x`, and retry any transient preview error |
| `Page Up` / `Page Down` | Main pages with page navigation (not typing) | Switch to previous / next editor page |
| `<` / `>` dock side arrows | Windows `>= 640` px wide on main pages | Switch to previous / next editor page |
| `Ctrl+F` or `/` | Picker pages (`/` when search box is not focused) | Focus the picker search field |
| `Esc` | Picker pages (`Comb`, `Needle & Thread`, Skin/Hair/Clothes/Eyes) | Close any open transient popup or trigger **Done** to exit the picker cleanly |
| **Mouse wheel / drag scrollbar** | Over Character Sheet | Scroll Character Sheet sections |
| **Spin** / **Follow** / **Reset** buttons | Below 3D Preview Stage | Toggle idle auto-spin, cursor head tracking, or reset camera |

---

## First 10 Minutes Walkthrough

![Clean dark-theme MCA Villager Editor displaying live villager preview, sliders, and Appearance tabs](/screenshots/docs/mca-gui-plus/villager-editor-appearance-tab.webp "Restyled MCA Villager Editor with generous character canvas spacing and high-contrast controls.")

1. **Install on your client.** Place `mcaguiplus-0.1.5.jar` (with **MCA Reborn `7.7.1+`** on Forge `1.20.1`) or `mcaguiplus-neoforge-0.1.5-1.21.1.jar` (with **MCA Reborn `7.8.1+`** on NeoForge `1.21.1`) in your client's `mods/` folder. You do not need to install it on a multiplayer server.
2. **Create a new world and meet Destiny.** When MCA's Destiny creation prompt opens, MCA GUI+ displays your character in the **3D Preview Stage** on the left, MCA's controls inside a high-contrast dark panel well in the center, and your live **Character Sheet** on the right.
3. **Explore the preview camera.** Drag across the 3D stage to inspect your character from every angle, scroll to zoom in on facial details, or toggle **Spin** and **Follow** below the stage. Whenever you adjust a slider or click an option, Spin pauses for 4 seconds and smoothly turns the character back to face you.
4. **Navigate pages from the dock.** Click any labeled tile in the bottom **Page Dock** (or use `<` / `>` arrows and `Page Up` / `Page Down`) to jump between **General**, **Body**, **Head** (plus **Eyes** on NeoForge `1.21.1`), **Personality**, **Traits**, and **Presets**. Notice how your Character Sheet updates live with traits, colour swatches, and genetics bars.
5. **Try on hairstyles, outfits, skins, and eyes.** Open **Hair**, **Layered Hair**, **Skin**, **Clothes**, or (on NeoForge `1.21.1`) **Eyes**—or right-click yourself or a villager in-world with a **Comb** or **Needle & Thread**. Your currently equipped choice is marked with a **Current** badge, and hovering any tile in the grid puts that style directly onto the 3D preview on the left (**Trying on**) before you left-click to apply it. Press `Ctrl+F` or `/` to search by name, then press `Esc` or **Done** to return.
6. **Choose your story and start.** On Destiny's **Your Story** and **Location** pages, MCA GUI+ expands into a wide framed narrative panel paired with your character preview (including Player and Vanilla skin models) so story text and spawn choices have plenty of room.
7. **Customize defaults if you like.** Edit `config/mcaguiplus-client.toml` to toggle individual screen replacements, hide the Character Sheet, or disable idle auto-spin and cursor head tracking by default.

Continue to [Editor & Pickers](EDITOR_AND_PICKERS.md) for a full breakdown of every UI panel, responsive breakpoint, platform addition, and Character Sheet readout.
