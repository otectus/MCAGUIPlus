# MCA GUI+ Documentation

**MCA GUI+** (`0.1.5`) is a purely client-side overhaul of **MCA Reborn**'s five villager and character customization screens for **Minecraft `1.20.1` (Forge, MCA Reborn `7.7.1+`)** and **Minecraft `1.21.1` (NeoForge, MCA Reborn `7.8.1+`)**, built in the visual language of [Origins GUI+](https://github.com/otectus/OriginsGUIPlus).

## For players

Read [Getting Started](GETTING_STARTED.md) first to verify requirements for your loader and learn the controls, then dive into the workspace breakdown and troubleshooting guides.

| Guide | What it covers |
|---|---|
| [Getting Started](GETTING_STARTED.md) | Overview, supported Forge `1.20.1` & NeoForge `1.21.1` versions, replaced screens, keyboard/mouse controls, and first 10 minutes |
| [Editor & Pickers](EDITOR_AND_PICKERS.md) | Header bar, interactive 3D preview stage, framed editor well, live Character Sheet, page dock/rail, tiled pickers (including 1.21.1 Eyes), and Destiny narrative layout |
| [FAQ & Troubleshooting](FAQ.md) | Screen-scope questions, Character Sheet/dock scaling, transient preview recovery, Stoneborn setup, resource reload troubleshooting (`pack_format` 15 & 34), and bug reports |

## For server owners and pack makers

| Guide | What it covers |
|---|---|
| [Configuration](CONFIGURATION.md) | Client-only `config/mcaguiplus-client.toml` options (`[screens]` and `[layout]`) on Forge & NeoForge, reload timing, `defaultconfigs/` note, and zero commands confirmation |
| [Compatibility](COMPATIBILITY.md) | Client/server multiplayer rules, Forge `1.20.1` vs NeoForge `1.21.1` platform differences, MCA `7.7.1+` / `7.8.1+` screen isolation, Destiny contributor API, Townstead optional features, Origins GUI+ parity, and Stoneborn (`Runecraft Textures`) |
| [Pack Authors](PACK_AUTHORS.md) | Modpack distribution, `theme.json` layering & conditions, all 20 sprites & aliases, all 22 dark-theme color slots, `pages.json` icons, `generate_gui_theme.py`, client-only `DestinyPageContributor` Java API, inline JSON/TOML examples, and safe removal |
