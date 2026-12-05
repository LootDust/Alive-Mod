package com.lootdust.alive.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Payload registration.
 */
public final class AliveNetwork {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(ClientboundVitalsPayload.TYPE, ClientboundVitalsPayload.STREAM_CODEC,
                ClientboundVitalsPayload::handle);
    }

    private AliveNetwork() {
    }
}
