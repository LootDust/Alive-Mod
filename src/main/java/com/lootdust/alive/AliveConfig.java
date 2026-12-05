package com.lootdust.alive;

import java.util.List;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Global switches only.
 *
 * <p>Per-entity values are deliberately not configurable here: they belong to
 * datapacks, the {@code /alive} command or KubeJS.</p>
 */
public final class AliveConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLE_DAMAGE_SYSTEM = BUILDER
            .comment("Master switch for the damage system. When false, every damage rule is ignored.")
            .define("enable_damage_system", false);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_NAMESPACES = BUILDER
            .comment("Datapack namespaces whose Alive entries are ignored at runtime.",
                    "The bundled example namespace is disabled by default.")
            .defineListAllowEmpty("disabled_namespaces", List.of("alive_example"), () -> "",
                    value -> value instanceof String);

    public static final ModConfigSpec.DoubleValue MAX_VITALITY_LOSS_PER_SECOND = BUILDER
            .comment("Upper bound on vitality lost per second. A negative value disables the cap.")
            .defineInRange("max_vitality_loss_per_second", -1.0D, -1.0D, 1024.0D);

    static final ModConfigSpec SPEC = BUILDER.build();

    private AliveConfig() {
    }
}
