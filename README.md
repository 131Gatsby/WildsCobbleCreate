

## Updates are automatic

With the installer or the Prism zip, every launch from Prism (shortcut or Play button) checks for a new pack version before the game starts. With no internet, the game starts with the mods already installed. Installs made before this change: run the installer once more. The .mrpack file does not update itself.

## Default settings

A changed default (keybind or setting) reaches every player who had not changed that setting. Edit `pack/options.txt` or a file under `pack/config/`, run `python3 tools/defaults.py`, then commit and push. The mod that does this is in `tools/wildsdefaults-mod/`.

## Voice chat defaults

Simple Voice Chat is set up before the first launch, so nobody sees its setup screen: the microphone and speaker are left on the system default devices (empty names in `config/voicechat/voicechat-client.properties`), and push to talk is the activation mode. Push to talk is V and the Voice Chat Menu key is N (Options > Controls > Simple Voice Chat); to stop V from clashing, the Hold to open wiki key (Dash Panels) is now unbound by default. Players who already changed their voice chat settings keep them, and players who had never finished the setup screen get these defaults. The server's voice chat config is unchanged.

## ParCool toggle key

The Enable/Disable ParCool key is Ctrl+P by default (Options > Controls > ParCool). Plain P (Cobblemon summary) and Alt+P (ParCool skill tree) are separate keys. `wildsdefaults` gives the new default to players who never changed this key; anyone who bound it to something else keeps their own choice.

## ParCool camera animation

`config/parcool-animation.toml` ships with `enable_camera_animation = false`, so ParCool no longer moves the camera. Everything else in that file is ParCool's stock default. `wildsdefaults` (its stock copy of the file is in `res/baseline/`) turns it off for players who still have the stock `true`; anyone who set it themselves keeps their value.

## Player tilt camera

Aeronautics Player Tilt's `Rotate Camera` (`config/aero_player_tilt-client.toml`, `rotateCamera`) is now on by default, so the camera tilts with the body on a ship deck. The shipped default was `false` before; `wildsdefaults` 1.0.6 turns it on for players who had not changed it, and anyone who set it themselves keeps their value. Players can switch it off in the mod's settings window.

## Party and Catch Rate HUD keys

The Hide Party key (was O) and the Catch Rate Display Toggle HUD key (was K) are unbound by default. The party is always shown; Cobblemon only remembers hide/show for the current session, so nothing is saved. `config/catchrate-display.json` ships with `hudEnabled = true`, so the catch rate HUD is on. `wildsdefaults` 1.0.6 does this for existing players too: if they still use the stock K key, the key is unbound and the HUD is switched on once (also if they had switched it off by accident); if they rebound the key themselves, both the key and the setting are left alone. Players who want the displays off again: bind Hide Party / Toggle HUD to a key in Options > Controls, or set `"hudEnabled": false` in `config/catchrate-display.json`. The mod has no in-game settings screen. Nobody has to do anything by hand. Its stock copy is in `tools/wildsdefaults-mod/res/baseline/`.

## Wild Pokemon aggression

A wild Pokemon may attack a player unprovoked only if its level is at least `minimumAggressiveLevel` (default 15) and more than `levelMargin` (default 5) above the average level of that player's party. An empty party counts as an average of 0, so only the level 15 floor and the margin decide. Provoked fights (hitting it, a failed capture) are unchanged. Settings are in `config/wildsaggro.json` (created on first use, re-read within seconds of a change): `levelMargin`, `minimumAggressiveLevel`, `exemptAlphas` (default false; true lets alphas ignore the rule) and `logDecisions` (default false; logs every check). The mod is in `tools/wildsaggro-mod/` and has to be in the server's `mods/` folder too; players get it with the pack.

## Bed self-revive

A downed player (Incapacitated mod) can right-click any bed to get back up, once every `cooldownSeconds` (default 600, set in `config/wildsbedrevive.json`, re-read within seconds). The mod is in `tools/wildsbedrevive-mod/` and has to be in the server's `mods/` folder too; players get it with the pack.

## Owner names

