# Getting Started

**MCA GUI+** is a purely client-side visual overhaul of **Minecraft Comes Alive (MCA Reborn)**'s character creation, villager customization, and wardrobe picker screens. Built in the clean modular style of [Origins GUI+](https://github.com/otectus/OriginsGUIPlus), it replaces MCA's cramped single-column layouts with a responsive three-zone workspace: an interactive **3D Preview Stage**, a framed **Editor Panel**, a live **Character Sheet**, and a **Page Dock** (or compact side rail on small windows).

Because MCA GUI+ only changes how those five screens look and lay out their widgets, MCA Reborn and its add-ons stay completely in charge of every option, preset, genetics value, and server packet. You can connect to any Forge `1.20.1` MCA Reborn server without installing MCA GUI+ on the server.

> [!NOTE]
> MCA GUI+ focuses exclusively on MCA's five **editor, character creation, and appearance picker** screens. Normal villager interaction menus, dialogue screens, and trading interfaces are left completely untouched.

---

## Requirements & Supported Platforms

MCA GUI+ targets **Minecraft `1.20.1`** on **Minecraft Forge `47+`**. There are no NeoForge or Fabric ports.

| Component | Version | Side | Required? | Notes |
|---|---|---|---|---|
| **Minecraft** | `1.20.1` (`[1.20.1,1.21)`) | Client & Server | Yes | — |
| **Minecraft Forge** | `47.0+` (`[47,)`, built on `47.4.23`) | Client & Server | Yes | Java `17` required |
| **MCA Reborn** (`mca`) | `7.7+` (`[7.7,)`, built against `7.7.1-beta.6-1.20.1`) | Client & Server | Yes | MCA `7.6` is **not** compatible |
| **MCA GUI+** (`mcaguiplus`) | `0.1.3` | **Client only** | — | Uses `IGNORESERVERONLY`; safe to omit from servers |
| **Townstead** (`townstead`) | Optional | Client & Server | No | Auto-detected; expands Roots, Aspects & gene columns when supported (`0.1.3+` keeps expansion mixins optional) and adds Root info to Character Sheet |
| **Runecraft Textures** *(Stoneborn resource pack)* | Optional | **Client only** | No | Enables Stoneborn styling when paired with a Stoneborn `theme.json` override |
| **Origins GUI+** | Optional | **Client only** | No | Shares the same `theme.json` nine-slice sprite format so one resource pack themes both mods |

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

Third-party subclasses of MCA screens are left untouched, and if an unexpected MCA update removes a required hook, MCA's original screen stays active cleanly.

---

## Controls & Keyboard Shortcuts

| Input | Context | Action |
|---|---|---|
| **Left-click & drag** | Over 3D Preview Stage | Rotate the character preview 360° (pauses Spin for 4 seconds) |
| **Mouse wheel** | Over 3D Preview Stage | Zoom camera in and out (`0.6x` – `2.2x`) |
| `A` / `D` or `Left` / `Right` | Non-picker pages (not typing in a text box) | Rotate the preview left or right |
| `R` | Cursor over 3D Preview Stage (non-picker pages, not typing) | Reset camera rotation to front and zoom to `1.0x` |
| `Page Up` / `Page Down` | Main pages with page navigation (not typing) | Switch to previous / next editor page |
| `<` / `>` dock side arrows | Windows `>= 640` px wide on main pages | Switch to previous / next editor page |
| `Ctrl+F` or `/` | Picker pages (`/` when search box is not focused) | Focus the picker search field |
| `Esc` | Picker pages (`Comb`, `Needle & Thread`, Skin/Hair/Clothes) | Trigger **Done** and exit the picker cleanly |
| **Mouse wheel / drag scrollbar** | Over Character Sheet | Scroll Character Sheet sections |
| **Spin** / **Follow** / **Reset** buttons | Below 3D Preview Stage | Toggle idle auto-spin, cursor head tracking, or reset camera |

---

## First 10 Minutes Walkthrough

![Clean dark-theme MCA Villager Editor displaying live villager preview, sliders, and Appearance tabs](/screenshots/docs/mca-gui-plus/villager-editor-appearance-tab.webp "Restyled MCA Villager Editor with generous character canvas spacing and high-contrast controls.")

1. **Install on your client.** Place `mcaguiplus-0.1.3.jar` alongside **MCA Reborn `7.7+`** in your Forge `1.20.1` `mods/` folder. You do not need to add it to a multiplayer server.
2. **Create a new world and meet Destiny.** When MCA's Destiny creation prompt opens, MCA GUI+ displays your character in the **3D Preview Stage** on the left, MCA's controls inside a dark panel well (`0.1.3` uses dark panels with light lettering by default) in the center, and your live **Character Sheet** on the right.
3. **Explore the preview camera.** Drag across the 3D stage to inspect your character from every angle, scroll to zoom in on facial details, or toggle **Spin** and **Follow** below the stage. Whenever you adjust a slider or click an option, Spin pauses for 4 seconds and smoothly turns the character back to face you.
4. **Navigate pages from the dock.** Click any labeled tile in the bottom **Page Dock** (or use `<` / `>` arrows and `Page Up` / `Page Down`) to jump between **General**, **Body**, **Head**, **Personality**, **Traits**, and **Presets**. Notice how your Character Sheet updates live with traits, colour swatches, and genetics bars.
5. **Try on hairstyles and outfits.** Open **Hair**, **Layered Hair**, **Skin**, or **Clothes**—or right-click yourself or a villager in-world with a **Comb** or **Needle & Thread**. Hovering any tile in the grid puts that style directly onto the 3D preview on the left (**Trying on**) before you even click to apply it. Press `Ctrl+F` or `/` to search by name, then press `Esc` or **Done** to return.
6. **Choose your story and start.** On Destiny's **Your Story** and **Location** pages, MCA GUI+ expands into a wide framed narrative panel paired with your character preview so story text and spawn choices have plenty of room.
7. **Customize defaults if you like.** Edit `config/mcaguiplus-client.toml` (or use Forge's Mods config screen if available) to toggle individual screen replacements, hide the Character Sheet, or disable idle auto-spin and cursor head tracking by default.

Continue to [Editor & Pickers](EDITOR_AND_PICKERS.md) for a full breakdown of every UI panel, responsive breakpoint, and Character Sheet readout.
