package com.lootdust.alive.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Per-entity attachment state.
 */
public final class AliveState {
    public static final Codec<AliveState> CODEC =
            Codec.unboundedMap(ResourceLocation.CODEC, ModuleValues.CODEC).xmap(
                    map -> {
                        AliveState state = new AliveState();
                        state.modules.putAll(map);
                        return state;
                    },
                    state -> Map.copyOf(state.modules));

    private final Map<ResourceLocation, ModuleValues> modules = new HashMap<>();
    private final Map<String, Integer> cooldowns = new HashMap<>();
    private Set<ResourceLocation> lastModules = Set.of();
    private boolean paused;
    private int stepInitial;
    private int stepRemaining;

    public ModuleValues get(ResourceLocation id) {
        return modules.get(id);
    }

    // Silent mutators. Callers decide whether the client needs a resync.
    public void put(ResourceLocation id, ModuleValues values) {
        modules.put(id, values);
    }

    public Map<ResourceLocation, ModuleValues> modules() {
        return Map.copyOf(modules);
    }

    public boolean remove(ResourceLocation id) {
        return modules.remove(id) != null;
    }

    public void clear() {
        modules.clear();
    }

    public int cooldown(String key) {
        return cooldowns.getOrDefault(key, 0);
    }

    public void setCooldown(String key, int ticks) {
        cooldowns.put(key, ticks);
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public int stepInitial() {
        return stepInitial;
    }

    public void setStepInitial(int value) {
        stepInitial = value;
    }

    public int stepRemaining() {
        return stepRemaining;
    }

    public void setStepRemaining(int value) {
        stepRemaining = value;
    }

    public Set<ResourceLocation> lastModules() {
        return lastModules;
    }

    public void setLastModules(Set<ResourceLocation> modules) {
        this.lastModules = modules;
    }

    public record ModuleValues(double value, double max, double buffer) {
        public static final Codec<ModuleValues> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.DOUBLE.fieldOf("value").forGetter(ModuleValues::value),
                Codec.DOUBLE.fieldOf("max").forGetter(ModuleValues::max),
                Codec.DOUBLE.optionalFieldOf("buffer", 0.0D).forGetter(ModuleValues::buffer)
        ).apply(instance, ModuleValues::new));

        public double ratio() {
            return max <= 0.0D ? 0.0D : Math.max(0.0D, Math.min(1.0D, value / max));
        }
    }
}
