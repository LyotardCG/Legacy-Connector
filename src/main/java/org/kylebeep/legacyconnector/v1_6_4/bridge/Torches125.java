package org.kylebeep.legacyconnector.v1_6_4.bridge;

import legacyconnector.v1_6_4.net.minecraft.util.Ids;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneTorch;
import legacyconnector.v1_7_10.net.minecraft.block.BlockTorch;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk;

/**
 * The block writes with metadata of Minecraft 1.2.5 and 1.3.2 mods (the loader's {@code Torches125Pass} sends their call sites here instead of {@link Redirects147}).
 * {@code BlockTorch.onBlockAdded} of both picked a wall (west, east, north, south, floor) for every torch written, whatever its metadata; from 1.4.7 on, and
 * for the redstone torch always, only for metadata 0. So a torch is handed on without its metadata, which is what makes the 1.7.10 world pick.
 */
public final class Torches125 {
    private Torches125() {}

    /** The metadata to write: 0 for a torch that runs {@code BlockTorch}'s own {@code onBlockAdded}, else as given. */
    public static int meta(Block block, int meta) {
        if (!(block instanceof BlockTorch) || block instanceof BlockRedstoneTorch) return meta;
        boolean own = block.mcc$vanilla == null
                && org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockCore.overrides(block, "onBlockAdded", World.class, int.class, int.class, int.class);
        return own ? meta : 0;
    }

    private static int meta(int id, int meta) {
        return id <= 0 || meta == 0 ? meta : meta(Ids.block(id), meta);
    }

    public static boolean setBlockAndMetadataWithNotify(World w, int x, int y, int z, int id, int meta) {
        return Redirects147.setBlockAndMetadataWithNotify(w, x, y, z, id, meta(id, meta));
    }

    public static boolean setBlockAndMetadata(World w, int x, int y, int z, int id, int meta) {
        return Redirects147.setBlockAndMetadata(w, x, y, z, id, meta(id, meta));
    }

    public static boolean setBlockAndMetadataWithUpdate(World w, int x, int y, int z, int id, int meta, boolean updateLights) {
        return Redirects147.setBlockAndMetadataWithUpdate(w, x, y, z, id, meta(id, meta), updateLights);
    }

    public static boolean setBlockIDWithMetadata(Chunk chunk, int x, int y, int z, int id, int meta) {
        return legacyconnector.v1_6_4.facade.net.minecraft.world.chunk.Chunk.setBlockIDWithMetadata(chunk, x, y, z, id, meta(id, meta));
    }
}
