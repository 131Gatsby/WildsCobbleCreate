wildsloadsound 2.0.0: early library (GraphicsBootstrapper, runs before the loading window opens).
Every start it decides the loading screen: the video/music scene is used only if the player has it on (config/wildsintro-client.toml enableIntro)
and the scene folder wildscenes/<scene>/ is complete and every file matches the sha256 in its scene.lock. Otherwise the normal fox screen is used.
It writes config/simple-custom-early-loading.json for the scene and plays the scene's audio until the main menu is reached.
Build: build.sh PRISM_LIBRARIES_DIR. No audio or video is inside the jar; the server supplies them (see README.md, "Scenes").