The server runs in offline mode, so Mojang cannot look player names up and tooltips on tamed animals said `Owner: ???`. The client mod in `tools/wildsnames-mod/` remembers the names of players it sees in the player list.

## Veinminer

Veinminer 2.14.1 (NeoForge) lets a player mine a whole ore vein with a pickaxe by breaking one block, and Veinminer Enchantment adds a Veinmine enchantment (found in the enchanting table, loot and villager trades) so tools can carry it. KotlinLangForge is the Kotlin library they need. The server has the same three jars and `config/Veinminer/`. The optional Veinminer hotkey client add-on is not part of the pack.

## Scenes (video intro and future cutscenes)

While the game loads, a short WildLands video plays with its music. The video and audio are **not in this pack**: the WildLands server hosts them (WildsPack plugin, same port as the resource pack: `/scenes/index.json` and `/scenes/<name>/<file>`), so the pack stays small. The loading music has a volume slider (Esc, Mods, WildLands Intro, Config, "Intro volume", 0-100). It plays at 100% the first time, then at 25% unless the player picks a value; players who already heard the intro before this option existed start at 25%. A new player first sees the normal fox loading screen. When they join the server, the client mod downloads the scene, checks every file's sha256 and stores it under `wildscenes/<name>/`; from the next start the video and music play. If the files are missing or damaged, or the player turned the intro off (Esc, Mods, WildLands Intro, Config), the normal loading screen is used.

Pieces: `mods/wildsintro-2.1.1.jar` (Mods-list entry, switch, scene download; source `tools/wildsintro-mod/`), `mods/wildsloadsound-2.2.0.jar` (early library that picks the loading screen and plays the audio; source `tools/wildsloadsound-mod/`), `mods/SimpleCustomEarlyLoading-2.2-neoforge-wildsfix2.jar` (draws the video; patched copy, LGPL-2.1, see `licenses/SimpleCustomEarlyLoading/`). `config/fml.toml` ships with the normal `fmlearlywindow`; wildsloadsound sets the provider itself at every start, so a pack update cannot break it. The server plugin source is in `tools/wildspack-mod/`.

Layout, the same on the server (`plugins/WildsPack/scenes/<name>/`) and in the game folder (`wildscenes/<name>/`):

```
<name>/scene.json   {"format":1,"name":"loading-intro","type":"loading-screen","title":"...","video":"video.apng","audio":"audio.wav"}
<name>/video.apng   animation (APNG, any size; drawn full window)
<name>/audio.wav    music (16-bit PCM WAV)
<name>/scene.lock   client only: sha256 of every file, written after a verified download
```

To add a scene: make `plugins/WildsPack/scenes/<new-name>/` on the server with a `scene.json` and its files, run `/wildspack rebuild`. `type` is `loading-screen` today (the only type that is played); other types (for example `cutscene`) can be added later with extra fields in `scene.json` without changing the folder layout, because the client only reads the fields it knows. A player uses the scene named in `config/wildsintro-client.toml` (`scene`, default `loading-intro`) and downloads that one when they join. The source files are kept in `/home/billy/wl-assets/scenes/` on the server PC.

## Linux and Mac

In Prism Launcher choose Add Instance, then Import, and paste:

`https://github.com/131Gatsby/WildsCobbleCreate/raw/main/WildsCobbleCreate-Prism.zip`

## Windows installer

