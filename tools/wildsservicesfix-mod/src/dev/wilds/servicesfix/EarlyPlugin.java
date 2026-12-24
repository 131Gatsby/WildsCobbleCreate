package dev.wilds.servicesfix;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Client only. Prism starts offline accounts with -Dminecraft.api.services.host=https://nope.invalid, so the game can
 * never fetch Mojang's public key and treats every Mojang-signed skin (SkinsRestorer's) as insecure: other players then
 * show as the default skin. Minecraft reads that property when the Minecraft object is constructed, which is after this
 * runs (mixin configs load before the first game class is transformed). Touches nothing else.
 */
public class EarlyPlugin implements IMixinConfigPlugin {
    private static final String PROP = "minecraft.api.services.host";
    private static final String REAL = "https://api.minecraftservices.com";

    @Override
    public void onLoad(String mixinPackage) {
        try {
            if (FMLLoader.getDist() != Dist.CLIENT) return;
            String cur = System.getProperty(PROP);
            if (cur != null && cur.contains("nope.invalid")) {
                System.setProperty(PROP, REAL);
                System.out.println("[wildsservicesfix] services host was " + cur + ", set to " + REAL + " so other players' signed skins validate");
            }
        } catch (Throwable t) {
            System.out.println("[wildsservicesfix] Failed, left as it was: " + t);
        }
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String target, String mixin) { return false; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
