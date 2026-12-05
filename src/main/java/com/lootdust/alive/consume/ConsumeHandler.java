package com.lootdust.alive.consume;

import com.lootdust.alive.AliveMod;
import com.lootdust.alive.data.AliveDataMaps;
import com.lootdust.alive.data.ConsumeProfile;
import com.lootdust.alive.data.EffectDefinition;
import com.lootdust.alive.expression.ExprContext;
import com.lootdust.alive.network.ClientboundVitalsPayload;
import com.lootdust.alive.state.AliveState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Applies data-map consumable effects when an item finishes being used.
 */
public final class ConsumeHandler {
    @SubscribeEvent
    public static void onUseItemFinish(LivingEntityUseItemEvent.Finish event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) {
            return;
        }

        ConsumeProfile profile = event.getItem().getItem().builtInRegistryHolder().getData(AliveDataMaps.CONSUME);
        if (profile == null) {
            return;
        }

        AliveState state = entity.getData(AliveMod.STATE);
        for (EffectDefinition.Modifier modifier : profile.modifiers()) {
            AliveState.ModuleValues values = state.get(modifier.module());
            if (values == null) {
                continue;
            }
            double delta = modifier.value().eval(ExprContext.EMPTY);
            double next = switch (modifier.op()) {
                case ADD -> values.value() + delta;
                case MULTIPLY -> values.value() * delta;
                case SET -> delta;
            };
            next = Math.max(0.0D, Math.min(values.max(), next));
            state.put(modifier.module(), new AliveState.ModuleValues(next, values.max(), 0.0D));

            if (entity instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayer(player,
                        new ClientboundVitalsPayload(modifier.module(), next, values.max()));
            }
        }
    }

    private ConsumeHandler() {
    }
}
