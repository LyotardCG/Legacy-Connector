package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.client.audio.ISound;
import legacyconnector.v1_7_10.net.minecraft.client.audio.SoundHandler;
import legacyconnector.v1_7_10.net.minecraft.util.ChunkCoordinates;
import net.minecraft.core.BlockPos;

/**
 * The records mods play themselves and keep in {@code RenderGlobal.mapSoundPositions}. 1.7.10's jukebox told the clients "no record" when its disc came out
 * (world effect 1005 with 0), and {@code RenderGlobal.playRecord} first stopped what the map had at the place, for no record as for another one.
 */
public final class KeptRecords1710 {
    private KeptRecords1710() {}

    /** The game's own event for a record that starts (1010) or stops (1011) at a place, on the client. */
    public static void replaced(BlockPos pos) {
        NamedRecords.play(null, pos.getX(), pos.getY(), pos.getZ());
        var renderer = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft().renderGlobal;
        Object kept = renderer == null ? null : take(renderer.mapSoundPositions, pos);
        if (kept instanceof ISound sound) SoundHandler.INSTANCE.stopSound(sound);
    }

    static Object take(Map<?, ?> playing, BlockPos pos) {
        return playing == null || playing.isEmpty() ? null : playing.remove(new ChunkCoordinates(pos.getX(), pos.getY(), pos.getZ()));
    }
}
