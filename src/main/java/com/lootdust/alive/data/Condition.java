package com.lootdust.alive.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Environment condition for {@code alive:effect}.
 */
public interface Condition {
    Codec<Condition> CODEC = Codec.STRING.dispatch("type", Condition::type, Condition::codecFor);

    String type();

    boolean test(LivingEntity entity);

    static MapCodec<? extends Condition> codecFor(String type) {
        return switch (type) {
            case BiomeCondition.TYPE -> BiomeCondition.CODEC;
            case DimensionCondition.TYPE -> DimensionCondition.CODEC;
            default -> throw new IllegalArgumentException("Unknown condition type: " + type);
        };
    }

    record BiomeCondition(TagKey<Biome> biome) implements Condition {
        public static final String TYPE = "alive:biome";
        public static final MapCodec<BiomeCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                TagKey.hashedCodec(Registries.BIOME).fieldOf("biome").forGetter(BiomeCondition::biome)
        ).apply(instance, BiomeCondition::new));

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public boolean test(LivingEntity entity) {
            return entity.level().getBiome(entity.blockPosition()).is(biome);
        }
    }

    record DimensionCondition(ResourceKey<Level> dimension) implements Condition {
        public static final String TYPE = "alive:dimension";
        public static final MapCodec<DimensionCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(DimensionCondition::dimension)
        ).apply(instance, DimensionCondition::new));

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public boolean test(LivingEntity entity) {
            return entity.level().dimension().equals(dimension);
        }
    }
}
