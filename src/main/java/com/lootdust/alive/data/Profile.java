package com.lootdust.alive.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

import java.util.List;

/**
 * Datapack definition binding a set of modules to matching entities.
 */
public record Profile(
        int schemaVersion,
        int priority,
        List<ResourceLocation> entities,
        List<ResourceLocation> modules
) {
    public static final Codec<Profile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("schema_version", 1).forGetter(Profile::schemaVersion),
            Codec.INT.optionalFieldOf("priority", 100).forGetter(Profile::priority),
            ResourceLocation.CODEC.listOf().optionalFieldOf("entities", List.of()).forGetter(Profile::entities),
            ResourceLocation.CODEC.listOf().fieldOf("modules").forGetter(Profile::modules)
    ).apply(instance, Profile::new));

    public boolean matches(Entity entity) {
        if (entities.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return entities.contains(id);
    }
}
