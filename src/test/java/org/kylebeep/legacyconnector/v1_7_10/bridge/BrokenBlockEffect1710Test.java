package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** World effect 2001 packs a block's number and metadata into one: a modern block's number is larger than the place for it. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class BrokenBlockEffect1710Test {
    private static final BlockPos POS = new BlockPos(3, 70, 3);

    @BeforeEach
    void boot() {
        GameForTests.boot();
        for (var block : new Block[] {Blocks.STONE, Blocks.SANDSTONE, Blocks.CHISELED_SANDSTONE, Blocks.BEEHIVE, Blocks.AIR}) {
            for (BlockState s : block.getStateDefinition().getPossibleStates()) if (Block.BLOCK_STATE_REGISTRY.getId(s) < 0) Block.BLOCK_STATE_REGISTRY.add(s);
        }
    }

    /** What a mod writes: {@code Block.getIdFromBlock(block) + (meta << 12)}. */
    private static int data(Block block, int meta) {
        return legacyconnector.v1_7_10.net.minecraft.block.Block.getIdFromBlock(BlockBridge.legacyBlock(block.defaultBlockState())) + (meta << 12);
    }

    private static void shows(BlockState expected, int[] event) {
        assertArrayEquals(new int[] {2001, Block.getId(expected)}, event, () -> "" + Block.stateById(event[1]));
    }

    /** Loaded chunks with these blocks. Not a server level: whether one of its chunks is ready is asked of a chunk source, which a test has not. */
    private static LevelAccessor level(Map<BlockPos, BlockState> blocks) {
        return (LevelAccessor) java.lang.reflect.Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (self, m, args) -> switch (m.getName()) {
            case "getBlockState" -> blocks.getOrDefault((BlockPos) args[0], Blocks.AIR.defaultBlockState());
            case "hasChunksAt" -> true;
            default -> throw new UnsupportedOperationException(m.toString());
        });
    }

    private static int large() {
        // a number no old block had: this test is about those, whatever numbers the game's own modern blocks get
        LevelEvents1710.asked(BlockBridge.legacyBlock(Blocks.BEEHIVE.defaultBlockState()), 25000);
        return 25000;
    }

    @Test
    void anOldBlockWithItsMetadata() {
        assertEquals(24 + (1 << 12), data(Blocks.SANDSTONE, 1));
        shows(Blocks.CHISELED_SANDSTONE.defaultBlockState(), LevelEvents1710.toModern(2001, data(Blocks.SANDSTONE, 1)));
    }

    /** Most mods take the block away and then play the effect. */
    @Test
    void aBlockThatIsAlreadyGoneIsTheOneTheModAskedFor() {
        var level = level(Map.of());
        shows(Blocks.BEEHIVE.defaultBlockState(), LevelEvents1710.toModern(level, POS, 2001, large()));
        int meta = LevelEvents1710.toModern(level, POS, 2001, large() + (2 << 12))[1];
        assertEquals(Blocks.BEEHIVE, Block.stateById(meta).getBlock());
    }

    @Test
    void theBlockThatStandsThere() {
        int number = BlockBridge.idOf(BlockBridge.legacyBlock(Blocks.BEEHIVE.defaultBlockState()));
        assertTrue(number > 0);
        data(Blocks.STONE, 0); // the mod asked for another one since
        shows(Blocks.BEEHIVE.defaultBlockState(), LevelEvents1710.toModern(level(Map.of(POS, Blocks.BEEHIVE.defaultBlockState())), POS, 2001, number));
    }

    /** 25000 is also 424 with metadata 6: the block asked for last is meant. */
    @Test
    void anOldSumIsNotTakenForALargeNumber() {
        large();
        shows(Blocks.STONE.defaultBlockState(), LevelEvents1710.toModern(level(Map.of()), POS, 2001, data(Blocks.STONE, 0)));
        shows(Blocks.CHISELED_SANDSTONE.defaultBlockState(), LevelEvents1710.toModern(level(Map.of()), POS, 2001, data(Blocks.SANDSTONE, 1)));
    }

    /** The mod asks, takes the block away, and what stood beside it asks for others before the effect is played. */
    @Test
    void whatNeighboursAskForMeanwhileChangesNothing() {
        int number = large();
        data(Blocks.STONE, 0);
        for (int i = 0; i < 10; i++) { // two neighbours in turn
            data(Blocks.SANDSTONE, 0);
            data(Blocks.STONE, 0);
        }
        shows(Blocks.BEEHIVE.defaultBlockState(), LevelEvents1710.toModern(level(Map.of()), POS, 2001, number));
    }

    @Test
    void ofTwoBlocksThatFitTheSumTheLastOneIsMeant() {
        large();
        LevelEvents1710.asked(BlockBridge.legacyBlock(Blocks.SANDSTONE.defaultBlockState()), 424);
        int shown = LevelEvents1710.toModern(level(Map.of()), POS, 2001, 424 + (6 << 12))[1];
        org.junit.jupiter.api.Assertions.assertNotEquals(Blocks.BEEHIVE, Block.stateById(shown).getBlock());
    }
}
