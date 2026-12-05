package com.lootdust.alive.compat.kubejs;

import com.lootdust.alive.AliveMod;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;

/**
 * KubeJS integration entry point. Only loaded when KubeJS is present.
 */
public class AliveKubePlugin implements KubeJSPlugin {
    @Override
    public void init() {
        AliveMod.LOGGER.info("Alive KubeJS plugin initialised");
    }
}
