package com.lootdust.alive;

import com.lootdust.alive.client.AliveHud;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

// Client-only entry point. Not loaded on dedicated servers.
@Mod(value = AliveMod.MODID, dist = Dist.CLIENT)
public final class AliveModClient {
    public AliveModClient(IEventBus modEventBus, ModContainer container) {
        modEventBus.addListener(AliveHud::registerGuiLayers);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
