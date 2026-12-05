package com.lootdust.alive.expression;

import java.util.Map;

/**
 * Per-evaluation variable table. Phase 0 uses a map; Phase 1 will switch to a
 * pre-sized {@code double[]} populated from the tick snapshot.
 */
public final class ExprContext {
    public static final ExprContext EMPTY = new ExprContext(Map.of());

    private final Map<String, Double> vars;

    public ExprContext(Map<String, Double> vars) {
        this.vars = vars;
    }

    public double get(String name) {
        Double value = vars.get(name);
        return value == null ? 0.0D : value;
    }

    public Map<String, Double> vars() {
        return vars;
    }
}
