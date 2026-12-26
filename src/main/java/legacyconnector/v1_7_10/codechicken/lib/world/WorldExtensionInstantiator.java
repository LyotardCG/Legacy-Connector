package legacyconnector.v1_7_10.codechicken.lib.world;

import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk;

/** Makes a mod's extensions for worlds and chunks. */
public abstract class WorldExtensionInstantiator {
    public int instantiatorID;

    public abstract WorldExtension createWorldExtension(World world);

    public abstract ChunkExtension createChunkExtension(Chunk chunk, WorldExtension world);

    public WorldExtension getExtension(World world) {
        return WorldExtensionManager.getWorldExtension(world, instantiatorID);
    }
}
