package com.lootdust.alive.command;

import com.lootdust.alive.AliveMod;
import com.lootdust.alive.AliveRegistries;
import com.lootdust.alive.data.ModuleDefinition;
import com.lootdust.alive.data.Profile;
import com.lootdust.alive.expression.ExprContext;
import com.lootdust.alive.network.ClientboundVitalsPayload;
import com.lootdust.alive.state.AliveState;
import com.lootdust.alive.state.AliveTicker;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * {@code /alive} command tree.
 */
public final class AliveCommand {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("alive")
                .then(Commands.literal("module")
                        .then(Commands.literal("list").executes(source -> list(source.getSource()))))
                .then(Commands.literal("get")
                        .executes(source -> get(source.getSource(), false))
                        .then(Commands.literal("all").executes(source -> get(source.getSource(), true))))
                .then(Commands.literal("set")
                        .then(Commands.argument("module", ResourceLocationArgument.id())
                                .suggests(AliveCommand::suggestModules)
                                .then(Commands.argument("value", DoubleArgumentType.doubleArg(0.0D))
                                        .executes(source -> set(source.getSource(),
                                                ResourceLocationArgument.getId(source, "module"),
                                                DoubleArgumentType.getDouble(source, "value"))))))
                .then(Commands.literal("prune").executes(source -> prune(source.getSource())))
                .then(Commands.literal("reset").executes(source -> reset(source.getSource())))
                .then(Commands.literal("simulate")
                        .then(Commands.argument("ticks", IntegerArgumentType.integer(1, 10000))
                                .executes(source -> simulate(source.getSource(),
                                        IntegerArgumentType.getInteger(source, "ticks")))))
                .then(Commands.literal("export").executes(source -> export(source.getSource())))
                .then(Commands.literal("tick")
                        .then(Commands.literal("freeze")
                                .executes(source -> tickFreeze(source.getSource(), true,
                                        List.of(source.getSource().getPlayerOrException())))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(source -> tickFreeze(source.getSource(), true,
                                                EntityArgument.getPlayers(source, "targets")))))
                        .then(Commands.literal("unfreeze")
                                .executes(source -> tickFreeze(source.getSource(), false,
                                        List.of(source.getSource().getPlayerOrException())))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(source -> tickFreeze(source.getSource(), false,
                                                EntityArgument.getPlayers(source, "targets")))))
                        .then(Commands.literal("step")
                                .then(Commands.argument("ticks", IntegerArgumentType.integer(1))
                                        .executes(source -> tickStep(source.getSource(),
                                                IntegerArgumentType.getInteger(source, "ticks"))))
                                .then(Commands.literal("stop")
                                        .executes(source -> tickStepStop(source.getSource()))))
                        .then(Commands.literal("sprint")
                                .then(Commands.argument("ticks", IntegerArgumentType.integer(1))
                                        .executes(source -> tickSprint(source.getSource(),
                                                IntegerArgumentType.getInteger(source, "ticks"))))))
                .then(Commands.literal("trace").executes(source -> trace(source.getSource())))
                .then(Commands.literal("refresh").executes(source -> refresh(source.getSource())))
                .then(Commands.literal("validate").executes(source -> validate(source.getSource()))));
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable(key, args);
    }

    private static CompletableFuture<Suggestions> suggestModules(CommandContext<CommandSourceStack> context,
                                                                 SuggestionsBuilder builder) {
        var modules = context.getSource().registryAccess().registry(AliveRegistries.MODULE).orElse(null);
        if (modules != null) {
            for (ResourceLocation id : modules.keySet()) {
                builder.suggest(id.toString());
            }
        }
        return builder.buildFuture();
    }

    private static int set(CommandSourceStack source, ResourceLocation module, double value)
            throws CommandSyntaxException {
        var registry = source.registryAccess().registry(AliveRegistries.MODULE).orElse(null);
        if (registry == null || !registry.containsKey(module)) {
            source.sendFailure(tr("alive.command.error.unknown_module", module.toString()));
            return 0;
        }
        ServerPlayer player = source.getPlayerOrException();
        AliveState state = player.getData(AliveMod.STATE);
        AliveState.ModuleValues previous = state.get(module);
        double max = previous == null ? value : previous.max();
        double clamped = Math.max(0.0D, Math.min(max, value));
        state.put(module, new AliveState.ModuleValues(clamped, max, 0.0D));
        PacketDistributor.sendToPlayer(player, new ClientboundVitalsPayload(module, clamped, max));
        source.sendSuccess(() -> tr("alive.command.set.result", module.toString(), fmt(clamped), fmt(max)), false);
        return 1;
    }

    private static int get(CommandSourceStack source, boolean all) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AliveState state = player.getData(AliveMod.STATE);

        if (all) {
            Map<ResourceLocation, AliveState.ModuleValues> modules = state.modules();
            if (modules.isEmpty()) {
                source.sendSuccess(() -> tr("alive.command.get.all_empty"), false);
                return 0;
            }
            for (Map.Entry<ResourceLocation, AliveState.ModuleValues> entry : modules.entrySet()) {
                AliveState.ModuleValues values = entry.getValue();
                source.sendSuccess(() -> tr("alive.command.get.line",
                        entry.getKey().toString(), fmt(values.value()), fmt(values.max())), false);
            }
            return modules.size();
        }

        var profiles = source.registryAccess().registry(AliveRegistries.PROFILE).orElse(null);
        if (profiles == null) {
            source.sendFailure(tr("alive.command.error.profile_registry_unavailable"));
            return 0;
        }
        Profile profile = AliveTicker.findProfile(profiles, player);
        if (profile == null) {
            source.sendSuccess(() -> tr("alive.command.get.empty"), false);
            return 0;
        }

        int shown = 0;
        for (ResourceLocation moduleId : profile.modules()) {
            AliveState.ModuleValues values = state.get(moduleId);
            if (values == null) {
                continue;
            }
            source.sendSuccess(() -> tr("alive.command.get.line",
                    moduleId.toString(), fmt(values.value()), fmt(values.max())), false);
            shown++;
        }
        return shown;
    }

    private static int trace(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AliveState state = player.getData(AliveMod.STATE);
        var profiles = source.registryAccess().registry(AliveRegistries.PROFILE).orElse(null);
        var modules = source.registryAccess().registry(AliveRegistries.MODULE).orElse(null);
        if (profiles == null || modules == null) {
            source.sendFailure(tr("alive.command.error.registries_unavailable"));
            return 0;
        }
        Profile profile = AliveTicker.findProfile(profiles, player);
        if (profile == null) {
            source.sendSuccess(() -> tr("alive.command.get.empty"), false);
            return 0;
        }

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
        ExprContext ctx = new ExprContext(vars);

        int shown = 0;
        for (ResourceLocation moduleId : profile.modules()) {
            AliveState.ModuleValues values = state.get(moduleId);
            ModuleDefinition definition = modules.get(moduleId);
            if (values == null || definition == null) {
                continue;
            }
            source.sendSuccess(() -> tr("alive.command.trace.line",
                    moduleId.toString(), fmt(values.value()), fmt(values.max()),
                    fmt(values.ratio() * 100.0D)), false);
            for (ModuleDefinition.Threshold threshold : definition.thresholds()) {
                boolean active = threshold.when().eval(ctx) != 0.0D;
                source.sendSuccess(() -> tr("alive.command.trace.threshold",
                        threshold.id(), tr(active
                                ? "alive.command.trace.active"
                                : "alive.command.trace.inactive")), false);
            }
            shown++;
        }
        return shown;
    }

    private static int refresh(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AliveState state = player.getData(AliveMod.STATE);
        var profiles = source.registryAccess().registry(AliveRegistries.PROFILE).orElse(null);
        var modules = source.registryAccess().registry(AliveRegistries.MODULE).orElse(null);
        if (profiles == null || modules == null) {
            source.sendFailure(tr("alive.command.error.registries_unavailable"));
            return 0;
        }
        Profile profile = AliveTicker.findProfile(profiles, player);
        int reset = profile == null ? 0 : resetEnabled(state, profile, modules);
        state.setLastModules(Set.of());
        int total = reset;
        source.sendSuccess(() -> tr("alive.command.refresh.result", total), false);
        return reset;
    }

    private static int prune(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AliveState state = player.getData(AliveMod.STATE);
        var profiles = source.registryAccess().registry(AliveRegistries.PROFILE).orElse(null);
        Profile profile = profiles == null ? null : AliveTicker.findProfile(profiles, player);
        Set<ResourceLocation> allowed = profile == null ? Set.of() : Set.copyOf(profile.modules());

        int removed = 0;
        for (ResourceLocation id : state.modules().keySet()) {
            if (!allowed.contains(id)) {
                state.remove(id);
                removed++;
            }
        }
        state.setLastModules(Set.of());

        int total = removed;
        source.sendSuccess(() -> tr("alive.command.prune.result", total), false);
        return removed;
    }

    private static int reset(CommandSourceStack source) throws CommandSyntaxException {
        int removed = prune(source);
        int reset = refresh(source);
        return removed + reset > 0 ? 1 : 0;
    }

    private static int simulate(CommandSourceStack source, int ticks) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AliveState state = player.getData(AliveMod.STATE);
        if (player.isCreative() || player.isSpectator()) {
            for (Map.Entry<ResourceLocation, AliveState.ModuleValues> entry : state.modules().entrySet()) {
                AliveState.ModuleValues values = entry.getValue();
                source.sendSuccess(() -> tr("alive.command.simulate.frozen",
                        entry.getKey().toString(), fmt(values.value()), fmt(values.max())), false);
            }
            return 1;
        }
        var profiles = source.registryAccess().registry(AliveRegistries.PROFILE).orElse(null);
        var modules = source.registryAccess().registry(AliveRegistries.MODULE).orElse(null);
        if (profiles == null || modules == null) {
            source.sendFailure(tr("alive.command.error.registries_unavailable"));
            return 0;
        }
        Profile profile = AliveTicker.findProfile(profiles, player);
        if (profile == null) {
            source.sendSuccess(() -> tr("alive.command.get.empty"), false);
            return 0;
        }

        Map<ResourceLocation, Double> values = new HashMap<>();
        Map<ResourceLocation, Double> maxes = new HashMap<>();
        for (ResourceLocation moduleId : profile.modules()) {
            AliveState.ModuleValues stored = state.get(moduleId);
            if (stored != null) {
                values.put(moduleId, stored.value());
                maxes.put(moduleId, stored.max());
            }
        }

        for (int t = 0; t < ticks; t++) {
            Map<String, Double> vars = new HashMap<>();
            for (Map.Entry<ResourceLocation, Double> entry : values.entrySet()) {
                String base = entry.getKey().getPath();
                double value = entry.getValue();
                double max = maxes.getOrDefault(entry.getKey(), value);
                vars.put(base + ".value", value);
                vars.put(base + ".max", max);
                vars.put(base + ".ratio", max <= 0.0D ? 0.0D : value / max);
            }
            ExprContext ctx = new ExprContext(vars);

            for (ResourceLocation moduleId : profile.modules()) {
                ModuleDefinition definition = modules.get(moduleId);
                if (definition == null || !values.containsKey(moduleId)) {
                    continue;
                }
                double max = definition.max().eval(ctx);
                maxes.put(moduleId, max);
                double value = values.get(moduleId) - definition.decay().eval(ctx);
                values.put(moduleId, Math.max(0.0D, Math.min(max, value)));
            }
        }

        for (Map.Entry<ResourceLocation, Double> entry : values.entrySet()) {
            double value = entry.getValue();
            double max = maxes.getOrDefault(entry.getKey(), 0.0D);
            source.sendSuccess(() -> tr("alive.command.simulate.line",
                    entry.getKey().toString(), fmt(value), fmt(max), ticks), false);
        }
        return 1;
    }

    private static int tickFreeze(CommandSourceStack source, boolean freeze, Collection<ServerPlayer> players) {
        int count = 0;
        for (ServerPlayer player : players) {
            if (player.isCreative() || player.isSpectator()) {
                continue;
            }
            player.getData(AliveMod.STATE).setPaused(freeze);
            count++;
        }
        int total = count;
        source.sendSuccess(() -> tr(freeze
                ? "alive.command.tick.freeze"
                : "alive.command.tick.unfreeze", total), false);
        return count;
    }

    private static int tickStep(CommandSourceStack source, int ticks) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AliveState state = player.getData(AliveMod.STATE);
        if (!state.isPaused()) {
            source.sendFailure(tr("alive.command.error.not_frozen"));
            return 0;
        }
        state.setStepInitial(ticks);
        state.setStepRemaining(ticks);
        source.sendSuccess(() -> tr("alive.command.tick.step", ticks), false);
        return 1;
    }

    private static int tickSprint(CommandSourceStack source, int ticks) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AliveState state = player.getData(AliveMod.STATE);
        var profiles = source.registryAccess().registry(AliveRegistries.PROFILE).orElse(null);
        var modules = source.registryAccess().registry(AliveRegistries.MODULE).orElse(null);
        if (profiles == null || modules == null) {
            source.sendFailure(tr("alive.command.error.registries_unavailable"));
            return 0;
        }
        Profile profile = AliveTicker.findProfile(profiles, player);
        if (profile == null) {
            source.sendSuccess(() -> tr("alive.command.get.empty"), false);
            return 0;
        }

        Map<ResourceLocation, Double> values = new HashMap<>();
        Map<ResourceLocation, Double> maxes = new HashMap<>();
        for (ResourceLocation moduleId : profile.modules()) {
            AliveState.ModuleValues stored = state.get(moduleId);
            if (stored != null) {
                values.put(moduleId, stored.value());
                maxes.put(moduleId, stored.max());
            }
        }

        for (int t = 0; t < ticks; t++) {
            Map<String, Double> vars = new HashMap<>();
            for (Map.Entry<ResourceLocation, Double> entry : values.entrySet()) {
                String base = entry.getKey().getPath();
                double value = entry.getValue();
                double max = maxes.getOrDefault(entry.getKey(), value);
                vars.put(base + ".value", value);
                vars.put(base + ".max", max);
                vars.put(base + ".ratio", max <= 0.0D ? 0.0D : value / max);
            }
            ExprContext ctx = new ExprContext(vars);

            for (ResourceLocation moduleId : profile.modules()) {
                ModuleDefinition definition = modules.get(moduleId);
                if (definition == null || !values.containsKey(moduleId)) {
                    continue;
                }
                double max = definition.max().eval(ctx);
                maxes.put(moduleId, max);
                double value = values.get(moduleId) - definition.decay().eval(ctx);
                values.put(moduleId, Math.max(0.0D, Math.min(max, value)));
            }
        }

        for (Map.Entry<ResourceLocation, Double> entry : values.entrySet()) {
            double value = entry.getValue();
            double max = maxes.getOrDefault(entry.getKey(), 0.0D);
            state.put(entry.getKey(), new AliveState.ModuleValues(value, max, 0.0D));
            PacketDistributor.sendToPlayer(player, new ClientboundVitalsPayload(entry.getKey(), value, max));
        }
        state.setLastModules(Set.of());
        source.sendSuccess(() -> tr("alive.command.tick.sprint", ticks), false);
        return 1;
    }

    private static int tickStepStop(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AliveState state = player.getData(AliveMod.STATE);
        int total = state.stepInitial();
        int remaining = state.stepRemaining();
        int done = total - remaining;
        state.setStepRemaining(0);
        source.sendSuccess(() -> tr("alive.command.tick.step_stop", done, remaining), false);
        return 1;
    }

    private static int export(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AliveState state = player.getData(AliveMod.STATE);
        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<ResourceLocation, AliveState.ModuleValues> entry : state.modules().entrySet()) {
            if (!first) {
                json.append(',');
            }
            first = false;
            json.append('"').append(entry.getKey()).append("\":{\"value\":")
                    .append(String.format(java.util.Locale.ROOT, "%.4f", entry.getValue().value()))
                    .append(",\"max\":")
                    .append(String.format(java.util.Locale.ROOT, "%.4f", entry.getValue().max()))
                    .append('}');
        }
        json.append('}');
        source.sendSuccess(() -> Component.literal(json.toString()), false);
        return state.modules().size();
    }

    private static int resetEnabled(AliveState state, Profile profile, Registry<ModuleDefinition> modules) {
        int reset = 0;
        for (ResourceLocation moduleId : profile.modules()) {
            ModuleDefinition definition = modules.get(moduleId);
            if (definition == null) {
                continue;
            }
            double max = definition.max().eval(ExprContext.EMPTY);
            double initial = definition.initial().eval(ExprContext.EMPTY);
            state.put(moduleId, new AliveState.ModuleValues(
                    Math.max(0.0D, Math.min(max, initial)), max, 0.0D));
            reset++;
        }
        return reset;
    }

    private static int list(CommandSourceStack source) {
        var modules = source.getServer().registryAccess().registry(AliveRegistries.MODULE).orElse(null);
        if (modules == null) {
            source.sendFailure(tr("alive.command.error.module_registry_unavailable"));
            return 0;
        }
        int size = modules.keySet().size();
        source.sendSuccess(() -> tr("alive.command.module.list.header", size), false);
        for (ResourceLocation id : modules.keySet()) {
            ModuleDefinition definition = modules.get(id);
            source.sendSuccess(() -> tr("alive.command.module.list.entry",
                    id.toString(), definition.schemaVersion()), false);
        }
        return size;
    }

    private static int validate(CommandSourceStack source) {
        var modules = source.getServer().registryAccess().registry(AliveRegistries.MODULE).orElse(null);
        var profiles = source.getServer().registryAccess().registry(AliveRegistries.PROFILE).orElse(null);
        if (modules == null || profiles == null) {
            source.sendFailure(tr("alive.command.error.registries_unavailable"));
            return 0;
        }
        int problems = 0;
        for (var profile : profiles) {
            for (ResourceLocation moduleId : profile.modules()) {
                if (modules.get(moduleId) == null) {
                    problems++;
                    source.sendFailure(tr("alive.command.validate.problem",
                            profile.toString(), moduleId.toString()));
                }
            }
        }
        int total = problems;
        int size = modules.keySet().size();
        source.sendSuccess(() -> tr("alive.command.validate.result", size, total), false);
        return problems;
    }

    private static String fmt(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    private AliveCommand() {
    }
}
