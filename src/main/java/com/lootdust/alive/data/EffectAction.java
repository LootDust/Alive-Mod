package com.lootdust.alive.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/**
 * Action applied when a threshold becomes active.
 */
public interface EffectAction {
    Codec<EffectAction> CODEC = Codec.STRING.dispatch("type", EffectAction::type, EffectAction::codecFor);

    String type();

    void apply(LivingEntity entity);

    static MapCodec<? extends EffectAction> codecFor(String type) {
        return switch (type) {
            case MobEffectAction.TYPE -> MobEffectAction.CODEC;
            default -> throw new IllegalArgumentException("Unknown effect action type: " + type);
        };
    }

    record MobEffectAction(ResourceLocation effect, int duration, int amplifier) implements EffectAction {
        public static final String TYPE = "alive:mob_effect";
        public static final MapCodec<MobEffectAction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("effect").forGetter(MobEffectAction::effect),
                Codec.INT.optionalFieldOf("duration", 100).forGetter(MobEffectAction::duration),
                Codec.INT.optionalFieldOf("amplifier", 0).forGetter(MobEffectAction::amplifier)
        ).apply(instance, MobEffectAction::new));

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public void apply(LivingEntity entity) {
            BuiltInRegistries.MOB_EFFECT.getHolder(effect).ifPresent(holder ->
                    entity.addEffect(new MobEffectInstance(holder, duration, amplifier)));
        }
    }
}
