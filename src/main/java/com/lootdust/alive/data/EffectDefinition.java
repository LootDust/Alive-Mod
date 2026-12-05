package com.lootdust.alive.data;

import com.lootdust.alive.expression.ValueExpr;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Locale;

/**
 * Environment-driven module modifier.
 *
 * <p>Applied every tick while the condition holds.</p>
 */
public record EffectDefinition(
        int schemaVersion,
        int priority,
        Condition condition,
        List<Modifier> modifiers
) {
    public static final Codec<EffectDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("schema_version", 1).forGetter(EffectDefinition::schemaVersion),
            Codec.INT.optionalFieldOf("priority", 100).forGetter(EffectDefinition::priority),
            Condition.CODEC.fieldOf("condition").forGetter(EffectDefinition::condition),
            Modifier.CODEC.listOf().fieldOf("modifiers").forGetter(EffectDefinition::modifiers)
    ).apply(instance, EffectDefinition::new));

    public record Modifier(ResourceLocation module, Op op, ValueExpr value) {
        public static final Codec<Modifier> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("module").forGetter(Modifier::module),
                Op.CODEC.fieldOf("op").forGetter(Modifier::op),
                ValueExpr.CODEC.fieldOf("value").forGetter(Modifier::value)
        ).apply(instance, Modifier::new));
    }

    public enum Op {
        ADD,
        MULTIPLY,
        SET;

        public static final Codec<Op> CODEC = Codec.STRING.xmap(
                name -> Op.valueOf(name.toUpperCase(Locale.ROOT)),
                op -> op.name().toLowerCase(Locale.ROOT));
    }
}
