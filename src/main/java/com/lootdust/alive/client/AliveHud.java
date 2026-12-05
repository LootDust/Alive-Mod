package com.lootdust.alive.client;

import com.lootdust.alive.AliveMod;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * Thirst bar drawn above the air bar.
 */
public final class AliveHud {
    private static final ResourceLocation THIRST = ResourceLocation.fromNamespaceAndPath(AliveMod.MODID, "thirst");
    private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(AliveMod.MODID, "thirst_bar");
    private static final int ICONS = 10;
    private static final int ICON_SIZE = 8;
    private static final int ICON_GAP = 8;

    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.AIR_LEVEL, LAYER, AliveHud::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui
                || minecraft.player.isCreative() || minecraft.player.isSpectator()) {
            return;
        }
        ClientVitals.Entry entry = ClientVitals.get(THIRST);
        if (entry == null) {
            return;
        }

        int right = graphics.guiWidth() / 2 + 91;
        int y = graphics.guiHeight() - 59;
        int filled = (int) Math.round(entry.ratio() * ICONS);

        for (int i = 0; i < ICONS; i++) {
            int x = right - i * ICON_GAP - ICON_SIZE - 1;
            drawDrop(graphics, x, y, i < filled);
        }
    }

    private static void drawDrop(GuiGraphics graphics, int x, int y, boolean full) {
        int color = full ? 0xFF3FA9F5 : 0xFF555555;
        graphics.fill(x + 3, y, x + 5, y + 1, color);
        graphics.fill(x + 2, y + 1, x + 6, y + 3, color);
        graphics.fill(x + 1, y + 3, x + 7, y + 5, color);
        graphics.fill(x + 2, y + 5, x + 6, y + 7, color);
        graphics.fill(x + 3, y + 7, x + 5, y + 8, color);
    }

    private AliveHud() {
    }
}
