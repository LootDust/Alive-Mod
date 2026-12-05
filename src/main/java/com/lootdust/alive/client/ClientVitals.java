package com.lootdust.alive.client;

import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Client-side cache of module values. Entries expire when the server stops
 * sending updates.
 */
public final class ClientVitals {
    // Matches the vanilla keep-alive disconnect timeout (30 s).
    private static final long TTL_MS = 30000L;
    private static final Map<ResourceLocation, Entry> VALUES = new HashMap<>();

    public static void set(ResourceLocation module, double value, double max) {
        if (value < 0.0D) {
            VALUES.remove(module);
            return;
        }
        VALUES.put(module, new Entry(value, max, System.currentTimeMillis()));
    }

    public static Entry get(ResourceLocation module) {
        Entry entry = VALUES.get(module);
        if (entry == null) {
            return null;
        }
        if (System.currentTimeMillis() - entry.time() > TTL_MS) {
            VALUES.remove(module);
            return null;
        }
        return entry;
    }

    public static void clear() {
        VALUES.clear();
    }

    public record Entry(double value, double max, long time) {
        public double ratio() {
            if (max <= 0.0D) {
                return 0.0D;
            }
            return Math.max(0.0D, Math.min(1.0D, value / max));
        }
    }

    private ClientVitals() {
    }
}
