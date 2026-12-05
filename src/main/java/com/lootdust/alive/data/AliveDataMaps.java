package com.lootdust.alive.data;

import com.lootdust.alive.AliveMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

/**
 * Data map types owned by Alive.
 */
public final class AliveDataMaps {
    public static final DataMapType<Item, ConsumeProfile> CONSUME = DataMapType.builder(
            ResourceLocation.fromNamespaceAndPath(AliveMod.MODID, "consume"),
            Registries.ITEM,
            ConsumeProfile.CODEC
    ).build();

    private AliveDataMaps() {
    }
}
