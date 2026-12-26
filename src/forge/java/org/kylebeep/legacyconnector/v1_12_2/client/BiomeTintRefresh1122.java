package org.kylebeep.legacyconnector.v1_12_2.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import org.kylebeep.legacyconnector.v1_12_2.bridge.BiomeClimate1122;

/** Redraws the terrain when a 1.12.2 mod changed the biome colours: the modern client keeps a biome tint cache that 1.12.2 did not have. */
public final class BiomeTintRefresh1122 {
    private static ClientLevel known;
    private static int shown;
    private static int wait;

    private BiomeTintRefresh1122() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) tick(Minecraft.getInstance());
        });
    }

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            known = null;
            return;
        }
        if (mc.level == known && --wait > 0) return;
        int now = BiomeClimate1122.fingerprint(mc.level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME));
        boolean changed = mc.level == known && now != shown;
        known = mc.level;
        shown = now;
        // shortcut: a colour that never stops changing is redrawn once a minute, shorten it if a mod animates its biomes
        wait = changed ? 1200 : 20;
        if (!changed) return;
        mc.level.clearTintCaches();
        int r = mc.options.getEffectiveRenderDistance() + 1;
        var at = mc.player.chunkPosition();
        for (int x = at.x - r; x <= at.x + r; x++) {
            for (int z = at.z - r; z <= at.z + r; z++) {
                for (int y = mc.level.getMinSection(); y < mc.level.getMaxSection(); y++) mc.levelRenderer.setSectionDirty(x, y, z);
            }
        }
    }
}