Download [WildLands-Installer.exe](https://github.com/131Gatsby/WildsCobbleCreate/releases/download/installer/WildLands-Installer.exe) and double-click it. No admin rights are needed.

The program is not code-signed, so Windows may warn you. If Edge holds the download back, open the "..." next to it, choose "Keep", then the arrow beside "Delete" and "Keep anyway". If "Windows protected your PC" appears, click "More info", then "Run anyway".

The older [Install-WildsCobbleCreate.bat](https://raw.githubusercontent.com/131Gatsby/WildsCobbleCreate/main/install/Install-WildsCobbleCreate.bat) (right-click, "Save link as") does the same thing. To rebuild the .exe after changing the installer script, run `install\build-exe.bat` on Windows.

If Windows refuses to run it, install [Prism Launcher](https://prismlauncher.org/download/) yourself, choose Add Instance, then Import, and paste `https://github.com/131Gatsby/WildsCobbleCreate/raw/main/WildsCobbleCreate-Prism.zip`.

## Cobblemon Farmers

Workstations that put Pokemon to work (craft station, gardening station, mystery mine, ranching station, crystal ball, energy pylon). This is a NeoForge 1.21.1 port of the Forge 1.20.1 mod by Chakyl (MIT, see `tools/cobblemon-farmers-neoforge/LICENSE`). The jar is attached to the GitHub release `cobblemon-farmers-2.5.0-nf3`, the pack downloads it from there, and it has to be in the server's `mods/` folder too. Differences from the original are in `tools/cobblemon-farmers-neoforge/README.md`.

## Grave fixes

GraveStone only remembered dropped items, so a backpack (or anything in an accessory slot) came back as a loose item, and the grave head asked Mojang for the skin by name, which fails on an offline-mode server. `wildsgraves` (source in `tools/wildsgraves-mod/`, jar on the GitHub release `wildsgraves-1.0.0`) records the accessory slots and the SkinsRestorer skin with each death, puts accessories back in their slots when the grave is collected, and draws the grave head with that skin. It has to be in the server's `mods/` folder too. Graves made before it was installed behave as before.

## FFmpeg for Vista

Vista asks each player on the first menu screen whether to download FFmpeg (only its Wave Gate needs it, and the pack does not use that). `wildsffmpeg` (source in `tools/wildsffmpeg-mod/`, client-side) does what the "Install defaults" button does at startup, so nobody is asked: it downloads FFmpeg once into `vista_ffmpeg_bin/` in the instance, unless FFmpeg is already there or on the PATH. A player who picks "Don't install" in Vista's config (`ffmpeg_enabled = false`) is left alone.

## Entity Culling and airships

Entity Culling hid players who ride a Sable airship together: after the ship moved while you looked away, the other rider stayed invisible on your screen until a relog (upstream issue tr7zw/EntityCulling#299, no Sable support in 1.12.3). Reproduced on staging with two clients; with tick culling off and `minecraft:player` on both skip lists the other rider stayed visible. The pack ships `config/entityculling.json` with that change. `wildsdefaults` 1.0.3 can now compare a file that was never shipped before with a stock baseline (`res/baseline/` in the mod), so players who never touched their Entity Culling config get it too; changed values are left alone.

## One-time Distant Horizons cleanup (pack 1.53.0)
The server's Nether and End were reset on 2026-12-26. Distant Horizons keeps its own copy of the old terrain on each client and only replaces it where the server has new data. The client-only mod `wildsdhreset` (source `tools/wildsdhreset-mod/`) deletes just the folders `ac2tb2rs6u5h6@minecraft@@the_nether` and `...@@the_end` under `Distant_Horizons_server_data/<server>/` (that prefix is this server's level key, so the Overworld, other servers and singleplayer are never touched), then writes `.wilds-reset-20261226-nether-end` so it runs once. It runs at mod construction, before Distant Horizons opens its databases.

## Xaero minimap cave view in the Nether (pack 1.54.0)
The Nether's roof is bedrock, so the minimap there only showed a flat roof. `config/xaero/minimap/profiles/default.cfg` now has `minimap_cave_mode_allowed = true` and `minimap_cave_mode_allowed_dimensions = [minecraft:the_nether]`: cave view works only in the Nether (it switches on automatically under the roof), while the Overworld and the End keep the normal surface view. Players who changed these two settings themselves keep their choice (`wildsdefaults` only replaces a value that is still the one shipped before).

## Team waystones on the minimap (pack 1.55.0)
A waystone set to "Visible to Team" in its edit screen now shows up as an aqua "W" waypoint on Xaero's Minimap for everyone on the owner's team, in the waystone's own dimension, without having to activate it first. The waypoint uses the waystone's name and follows renames, a change to "Visible to Activation" and the waystone being broken. The mod `wildswaystonemap` 1.0.0 is in the pack for players and in the server's `mods/` folder: the server (every second, per player, only on change) sends each player who has the mod the list of team waystones visible to them, and the client (needs Xaero's Minimap) turns it into Xaero third-party waypoints. They live in memory only and never appear in the player's own waypoint files; Xaero keeps only a few id-keyed lines in `xaero/minimap/<server>/config.txt` so a player can still hide one. Players without the mod see nothing extra. Source is not in this repository yet: `tools/wildswaystonemap-mod/` holds the shipped jar and a note.

## Team waystone waypoints: letter and color (pack 1.56.0)
`wildswaystonemap` 1.0.1: the team waystone waypoints now look like normal Xaero waypoints. The icon is the first letter of the waystone's name (a rename updates it) and each waystone gets its own color out of Xaero's 15 waypoint colors, picked from the waystone's id so it stays the same between logins. Version 1.0.0 showed an aqua "W" for all of them. The server side and the data it sends are unchanged; the new jar is in the pack for players and the server runs the same logic. Nothing is saved in a player's own waypoint files: Xaero still keeps only the few id-keyed lines in `xaero/minimap/<server>/config.txt` (hidden flag), no icon or color.

## Chipped pumpkins can be worn (pack 1.62.0)
`wildspumpkinheads` 1.1.0 (needed on the server and in the pack): the Chipped carved pumpkins and jack o'lanterns could not be put in the helmet slot at all, because Chipped makes them plain blocks. They now go in the head slot like the vanilla carved pumpkin (drag or shift-click in the inventory, survival and creative). Plain pumpkins, including Chipped's end and nether pumpkins without a face, still cannot be worn. The face direction and the enderman protection are unchanged. Checked on staging with a hidden client and real mouse input.

## Chipped pumpkin heads: face on the front, for real (pack 1.61.0)
`wildspumpkinheads` 1.0.1 replaces 1.0.0: version 1.0.0 turned the Chipped carved pumpkins and jack o'lanterns the wrong way round, so the face ended up on the back of the head. The head rotation was 180 degrees off and is now fixed (display rotation 90 instead of 270). Checked on staging from a front camera: the player's own face and the pumpkin face were on the same side for a Chipped creepy carved pumpkin and a smiling jack o'lantern, matching the vanilla carved pumpkin, and the same on armor stands for five more variants. Enderman protection is unchanged.

## Chipped pumpkin heads (pack 1.60.0)
`wildspumpkinheads` 1.0.0 (needed on the server and in the pack): the Chipped carved pumpkin and jack o'lantern variants were turned 90 degrees on your head, so the face was on your side. The face is now on the front. They also protect you from endermen like the vanilla carved pumpkin: wear one and endermen do not get angry when you look at them (all Chipped carved pumpkins and jack o'lanterns, not the plain or end/nether pumpkins). Checked on staging with a hidden test client: the face showed on the front of the player, and an enderman became angry at a player with no helmet but not at one wearing a Chipped pumpkin or the vanilla one. Source and jar are in `tools/wildspumpkinheads-mod/`.

## Exact waystone level cost on the selection list (pack 1.59.0)
`wildswaystonelevels` 1.0.0 (client only, in the pack; nothing changes on the server): the Waystones selection screen only had icons for 1 to 3 levels and drew a "3" icon plus "+" for anything higher, which is now wrong because costs go up to 10. With the mod, costs of 1 to 3 look as before and a cost of 4 or more shows an experience orb followed by the exact number (green, or red if you cannot afford it). Hovering the icon still says "Level Cost". Checked with a hidden test client on staging: a 4-level and a 6-level waystone showed the orb with 4 and 6, the number and the name did not overlap, and there were no errors in the client log. Source and the jar are in `tools/wildswaystonelevels-mod/`.

## Guide 1.4.0 (pack 1.58.0)
The WildLands Guide (`wildsguide` 1.4.0, generated by `guide.py`) has four new entries and the Trainer Card hint wording that was waiting for a release.
- Travel > Team Waystones: a waystone set to "Visible to Team" shows on teammates' minimaps with the first letter of its name in its own colour (needs Xaero's Minimap).
- Travel > Nether and End: the Nether uses Incendium terrain and the End uses Nullscape; the new terrain only shows in newly generated chunks.
- Gear and Systems > Potato Cannon Ammo: 42 ammo items, one item per shot, the quiver feeds the cannon (active, in the inventory or in the offhand), the best picks (blaze cake, golden carrot, beetroot, melon block, pumpkin block, cabbage), snowballs as rapid-fire no-damage ammo, and no golden apples at enemies.
- Gear and Systems > Backtanks: copper 900 air, netherite 1800; with the diving chestplate worn, backtanks in the inventory protect the potato cannon.
- Level Cap and Trainers: says that holding the Trainer Card shows the next trainer and its biomes above the hotbar.
Client and server both carry the jar; live restarted once to load it. Checked with a hidden test client on staging (all new pages rendered).

