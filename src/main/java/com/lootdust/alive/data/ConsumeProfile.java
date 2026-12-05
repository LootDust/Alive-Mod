package com.lootdust.alive.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/**
 * Consumable effect profile attached to items through a data map.
 */
public record ConsumeProfile(List<EffectDefinition.Modifier> modifiers) {
    public static final Codec<ConsumeProfile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            EffectDefinition.Modifier.CODEC.listOf().fieldOf("modifiers").forGetter(ConsumeProfile::modifiers)
    ).apply(instance, ConsumeProfile::new));
}
