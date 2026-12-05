package com.lootdust.alive.state;

import com.lootdust.alive.AliveMod;
import com.lootdust.alive.AliveRegistries;
import com.lootdust.alive.data.EffectAction;
import com.lootdust.alive.data.EffectDefinition;
import com.lootdust.alive.data.ModuleDefinition;
import com.lootdust.alive.data.Profile;
import com.lootdust.alive.expression.ExprContext;
import com.lootdust.alive.network.ClientboundVitalsPayload;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Per-tick evaluation for matched living entities.
 *
 * <p>Order: frozen snapshot, module update, environment effects, threshold
 * check, client sync.</p>
 */
public final class AliveTicker {
    private static final int SYNC_INTERVAL = 5;

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living)) {
            return;
        }
        if (living instanceof ServerPlayer player && (player.isCreative() || player.isSpectator())) {
            return;
        }
        if (!(living.level() instanceof ServerLevel level)) {
            return;
        }

        var profiles = level.getServer().registryAccess().registry(AliveRegistries.PROFILE).orElse(null);
        var modules = level.getServer().registryAccess().registry(AliveRegistries.MODULE).orElse(null);
        if (profiles == null || modules == null) {
            return;
        }

        Profile profile = findProfile(profiles, living);
        if (profile == null) {
            return;
        }

        AliveState state = living.getData(AliveMod.STATE);
        if (state.isPaused()) {
            if (state.stepRemaining() > 0) {
                state.setStepRemaining(state.stepRemaining() - 1);
                if (state.stepRemaining() == 0 && living instanceof ServerPlayer player) {
                    player.sendSystemMessage(Component.translatable(
                            "alive.command.tick.step_complete", state.stepInitial()));
                }
            } else {
                return;
            }
        }
        ExprContext ctx = snapshot(profile, state);
        Set<ResourceLocation> current = new HashSet<>();

        for (ResourceLocation moduleId : profile.modules()) {
            current.add(moduleId);
            ModuleDefinition definition = modules.get(moduleId);
            if (definition == null) {
                continue;
            }

            AliveState.ModuleValues previous = state.get(moduleId);
            double max = definition.max().eval(ctx);
            double value = previous == null
                    ? definition.initial().eval(ctx)
                    : previous.value() - definition.decay().eval(ctx);
            value = Math.max(0.0D, Math.min(max, value));
            state.put(moduleId, new AliveState.ModuleValues(value, max, 0.0D));

            if (living instanceof ServerPlayer player && player.tickCount % SYNC_INTERVAL == 0) {
                PacketDistributor.sendToPlayer(player, new ClientboundVitalsPayload(moduleId, value, max));
            }
        }

        var effects = level.getServer().registryAccess().registry(AliveRegistries.EFFECT).orElse(null);
        if (effects != null) {
            applyEffects(living, state, effects);
        }

        ExprContext finalCtx = snapshot(profile, state);
        for (ResourceLocation moduleId : profile.modules()) {
            ModuleDefinition definition = modules.get(moduleId);
            if (definition == null) {
                continue;
            }
            applyThresholds(living, state, finalCtx, moduleId, definition);
        }

        if (living instanceof ServerPlayer player) {
            syncModuleSet(player, state, current);
        }
    }

    private static void applyEffects(LivingEntity entity, AliveState state,
                                     Registry<EffectDefinition> effects) {
        for (EffectDefinition effect : effects) {
            if (!effect.condition().test(entity)) {
                continue;
            }
            for (EffectDefinition.Modifier modifier : effect.modifiers()) {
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
            }
        }
    }

    private static void syncModuleSet(ServerPlayer player, AliveState state, Set<ResourceLocation> current) {
        Set<ResourceLocation> previous = state.lastModules();
        if (previous.equals(current)) {
            return;
        }
        for (ResourceLocation removed : previous) {
            if (!current.contains(removed)) {
                PacketDistributor.sendToPlayer(player, new ClientboundVitalsPayload(removed, -1.0D, 0.0D));
            }
        }
        for (ResourceLocation id : current) {
            AliveState.ModuleValues values = state.get(id);
            if (values != null) {
                PacketDistributor.sendToPlayer(player,
                        new ClientboundVitalsPayload(id, values.value(), values.max()));
            }
        }
        state.setLastModules(Set.copyOf(current));
    }

    private static void applyThresholds(LivingEntity entity, AliveState state, ExprContext ctx,
                                        ResourceLocation moduleId, ModuleDefinition definition) {
        for (ModuleDefinition.Threshold threshold : definition.thresholds()) {
            String key = moduleId + "/" + threshold.id();
            int remaining = state.cooldown(key);
            if (remaining > 0) {
                state.setCooldown(key, remaining - 1);
                continue;
            }
            if (threshold.when().eval(ctx) != 0.0D) {
                for (EffectAction action : threshold.effects()) {
                    action.apply(entity);
                }
                state.setCooldown(key, threshold.cooldown());
            }
        }
    }

    private static ExprContext snapshot(Profile profile, AliveState state) {
        Map<String, Double> vars = new HashMap<>();
        for (ResourceLocation moduleId : profile.modules()) {
            AliveState.ModuleValues values = state.get(moduleId);
            if (values == null) {
                continue;
            }
            String base = moduleId.getPath();
            vars.put(base + ".value", values.value());
            vars.put(base + ".max", values.max());
            vars.put(base + ".ratio", values.ratio());
        }
        return new ExprContext(vars);
    }

    public static Profile findProfile(Registry<Profile> profiles, LivingEntity entity) {
        Profile best = null;
        for (Profile profile : profiles) {
            if (profile.matches(entity) && (best == null || profile.priority() > best.priority())) {
                best = profile;
            }
        }
        return best;
    }

    private AliveTicker() {
    }
}
