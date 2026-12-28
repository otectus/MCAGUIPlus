# MCA GUI+

**A modern, responsive overhaul of the MCA Reborn editor.** MCA GUI+ is a purely client-side visual overhaul for **Minecraft Comes Alive (MCA Reborn)** on **Minecraft 1.20.1 (Forge)** and **Minecraft 1.21.1 (NeoForge)**, designed to match the clean, modular look and feel of **Origins GUI+**.

Whether you are customizing a villager, picking outfits or hairstyles with the Comb or Needle & Thread, or starting a new life in the Destiny screen, MCA GUI+ replaces MCA's cramped layout with a clear three-zone interface: an interactive 3D preview stage, a framed editor column, a live scrollable Character Sheet, and a bottom page dock.

## What It Overhauls

- **All Five MCA Editor Screens:** Seamlessly upgrades the full Villager/Player Editor (`/mca editor` and Villager Editor item), the Limited Player Editor, the **Destiny** screen (including its wide narrative story and starting-location pages), the **Comb**, and the **Needle & Thread**.
- **Top Header Bar:** Clearly shows your active page and character subtitle alongside Destiny's banner—and on picker screens, places the search bar, gender filter toggles, and Library / Advanced Hair controls neatly in the header.
- **Bottom Page Dock & Compact Rail:** Switch pages with icon + label tiles, `<` / `>` side navigation arrows, tooltips with page descriptions, and a page counter (`1 / N`). On compact windows below `340px` GUI height, tiles automatically tuck into a left icon rail so every control stays on screen.
- **Responsive Tiled Pickers:** Hair, Skin, Clothing, Layered Hair, and (on NeoForge 1.21.1 / MCA 7.8+) **Eyes** (`eyes_catalog`) pickers give every option its own non-overlapping cell down to `320×240`, highlight your currently equipped choice with a **Current** badge and frame, and preview hovered styles live on the 3D stage with primary left-click selection.

## Interactive 3D Stage & Live Character Sheet

- **3D Preview Stage:**
  - Click and drag 360° around your character, scroll to zoom (`0.6x`–`2.2x`), toggle **Spin** (automatically pauses for 4 seconds and faces you while editing), toggle **Follow** (cursor head-tracking), or hit **Reset** (`R`).
  - Displays block height and age-state badges, improved framing for very short or tall characters, side-by-side **Original** vs. **Preview** models on the **Presets** page, live **Trying on** hover previews on picker pages, and automatic per-view recovery if a custom entity layer throws a transient render error.
- **Live Character Sheet (Right Column):**
  - Updates immediately as you edit traits, genes, or clothing: shows **Personality**, styled **Trait** cards, **Appearance** details (including arm style and eye texture on NeoForge 1.21.1) with colour swatches (skin, hair, and eyes—including heterochromia left/right swatches with hex tooltips), **Relations** (family, hearts, and mood), and 10 **Genetics** meters.
  - With **Townstead** installed, also displays the character's active **Root**, species, ancestry, lineage, and backstory.

## Built for Modpacks & Compatibility

- **Purely Client-Side:** Install only on the client—connects smoothly to any Forge 1.20.1 or NeoForge 1.21.1 MCA Reborn server without server installation.
- **Preserves Vanilla & Add-On Flows:** MCA and its add-ons still build every page and handle server synchronization, keeping custom pages, mixins, and Destiny integrations intact. Companion client mods can also hook into MCA GUI+'s `DestinyPageContributor` API (`0.1.5+`) to add custom Destiny tabs, Character Sheet summaries, 3D stage previews, and a step-through `Next` / `Accept` flow.
- **Townstead Ready (Optional):** Automatically expands Townstead's Roots, Aspects, and Character gene pages to fill the available panel height (via optional plugin-gated mixins), honours Townstead's body-part camera focus when adjusting gene sliders, and groups generated gene tabs cleanly in the dock.
- **Resource-Pack & KubeJS Themeable:** Dark-panel vanilla style by default (`0.1.3+`), using the exact same `theme.json` nine-slice sprite system as **Origins GUI+** so packs (including Stoneborn-styled modpacks) can restyle both mods consistently.

## Keyboard Shortcuts

- **Drag on 3D preview:** Rotate preview 360°
- **Mouse wheel over 3D preview:** Zoom preview (`0.6x`–`2.2x`)
- `A` / `D` or `Left` / `Right` *(non-picker pages, search unfocused)*: Rotate preview
- `R` *(cursor over preview, non-picker pages)*: Reset camera rotation and zoom
- `Page Up` / `Page Down` *(main pages)*: Switch to previous / next editor page
- `Ctrl+F` or `/`: Focus the search bar on picker pages
- `Esc`: Close picker pages cleanly via Done

## Client Configuration (`mcaguiplus-client.toml`)

- **Screens (`[screens]`):** `enableEditor`, `enableLimitedEditor`, `enableDestiny`, `enableCombAndNeedle` (all default `true`) — toggle MCA GUI+ per screen type anytime.
- **Layout (`[layout]`):**
  - `showCharacterSheet` (default `true`) — Show the live Character Sheet when the window is wide enough
  - `autoRotatePreview` (default `true`) — Slowly rotate the 3D preview while idle
  - `followMouseByDefault` (default `true`) — Let the preview head track the cursor by default

---

**Requirements:**
- **Forge 1.20.1:** Minecraft `1.20.1` · Forge `47+` · Java `17` · **MCA Reborn `7.7.1+`** (`[7.7.1,8)`, client-side only).
- **NeoForge 1.21.1:** Minecraft `1.21.1` · NeoForge `21.1+` · Java `21` · **MCA Reborn `7.8.1+`** (`[7.8.1,8)`, client-side only).

**Optional Support:** Townstead · Origins GUI+ · Runecraft Textures (Stoneborn).
