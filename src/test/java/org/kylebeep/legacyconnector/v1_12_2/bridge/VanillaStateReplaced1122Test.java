package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A vanilla block's state read before {@code Blocks} made its typed block is not the plain wrapper's for good. */
class VanillaStateReplaced1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        PopulationEvents1122Test.bootstrap();
    }

    @SuppressWarnings("unchecked")
    private static <K, V> Map<K, V> map(Class<?> type, String field) throws ReflectiveOperationException {
        var f = type.getDeclaredField(field);
        f.setAccessible(true);
        return (Map<K, V>) f.get(null);
    }

    @Test
    void aStateReadTooEarlyIsLookedUpAgain() throws Exception {
        var modern = net.minecraft.world.level.block.Blocks.STONE;
        Block typed = Blocks.STONE;
        Map<net.minecraft.world.level.block.Block, Block> reverse = map(Vanilla1122.class, "BLOCK_REVERSE");
        // as it is before Blocks is initialised
        reverse.remove(modern);
        StatesBridge1122.forgetLegacy();
        Block plain = Vanilla1122.standInBlock(modern);
        reverse.put(modern, plain);
        map(StatesBridge1122.class, "TO_LEGACY").put(modern.defaultBlockState(), plain.getDefaultState());
        assertSame(plain, StatesBridge1122.toLegacy(modern.defaultBlockState()).getBlock());
        VanillaBlocks1122.block("STONE", typed);
        assertSame(typed, StatesBridge1122.toLegacy(modern.defaultBlockState()).getBlock());
    }
}
