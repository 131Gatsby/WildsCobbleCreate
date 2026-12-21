SimpleCustomEarlyLoading 2.2 (LGPL-2.1, https://github.com/lukaskabc/SimpleCustomEarlyLoading) crashes the whole game when the loading window is resized:
SimpleCustomEarlyLoadingWindow.periodicTick() calls resizeWhenNeeded() on the main thread, which calls glGenFramebuffers with no GL context current -> JVM abort.
The -wildsfix jar differs from the original in one place: the 4 bytes of "aload_0; invokevirtual resizeWhenNeeded" in periodicTick() are replaced by nops (resize is then handled by NeoForge's own early window code).

Second change (in the -wildsfix2 jar, which includes the first): checkFMLConfig() shows a Swing popup ("update the config and exit the game?") whenever fml.toml does not select SimpleCustomEarlyLoading. With the intro switched off in the WildLands Intro mod's Config screen the provider is intentionally "fmlearlywindow", so the check is made always-true (`aload_0` -> `dup` before String.equals): no popup.
