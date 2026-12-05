package com.lootdust.alive;

import com.lootdust.alive.data.EffectDefinition;
import com.lootdust.alive.data.ModuleDefinition;
import com.lootdust.alive.data.Profile;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * Keys for Alive's datapack registries.
 */
public final class AliveRegistries {
    public static final ResourceKey<Registry<ModuleDefinition>> MODULE = create("module");
    public static final ResourceKey<Registry<Profile>> PROFILE = create("profile");
    public static final ResourceKey<Registry<EffectDefinition>> EFFECT = create("effect");

    private static <T> ResourceKey<Registry<T>> create(String path) {
        return ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(AliveMod.MODID, path));
    }

    private AliveRegistries() {
    }
}