## Netherite backtanks with the diving chestplate (pack 1.57.0)
`wildsbacktanks` 1.0.0 (needed on the server and in the pack): Create Submarine's diving chestplate now also uses a netherite backtank that is in your inventory or offhand, not just a copper one, so the potato cannon, the diving helmet and the rest draw air from it without wearing it. A netherite backtank now holds twice as much air as a copper one (1800 instead of 900; the Capacity enchantment adds on top as before).

## Resource packs come from the server (pack 1.39.0)
The textures are no longer in this pack. The server plugin WildsPack (plugins/WildsPack on the server) merges the zips in its `packs/` folder (this repo's `server-resourcepack/WildsCobbleCreate-Textures.zip` plus the Modrinth Default Connected Textures with Fusion zip) into one pack, hosts it on TCP 25576 (same number as voice chat's UDP port), and sends it to each player on join. The client mod `wildsautopack` accepts it automatically for cobble.wilds.dev (and any *.wilds.dev), so there is no prompt, also with Prism's join-on-launch. To change textures: replace the zip in `plugins/WildsPack/packs/`, then `/wildspack rebuild`; players get the new pack on their next join. The client pack no longer ships any resource pack, and the updater removes the old local zips. The pack applies as a full resource reload right after joining, so give the game about 6 GB of RAM.

