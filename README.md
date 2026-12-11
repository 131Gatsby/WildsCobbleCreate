# WildsCobbleCreate modpack

Client modpack for our WildLands server: Cobblemon + Create on Minecraft 1.21.1 (NeoForge).

## Windows: one-file installer

Download **[Install-WildsCobbleCreate.bat](https://github.com/131Gatsby/WildsCobbleCreate/raw/main/install/Install-WildsCobbleCreate.bat)** and double-click it. It installs Prism Launcher (no admin rights needed), adds the auto-updating modpack, creates a desktop shortcut, and opens Prism so you can add your Microsoft account. Windows may show a "Windows protected your PC" or security warning because the file is not code-signed: choose **More info → Run anyway**. The installer script is [here](install/Install-WildsCobbleCreate.ps1) if you want to read it first. To remove everything, delete `%LOCALAPPDATA%\WildsCobbleCreate` and the two shortcuts.

## Join the server (auto-updating, manual steps)

1. Install [Prism Launcher](https://prismlauncher.org/) and sign in with your Minecraft account.
2. Download **[WildsCobbleCreate-Prism.zip](https://github.com/131Gatsby/WildsCobbleCreate/raw/main/WildsCobbleCreate-Prism.zip)**.
3. In Prism, click **Add Instance → Import**, pick the zip, and click OK.
4. Launch **WildsCobbleCreate**. The first launch downloads all the mods (a minute or two).
5. The game joins our server, **WildLands Cobble-Create** (REDACTED), as soon as it opens. If the server is offline you get a "Failed to connect" screen; click back to reach the menu. To turn auto-join off, edit the instance's settings and untick joining a server on launch.

Imported the instance before version 1.4.0? To get auto-join, right-click the instance, choose **Edit → Settings**, and set it to join the server REDACTED on launch. If the server isn't in your Multiplayer list, add it with that address.

Every time you launch, the instance checks this repo and downloads any mod changes, so you always match the server. Nothing else to do.

Give the game at least 6–8 GB of RAM (it's preset to 8 GB; change it in Edit → Settings → Memory if needed).

**Gyms and badges:** craft a Trainer Card or find a Trainer Association NPC near a village and pick a series. Until you do, your Pokémon stop gaining XP at level 15. After that the cap is 5 levels above the next trainer you need to beat. Gym leaders award a badge the first time you beat them.

**Photosensitivity note:** Create: Deep Seas' startup warning screen is turned off in this pack. Its Industrial Alarm flashes coloured light. To turn that off, open Mods → Create: Deep Seas → Config and enable **Photosensitive Mode** (or set `photosensitiveMode = true` in `config/create_submarine-client.toml`).

## One-time install (no auto-update)

This version has the server in its Multiplayer list but opens to the main menu.

Download `WildsCobbleCreate-1.10.0.mrpack` and import it in Prism or the Modrinth app. You'll need to re-import a new version whenever the server's mods change.

## For the server admin

- `pack/` is a [packwiz](https://packwiz.infra.link/) pack. Each mod is a `pack/mods/*.pw.toml` file pointing at Modrinth.
- To change mods: edit the `pack/mods` files (or use `packwiz modrinth add/update`), run `packwiz refresh`, and push. Friends get the change on their next launch.
- Mods marked `side = "server"` stay off clients, `side = "client"` stay off the server.

## Textures

The included texture pack uses textures from [Faithful 32x](https://faithfulpack.net/) and pumpkin blur removal from NoPumpkinBlur by Maethoredhel. Credits and the Faithful licence are inside the zip.
