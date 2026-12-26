package legacyconnector.v1_7_10.codechicken.lib.world;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import legacyconnector.v1_7_10.cpw.mods.fml.common.FMLCommonHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_7_10.cpw.mods.fml.common.gameevent.TickEvent;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.EmptyChunk;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_7_10.net.minecraftforge.event.world.ChunkDataEvent;
import legacyconnector.v1_7_10.net.minecraftforge.event.world.ChunkEvent;
import legacyconnector.v1_7_10.net.minecraftforge.event.world.ChunkWatchEvent;
import legacyconnector.v1_7_10.net.minecraftforge.event.world.WorldEvent;
import org.kylebeep.legacyconnector.core.ReadyChunks;

/** Keeps the extensions of the registered mods for each world and its chunks, and passes the game's events on to them. */
public class WorldExtensionManager {
    /** Ticks between two looks for extensions whose chunk is gone. */
    private static final int SWEEP_INTERVAL = 100;

    private static final List<WorldExtensionInstantiator> INSTANTIATORS = new CopyOnWriteArrayList<>();
    private static final Map<World, WorldExtension[]> WORLDS = new ConcurrentHashMap<>();

    public static synchronized void registerWorldExtension(WorldExtensionInstantiator init) {
        if (INSTANTIATORS.isEmpty()) {
            WorldExtensionEventHandler handler = new WorldExtensionEventHandler();
            MinecraftForge.EVENT_BUS.register(handler);
            FMLCommonHandler.instance().bus().register(handler);
        }
        init.instantiatorID = INSTANTIATORS.size();
        INSTANTIATORS.add(init);
    }

    public static WorldExtension getWorldExtension(World world, int instantiatorID) {
        return extensions(world)[instantiatorID];
    }

    /** The world's extensions, made when first asked for. */
    private static WorldExtension[] extensions(World world) {
        WorldExtension[] known = WORLDS.get(world);
        if (known != null) return known;
        WorldExtension[] made;
        synchronized (WorldExtensionManager.class) {
            known = WORLDS.get(world);
            if (known != null) return known;
            made = INSTANTIATORS.stream().map(i -> i.createWorldExtension(world)).toArray(WorldExtension[]::new);
            WORLDS.put(world, made);
        }
        for (WorldExtension e : made) e.load();
        return made;
    }

    private static void ifKnown(World world, Consumer<WorldExtension> action) {
        WorldExtension[] known = world == null ? null : WORLDS.get(world);
        if (known != null) for (WorldExtension e : known) action.accept(e);
    }

    /** Makes the chunk's extensions where they are missing or left from before it was unloaded. */
    private static WorldExtension[] withChunk(World world, Chunk chunk) {
        WorldExtension[] all = extensions(world);
        for (int i = 0; i < all.length; i++) {
            if (!all[i].containsChunk(chunk)) all[i].addChunk(INSTANTIATORS.get(i).createChunkExtension(chunk, all[i]));
        }
        return all;
    }

    private static boolean held(ChunkExtension e) {
        return e.world.world.mcc$level() instanceof net.minecraft.server.level.ServerLevel level
                && ReadyChunks.holder(level, e.coord.chunkXPos, e.coord.chunkZPos) != null;
    }

    public static class WorldExtensionEventHandler {
        private int ticks;

        @SubscribeEvent
        public void onChunkDataLoad(ChunkDataEvent.Load event) {
            for (WorldExtension e : withChunk(event.world, event.getChunk())) e.loadChunkData(event.getChunk(), event.getData());
        }

        @SubscribeEvent
        public void onChunkDataSave(ChunkDataEvent.Save event) {
            Chunk chunk = event.getChunk();
            ifKnown(event.world, e -> {
                e.saveChunkData(chunk, event.getData());
                if (e.mcc$unloaded(chunk)) e.remChunk(chunk);
            });
        }

        @SubscribeEvent
        public void onChunkLoad(ChunkEvent.Load event) {
            for (WorldExtension e : withChunk(event.world, event.getChunk())) e.loadChunk(event.getChunk());
        }

        /** On the server the extension stays until the chunk is saved, which follows. */
        @SubscribeEvent
        public void onChunkUnLoad(ChunkEvent.Unload event) {
            Chunk chunk = event.getChunk();
            if (chunk instanceof EmptyChunk) return;
            ifKnown(event.world, e -> {
                e.unloadChunk(chunk);
                if (event.world.isRemote) e.remChunk(chunk);
            });
        }

        @SubscribeEvent
        public void onWorldLoad(WorldEvent.Load event) {
            extensions(event.world);
        }

        @SubscribeEvent
        public void onWorldSave(WorldEvent.Save event) {
            ifKnown(event.world, WorldExtension::save);
        }

        @SubscribeEvent
        public void onWorldUnLoad(WorldEvent.Unload event) {
            ifKnown(event.world, WorldExtension::unload);
            WORLDS.remove(event.world);
        }

        @SubscribeEvent
        public void onChunkWatch(ChunkWatchEvent.Watch event) {
            World world = legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$worldObj(event.player);
            Chunk chunk = world.getChunkFromChunkCoords(event.chunk.chunkXPos, event.chunk.chunkZPos);
            ifKnown(world, e -> e.watchChunk(chunk, event.player));
        }

        @SubscribeEvent
        public void onChunkUnWatch(ChunkWatchEvent.UnWatch event) {
            World world = legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$worldObj(event.player);
            Chunk chunk = world.getChunkFromChunkCoords(event.chunk.chunkXPos, event.chunk.chunkZPos);
            ifKnown(world, e -> e.unwatchChunk(chunk, event.player));
        }

        @SubscribeEvent
        public void clientTick(TickEvent.ClientTickEvent event) {
            tick(Minecraft.mcc$get$theWorld(Minecraft.getMinecraft()), event.phase);
        }

        @SubscribeEvent
        public void serverTick(TickEvent.WorldTickEvent event) {
            if (event.world.isRemote) return;
            extensions(event.world);
            tick(event.world, event.phase);
            if (event.phase == TickEvent.Phase.END && ++ticks % SWEEP_INTERVAL == 0) {
                for (World world : WORLDS.keySet()) if (!world.isRemote) ifKnown(world, e -> e.mcc$sweep(WorldExtensionManager::held));
            }
        }

        private static void tick(World world, TickEvent.Phase phase) {
            ifKnown(world, phase == TickEvent.Phase.START ? WorldExtension::preTick : WorldExtension::postTick);
        }
    }
}