## Unchained messages

Cobblemon Unchained is server-side in the pack, so clients had no lang file and its hidden-ability message showed as the raw key `unchained.notification.hidden.spawn`. `assets/unchained/lang/en_us.json` (all `unchained.*` keys, copied from the mod jar) is now inside `server-resourcepack/WildsCobbleCreate-Textures.zip` (the server resource pack, see below). Re-copy it from the jar when Unchained is updated.

## Ragdoll corpses and the camera

A killed mob leaves a temporary Sable Ragdolls corpse; walking on its parts swung the camera, because Aeronautics Player Tilt tilts body and camera to any physics body underfoot (turning the player tilt mod off stopped it; the size gates on both camera mods, tried in 1.32.0, did not). `rotateCamera = false` in `config/aero_player_tilt-client.toml` keeps the camera aligned with the world; the body still tilts. Aeronautics Camera Sync is unchanged. If ship camera tilt feels worse, tell the host.

## Inventory Tweaks: ReFoxed

Client-side inventory help (Inventory Tweaks: ReFoxed 1.4.0, no library needed; it also works on the server, which does not have it). A sort button sits beside the inventory and each chest GUI (one for the chest, one for your inventory); clicking it sorts that container, in Creative Menu order by default. It also puts a replacement into the hotbar slot when a tool is about to break or a hotbar stack is used up or thrown (eggs, blocks, food), taking a matching stack from the inventory. There are no in-game menus: `config/invtweaks-client.toml` has `sortOrder` (CREATIVE, NAME or MOD), and the sort keys are under Options > Controls > Inventory Tweaks ReFoxed.

