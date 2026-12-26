package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.worldgen.PackedChunkWrites;

/**
 * Waiting blocks whose onBlockAdded writes the blocks around (a 3x3 door places its other parts there) are placed after the others of their chunk. The
 * furnace stands in for the middle of such a door, the bricks for its other parts.
 */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class DeferredGenWritesOrderTest {
    private static BlockState MIDDLE, PART, AIR; // after the bootstrap

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        MIDDLE = Blocks.FURNACE.defaultBlockState();
        PART = Blocks.BRICKS.defaultBlockState();
        AIR = Blocks.AIR.defaultBlockState();
        // the state ids are filled when the registries are baked, which a unit test never does
        for (var state : List.of(AIR, MIDDLE, PART)) if (Block.BLOCK_STATE_REGISTRY.getId(state) < 0) Block.BLOCK_STATE_REGISTRY.add(state);
    }

    /** Places the writes as a chunk does, the middle's onBlockAdded included. */
    private static Map<List<Integer>, BlockState> place(PackedChunkWrites writes, Predicate<BlockState> addsItself) {
        Map<List<Integer>, BlockState> world = new HashMap<>();
        DeferredGenWrites.eachBlock(writes, addsItself, (x, y, z, value, source) -> {
            if (value < 0) return;
            BlockState state = DeferredGenWrites.stateOf(value);
            world.put(List.of(x, y, z), state);
            if (state != MIDDLE) return;
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) if (dx != 0 || dy != 0) world.put(List.of(x + dx, y + dy, z), PART);
        });
        return world;
    }

    private static long parts(Map<List<Integer>, BlockState> world) {
        return world.values().stream().filter(s -> s == PART).count();
    }

    @Test
    void theDoorPartsAreNotOverwritten() {
        PackedChunkWrites writes = new PackedChunkWrites();
        writes.put(5, 40, 7, Block.getId(MIDDLE), 1, false);
        for (int x = 4; x <= 6; x++) for (int y = 39; y <= 41; y++) if (x != 5 || y != 40) writes.put(x, y, 7, Block.getId(AIR), 1, false);
        assertEquals(0, parts(place(writes, s -> false)), "in the generator's order its air removes the parts again");
        var world = place(writes, s -> s == MIDDLE);
        assertEquals(8, parts(world));
        assertEquals(MIDDLE, world.get(List.of(5, 40, 7)));
    }

    /** A finished chunk that was out of reach (ticket level above 33) and comes back posts no load event: its waiting blocks look at the ticket level. */
    @Test
    void aChunkThatComesBackIntoReachIsLookedAtAgain() {
        assertEquals(true, DeferredGenWrites.comesIntoReach(34, 33));
        assertEquals(true, DeferredGenWrites.comesIntoReach(46, 31), "from out of the map to ticking");
        assertEquals(false, DeferredGenWrites.comesIntoReach(33, 31), "it was loaded already");
        assertEquals(false, DeferredGenWrites.comesIntoReach(33, 34));
        assertEquals(false, DeferredGenWrites.comesIntoReach(46, 34), "still not loaded");
    }

    /** An ore whose generator saw rock in the predicted terrain stays out of the air that is really there (a cliff, a cave). */
    @Test
    void anOreOfPredictedRockNeedsRock() {
        net.minecraft.core.registries.BuiltInRegistries.BLOCK.bindTags(Map.of(
                net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD, List.of(Blocks.STONE.builtInRegistryHolder(), Blocks.DEEPSLATE.builtInRegistryHolder()),
                net.minecraft.tags.BlockTags.BASE_STONE_NETHER, List.of(Blocks.NETHERRACK.builtInRegistryHolder())));
        int ore = Block.getId(PART) | DeferredGenWrites.INTO_ROCK;
        assertEquals(PART, DeferredGenWrites.stateOf(ore), "the mark is no part of the block");
        for (var rock : List.of(Blocks.STONE, Blocks.DEEPSLATE, Blocks.NETHERRACK)) assertEquals(true, DeferredGenWrites.fits(ore, rock::defaultBlockState));
        for (var other : List.of(Blocks.AIR, Blocks.DIRT, Blocks.BIRCH_LEAVES)) assertEquals(false, DeferredGenWrites.fits(ore, other::defaultBlockState));
        assertEquals(true, DeferredGenWrites.fits(Block.getId(PART), Blocks.AIR::defaultBlockState), "any other block is placed as written");
        assertEquals(true, DeferredGenWrites.fits(-1 - 4, Blocks.AIR::defaultBlockState), "so is a metadata change");
    }

    @Test
    void everyOtherWriteKeepsItsOrderAndNoneIsLost() {
        PackedChunkWrites writes = new PackedChunkWrites();
        writes.put(1, 10, 1, Block.getId(MIDDLE) | DeferredGenWrites.FROM_WALLS, 2, false);
        writes.put(2, 10, 1, Block.getId(AIR), 3, false);
        writes.put(3, 10, 1, -1 - 4, 4, false); // a metadata change names no block
        writes.put(4, 10, 1, Block.getId(MIDDLE), 5, false);
        writes.put(5, 10, 1, Block.getId(PART), 6, false);
        var seen = new java.util.ArrayList<String>();
        DeferredGenWrites.eachBlock(writes, s -> s == MIDDLE, (x, y, z, value, source) -> seen.add(x + ":" + source + ((value & DeferredGenWrites.FROM_WALLS) != 0 && value >= 0 ? "w" : "")));
        assertEquals(List.of("2:3", "3:4", "5:6", "1:2w", "4:5"), seen);
    }
}
