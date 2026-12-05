package com.lootdust.alive;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

import org.slf4j.Logger;

/**
 * Entry point for Alive.
 *
 * <p>Alive is a survival framework: it contributes mechanisms and APIs rather than
 * gameplay content. Design documents live in {@code docs/}.</p>
 */
@Mod(AliveMod.MODID)
public final class AliveMod {
    public static final String MODID = "alive";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AliveMod(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, AliveConfig.SPEC);
        LOGGER.info("Alive (生机) initialising");
    }
}
