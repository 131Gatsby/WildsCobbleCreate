package dev.wilds.ffmpeg;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Vista asks every player on the first menu screen whether to download FFmpeg (needed only for its Wave Gate).
 * This does what the "Install defaults" button does, at startup, so the prompt never shows. It downloads once into
 * vista_ffmpeg_bin/ in the instance and only if FFmpeg is not already there or on the PATH.
 */
@Mod(value = "wildsffmpeg", dist = Dist.CLIENT)
public class WildsFFmpeg {
    public WildsFFmpeg(IEventBus bus) {
        bus.addListener(FMLClientSetupEvent.class, e -> e.enqueueWork(WildsFFmpeg::run));
    }

    static void run() {
        try {
            Class<?> client = Class.forName("net.mehvahdjukaar.vista.VistaModClient");
            Class<?> cfg = Class.forName("net.mehvahdjukaar.vista.configs.ClientConfigs");
            if (!(Boolean) cfg.getMethod("canUseFFmpeg").invoke(null)) return; // player chose "Don't install"
            Field future = client.getDeclaredField("ffmpegFuture");
            future.setAccessible(true);
            if (future.get(null) != null) return; // already found or started
            Method start = client.getDeclaredMethod("instantiateFFmpeg", String.class);
            start.setAccessible(true);
            start.invoke(null, (Object) null);
        } catch (Throwable t) {
            System.err.println("[wildsffmpeg] could not start the FFmpeg setup, Vista will ask instead: " + t);
        }
    }
}
