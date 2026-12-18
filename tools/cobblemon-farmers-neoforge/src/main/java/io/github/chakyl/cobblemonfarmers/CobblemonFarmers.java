package io.github.chakyl.cobblemonfarmers;

import com.mojang.logging.LogUtils;
import io.github.chakyl.cobblemonfarmers.registry.CobblemonFarmersRegistery;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * NeoForge 1.21.1 port of Cobblemon Farmers by Chakyl (MIT licensed).
 */
@Mod(CobblemonFarmers.MODID)
public class CobblemonFarmers {
    public static final String MODID = "cobblemon_farmers";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static boolean GROWTH_EDITION_INSTALLED = false;

    public CobblemonFarmers(IEventBus modEventBus, ModContainer container) {
        CobblemonFarmersRegistery.register(modEventBus);
    }
}
