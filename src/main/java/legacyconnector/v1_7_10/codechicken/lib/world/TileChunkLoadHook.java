package legacyconnector.v1_7_10.codechicken.lib.world;

import java.util.ArrayList;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_7_10.net.minecraftforge.event.world.ChunkEvent;

/** Tells the {@link IChunkLoadTile}s of a chunk that it was loaded, once a mod has called {@link #init()}. */
public class TileChunkLoadHook {
    private static boolean registered;

    public static synchronized void init() {
        if (!registered) MinecraftForge.EVENT_BUS.register(new TileChunkLoadHook());
        registered = true;
    }

    @SubscribeEvent
    public void onChunkLoad(ChunkEvent.Load event) {
        for (TileEntity tile : new ArrayList<>(Chunk.mcc$get$chunkTileEntityMap(event.getChunk()).values())) {
            if (tile instanceof IChunkLoadTile t) t.onChunkLoad();
        }
    }
}
