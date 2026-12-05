package com.lootdust.alive;

import com.lootdust.alive.command.AliveCommand;
import com.lootdust.alive.consume.ConsumeHandler;
import com.lootdust.alive.network.AliveNetwork;
import com.lootdust.alive.state.AliveState;
import com.lootdust.alive.state.AliveTicker;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.slf4j.Logger;

import java.util.function.Supplier;

/**
 * Entry point for Alive.
 */
@Mod(AliveMod.MODID)
public final class AliveMod {
    public static final String MODID = "alive";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MODID);

    public static final Supplier<AttachmentType<AliveState>> STATE = ATTACHMENTS.register("state",
            () -> AttachmentType.builder(AliveState::new).serialize(AliveState.CODEC).build());

    public AliveMod(IEventBus modEventBus, ModContainer modContainer) {
        ATTACHMENTS.register(modEventBus);
        modEventBus.addListener(AliveDataEvents::registerDataPackRegistries);
        modEventBus.addListener(AliveDataEvents::registerDataMaps);
        modEventBus.addListener(AliveNetwork::register);
        NeoForge.EVENT_BUS.addListener(AliveDataEvents::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(AliveDataEvents::onServerStarted);
        NeoForge.EVENT_BUS.register(AliveTicker.class);
        NeoForge.EVENT_BUS.register(AliveCommand.class);
        NeoForge.EVENT_BUS.register(ConsumeHandler.class);
        modContainer.registerConfig(ModConfig.Type.COMMON, AliveConfig.SPEC);
        LOGGER.info("Alive (生机) initialising");
    }
}
