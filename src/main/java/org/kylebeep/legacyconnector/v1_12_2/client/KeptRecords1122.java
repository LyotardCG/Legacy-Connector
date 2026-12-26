package org.kylebeep.legacyconnector.v1_12_2.client;

import legacyconnector.v1_12_2.net.minecraft.client.audio.ISound;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;

/**
 * The records mods play themselves and keep in {@code RenderGlobal.mapSoundPositions}: 1.12.2's {@code RenderGlobal.playRecord}, which the jukebox's world
 * event 1010 reached with and without a record, first stopped what the map had at the place.
 */
public final class KeptRecords1122 {
    private KeptRecords1122() {}

    /** The game's own event for a record that starts (1010) or stops (1011) at a place, on the client. */
    public static void replaced(net.minecraft.core.BlockPos pos) {
        var mc = legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft();
        var renderer = mc == null ? null : legacyconnector.v1_12_2.net.minecraft.client.Minecraft.mcc$get$renderGlobal(mc);
        if (renderer == null) return;
        BlockPos at = new BlockPos(pos.getX(), pos.getY(), pos.getZ());
        renderer.mcc$stopRecord(at);
        if (renderer.mapSoundPositions.remove(at) instanceof ISound sound) LegacySounds1122.stop(sound);
    }
}