## Next battle marker (pack 1.41.0)
Client-only mod `wildstargetmarker` (source in `tools/wildstargetmarker-mod/`, needs Radical Cobblemon Trainers and Xaero's Minimap). Once a second it looks for the nearest loaded trainer that is a key trainer for your series and that you can battle now, and shows it on the minimap as a red "!" waypoint named "Next battle: <trainer>". It is session-only (nothing is saved in your waypoints) and disappears when no such trainer is nearby, or when you have beaten it. No server part.

## In-game guide 1.2.0 (pack 1.45.0)
The WildLands Guide book (mod `wildsguide`, generated by `guide.py`) now has First Steps (Poke Balls, healing, money), Death and Graves, the full Sinnoh trainer path with levels and biomes, how to read the Trainer Card, gear pages (Veinminer, soul torches, Pokemon Farmers, airships), commands and the world border. It also fixes the send-out key (G) and drops the old gym distance text, since gym leaders now appear in their biomes at any distance.

## Trainer hints and WildLands advancements (pack 1.46.0, refusal fix 1.46.1)
`wildstargetmarker` 1.1.0 now also names the next trainer: with no key trainer loaded nearby it shows "Next trainer to find: name (biomes)" above the hotbar every five minutes, and when a trainer refuses because someone else must be beaten first, the chat line ends with "Beat first: name (biomes)" (it follows the requirement chain back to the first trainer you can fight now). Guide 1.3.0 adds a no-reward WildLands advancement tab (first Poke Ball, healing, PC, waystone, Pokemon Farmers, Otherside, then the Sinnoh path from Roark to Cynthia), a clearer wild Pokemon aggression page, and the /tpr 1,500 block limit.
Pack 1.46.1: trainers refuse in speech bubbles, not chat, so `wildstargetmarker` also watches the bubble of nearby trainers and posts "[WildLands] Beat first: name (biomes)." to chat when the refusal is "beat someone else first".

Pack 1.46.2: guide (still 1.3.0) "Downed, Not Dead" now says a downed player has about 30 seconds to be revived and that attacks and other damage (mobs, fire, poison, hunger, drowning) shorten the timer (Incapacitated merciful=1 is unchanged). Client-only; the server needs no restart.

## Trainer Card hint (pack 1.47.0)

While you hold the Trainer Card in either hand, the next trainer to find and their biomes stay on screen above the hotbar. Put the card away and the line disappears. This replaces the old hint that popped up every few minutes. The "Beat first" line after a refusal is unchanged.

## Skin fix (pack 1.48.0)

Prism starts offline accounts with `-Dminecraft.api.services.host=https://nope.invalid`. The game then cannot fetch Mojang's public key, treats every signed skin (SkinsRestorer's) as insecure and shows other players as the default skin, while your own skin looks right. `wilds-servicesfix` (source in `servicesfix/` of the server tools, jar in `pack/mods/`) runs before the game reads that setting and, only when it is `nope.invalid`, points the services host at `https://api.minecraftservices.com`. Auth, session and account hosts, chat and login are untouched. Client-only: it is not in the server's `mods/` folder. Needs internet access to api.minecraftservices.com.

## Cry pack (pack 1.49.0)

Pokémon cries now come from the server-sent resource pack (`WildsCriesOwn.zip`, held only on the server, not in this repo) with Cobblemon's own cries as the fallback. Animon is removed from the pack, and so is its entry in `options.txt`. `wildscriesclient` (source in `tools/wildscriesclient-mod/`, jar in `pack/mods/`, client-only) plays the cry sound for species whose Cobblemon model has no cry animation (Slugma, Shuckle, Heracross and others), when the server asks the Pokémon to cry on send-out or in battle. Species whose animation already cries are left alone, so nothing plays twice. Wild Pokémon cries are sent by the server as a plain sound and do not need the mod.

## Sound Culling (pack 1.50.0)

Dynamic Sound Culling 2.1.0 (client-only, from Modrinth) turns down a sound when many of the same kind play close together, instead of a whole volume slider. One cow stays at normal volume; a pen of cows gets quieter. It counts per sound and per 16-block area over one second: up to 3 animal sounds are untouched, extra ones are dampened, and sounds beyond 10 in total are dropped. Everything in the `cobblemon` namespace (Pokémon cries, battle and move sounds) has the rule `cobblemon:*` = `NEVER_CULL`, so Pokémon are never turned down. Defaults are in `config/soundculling.json` (`limitNeutral` 3; change it in the game under Mods, Dynamic Sound Culling). Tested on staging with one, three and six cows and twelve Slugma cries.
