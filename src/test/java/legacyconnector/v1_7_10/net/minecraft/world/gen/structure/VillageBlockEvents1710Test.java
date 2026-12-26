package legacyconnector.v1_7_10.net.minecraft.world.gen.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Event;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.biome.WorldChunkManager;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_7_10.net.minecraftforge.event.terraingen.BiomeEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge asked BiomeEvent.GetVillageBlockID and GetVillageBlockMeta for every block of a village; both decide with the result DENY. */
class VillageBlockEvents1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final class OneBiome extends WorldChunkManager {
        private final BiomeGenBase biome;

        OneBiome(BiomeGenBase biome) {
            this.biome = biome;
        }

        @Override
        public BiomeGenBase getBiomeGenAt(int x, int z) {
            return biome;
        }
    }

    private static final class Hut extends StructureVillagePieces.Village {
        final List<String> placed = new ArrayList<>();

        Hut(BiomeGenBase biome) {
            super(new StructureVillagePieces.Start(new OneBiome(biome), 0, new Random(1), 0, 0, new ArrayList<>(), 0), 0);
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            return true;
        }

        @Override
        public void placeBlockAtCurrentPosition(World world, Block block, int meta, int x, int y, int z, StructureBoundingBox box) {
            placed.add((block == Blocks.sandstone ? "sandstone" : block == Blocks.brick_block ? "brick" : "other") + ":" + meta);
        }
    }

    public static final class Bricks {
        final List<BiomeGenBase> biomes = new ArrayList<>();

        @SubscribeEvent
        public void block(BiomeEvent.GetVillageBlockID e) {
            biomes.add(e.biome);
            if (e.original != Blocks.cobblestone) return;
            e.replacement = Blocks.brick_block;
            e.setResult(Event.Result.DENY);
        }

        @SubscribeEvent
        public void meta(BiomeEvent.GetVillageBlockMeta e) {
            if (e.original != Blocks.cobblestone) return;
            e.replacement = e.type + 3;
            e.setResult(Event.Result.DENY);
        }
    }

    private final Bricks bricks = new Bricks();

    @BeforeEach
    void listen() {
        MinecraftForge.TERRAIN_GEN_BUS.register(bricks);
    }

    @AfterEach
    void stop() {
        MinecraftForge.TERRAIN_GEN_BUS.unregister(bricks);
    }

    @Test
    void aHandlerReplacesTheBlockAndItsMetadata() {
        var hut = new Hut(BiomeGenBase.desert);
        assertSame(Blocks.brick_block, hut.func_151558_b(Blocks.cobblestone, 1));
        assertEquals(4, hut.func_151557_c(Blocks.cobblestone, 1));
        assertEquals(List.of(BiomeGenBase.desert), bricks.biomes);
    }

    @Test
    void whatNoHandlerDecidesFollowsTheDesertRule() {
        var hut = new Hut(BiomeGenBase.desert);
        assertSame(Blocks.sandstone, hut.func_151558_b(Blocks.planks, 0));
        assertEquals(2, hut.func_151557_c(Blocks.planks, 0));
        var plains = new Hut(BiomeGenBase.plains);
        assertSame(Blocks.planks, plains.func_151558_b(Blocks.planks, 1));
        assertEquals(1, plains.func_151557_c(Blocks.planks, 1));
    }

    /** Filled walls lost the metadata: a desert house's planks became plain instead of smooth sandstone. */
    @Test
    void filledAreasGetTheMetadataToo() {
        var hut = new Hut(BiomeGenBase.desert);
        hut.fillWithBlocks(null, null, 0, 0, 0, 1, 0, 0, Blocks.planks, Blocks.planks, false);
        hut.fillWithBlocks(null, null, 0, 0, 0, 0, 0, 0, Blocks.cobblestone, Blocks.cobblestone, false);
        assertEquals(List.of("sandstone:2", "sandstone:2", "brick:3"), hut.placed);
    }
}
