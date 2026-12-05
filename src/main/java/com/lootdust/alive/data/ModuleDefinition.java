package com.lootdust.alive.data;

import com.lootdust.alive.expression.ValueExpr;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/**
 * Datapack definition of a single survival module.
 */
public record ModuleDefinition(
        int schemaVersion,
        ValueExpr max,
        ValueExpr decay,
        ValueExpr initial,
        List<Threshold> thresholds
) {
    public static final Codec<ModuleDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("schema_version", 1).forGetter(ModuleDefinition::schemaVersion),
            ValueExpr.CODEC.fieldOf("max").forGetter(ModuleDefinition::max),
            ValueExpr.CODEC.fieldOf("decay").forGetter(ModuleDefinition::decay),
            ValueExpr.CODEC.optionalFieldOf("initial", new ValueExpr.Constant(1.0D))
                    .forGetter(ModuleDefinition::initial),
            Threshold.CODEC.listOf().optionalFieldOf("thresholds", List.of())
                    .forGetter(ModuleDefinition::thresholds)
    ).apply(instance, ModuleDefinition::new));

    /**
     * Condition checked every tick. Non-zero {@code when} activates the threshold.
     */
    public record Threshold(String id, ValueExpr when, int cooldown, List<EffectAction> effects) {
        public static final Codec<Threshold> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("id").forGetter(Threshold::id),
                ValueExpr.CODEC.fieldOf("when").forGetter(Threshold::when),
                Codec.INT.optionalFieldOf("cooldown", 20).forGetter(Threshold::cooldown),
                EffectAction.CODEC.listOf().optionalFieldOf("effects", List.of())
                        .forGetter(Threshold::effects)
        ).apply(instance, Threshold::new));
    }
}
