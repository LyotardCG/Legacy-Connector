package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.IChunkProvider;
import legacyconnector.v1_7_10.net.minecraft.world.gen.MapGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.gen.MapGenCaves;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_7_10.net.minecraftforge.event.terraingen.InitMapGenEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A mod's generator in the place of the caves of a vanilla dimension runs after the surface; the caves themselves stay the modern game's. */
class MapGens1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        PopulationEvents1710Test.bootstrap();
    }

    /** Wraps the game's caves and puts a block and its metadata into the rock. */
    private static final class Wrapper extends MapGenBase {
        final MapGenBase parent;
        final byte[] meta;

        Wrapper(MapGenBase parent, byte[] meta) {
            this.parent = parent;
            this.meta = meta;
        }

        @Override
        public void generate(IChunkProvider provider, World world, int chunkX, int chunkZ, Block[] blocks) {
            parent.generate(provider, world, chunkX, chunkZ, blocks);
            assertSame(Blocks.stone, blocks[(16 + 2) * 256 + 10]);
            blocks[(16 + 2) * 256 + 10] = Blocks.wool;
            meta[(16 + 2) * 256 + 10] = 14;
            blocks[(16 + 3) * 256 + 12] = Blocks.bedrock;
        }
    }

    private static final class OtherCaves extends MapGenCaves {}

    public static final class Handler {
        final byte[] meta = new byte[65536];

        @SubscribeEvent
        public void caves(InitMapGenEvent e) {
            if (e.type == InitMapGenEvent.EventType.CAVE) e.newGen = new Wrapper(e.newGen, meta);
            else if (e.type == InitMapGenEvent.EventType.NETHER_CAVE) e.newGen = new OtherCaves();
        }
    }

    @Test
    void aWrapperRunsAndTheCavesStayTheGames() {
        var handler = new Handler();
        MinecraftForge.TERRAIN_GEN_BUS.register(handler);
        try {
            assertEquals(0, MapGens1710.ask(Level.NETHER).size(), "caves of another shape would be dug beside the modern ones");
            assertEquals(0, MapGens1710.ask(Level.END).size());
            var generators = MapGens1710.ask(Level.OVERWORLD);
            assertEquals(1, generators.size());
            var before = SurfaceEvent1710Test.terrain();
            var chunk = SurfaceEvent1710Test.terrain();
            var wool = net.minecraft.world.level.block.Blocks.RED_WOOL;
            handler.meta[0] = 5; // left over from the event before
            MapGens1710.run(generators, null, SurfaceEvent1710Test.world(), chunk, 2, 3, 256, handler.meta);
            var pos = new BlockPos.MutableBlockPos();
            int changed = 0;
            for (int x = 32; x < 48; x++) for (int z = 48; z < 64; z++) for (int y = -64; y < 320; y++) {
                if (chunk.getBlockState(pos.set(x, y, z)) != before.getBlockState(pos)) changed++;
            }
            assertEquals(2, changed);
            assertTrue(chunk.getBlockState(new BlockPos(33, 10, 50)).is(wool));
            assertTrue(MapGens1710.placed(wool));
            assertTrue(chunk.getBlockState(new BlockPos(33, 12, 51)).is(net.minecraft.world.level.block.Blocks.BEDROCK));
            assertFalse(MapGens1710.placed(net.minecraft.world.level.block.Blocks.BEDROCK), "the caves would open the world's floor");
            assertFalse(MapGens1710.placed(net.minecraft.world.level.block.Blocks.STONE));
        } finally {
            MinecraftForge.TERRAIN_GEN_BUS.unregister(handler);
        }
    }
}
