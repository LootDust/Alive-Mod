package com.lootdust.alive;

import com.lootdust.alive.data.AliveDataMaps;
import com.lootdust.alive.data.EffectDefinition;
import com.lootdust.alive.data.ModuleDefinition;
import com.lootdust.alive.data.Profile;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Registers Alive's datapack registries, data maps and reports load counts.
 */
public final class AliveDataEvents {
    @SubscribeEvent
    public static void registerDataPackRegistries(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(AliveRegistries.MODULE, ModuleDefinition.CODEC);
        event.dataPackRegistry(AliveRegistries.PROFILE, Profile.CODEC);
        event.dataPackRegistry(AliveRegistries.EFFECT, EffectDefinition.CODEC);
    }

    @SubscribeEvent
    public static void registerDataMaps(RegisterDataMapTypesEvent event) {
        event.register(AliveDataMaps.CONSUME);
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        logRegistry(event.getServer());
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) {
            return;
        }
        logRegistry(event.getPlayerList().getServer());
    }

    private static void logRegistry(MinecraftServer server) {
        var modules = server.registryAccess().registry(AliveRegistries.MODULE).orElse(null);
        var profiles = server.registryAccess().registry(AliveRegistries.PROFILE).orElse(null);
        if (modules == null || profiles == null) {
            return;
        }
        var effects = server.registryAccess().registry(AliveRegistries.EFFECT).orElse(null);
        AliveMod.LOGGER.info("Alive datapacks loaded: {} module(s), {} profile(s), {} effect(s)",
                modules.keySet().size(), profiles.keySet().size(),
                effects == null ? 0 : effects.keySet().size());
    }

    private AliveDataEvents() {
    }
}
