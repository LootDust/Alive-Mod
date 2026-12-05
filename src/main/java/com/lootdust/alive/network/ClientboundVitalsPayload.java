package com.lootdust.alive.network;

import com.lootdust.alive.AliveMod;
import com.lootdust.alive.client.ClientVitals;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to client module value update.
 */
public record ClientboundVitalsPayload(ResourceLocation module, double value, double max)
        implements CustomPacketPayload {
    public static final Type<ClientboundVitalsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AliveMod.MODID, "vitals"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundVitalsPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ResourceLocation.STREAM_CODEC, ClientboundVitalsPayload::module,
                    ByteBufCodecs.DOUBLE, ClientboundVitalsPayload::value,
                    ByteBufCodecs.DOUBLE, ClientboundVitalsPayload::max,
                    ClientboundVitalsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ClientboundVitalsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientVitals.set(payload.module(), payload.value(), payload.max()));
    }
}
