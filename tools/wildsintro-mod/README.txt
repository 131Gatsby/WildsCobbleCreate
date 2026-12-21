WildLands Intro (wildsintro 1.0.0): client mod, Mods list entry with a Config screen ("Video intro (restart needed)", default ON).
It keeps config/fml.toml's earlyWindowProvider in step with the option: ON = "SimpleCustomEarlyLoading", OFF = "fmlearlywindow" (written on load and when the option changes; applies on the next start).
wildsloadsound (library jar, early layer) plays the music only when fml.toml says SimpleCustomEarlyLoading.
Needs together in mods/: wildsintro-1.0.0.jar, wildsloadsound-1.1.0.jar, SimpleCustomEarlyLoading-2.2-neoforge-wildsfix2.jar (see ../wildsloadsound/staged/WILDSFIX-README.txt), plus config/simple-custom-early-loading.json and the apng.
Pack-update note: config/fml.toml is shipped by the pack. A pack update that changes fml.toml resets the provider line to the pack's value, but the mod re-syncs it from its own option on the next start (config/wildsintro-client.toml is not shipped), so the player's choice comes back after one more launch.
