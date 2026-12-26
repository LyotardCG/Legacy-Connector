package org.kylebeep.legacyconnector;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(NumberTablesReset.class)
class NumberTablesResetTest {
    private static final Pattern TOUCHES = Pattern.compile("useNumbers|new Numbers1122|new Numbers1710|new NumbersIdEra|Numbers1710\\.now|useForTest|forgetForTest|useWorld\\("
            + "|\\bIds\\.enter\\(|markSource\\(|SavedNumbers\\.|BLOCK_STATE_REGISTRY\\.add|BLOCK_STATE_REGISTRY::add|BackportStandIns1710\\.|VanillaEquivalents\\.(standFor|readAs)|BACKPORT_COPIES\\.set");

    /** Else its leftovers fail another class, in some runs. */
    @Test
    void everyTestThatTouchesTheTablesResetsThem() throws Exception {
        try (var files = Files.walk(Path.of("src/test/java"))) {
            List<String> without = files.filter(f -> f.toString().endsWith("Test.java")).filter(f -> {
                try {
                    String text = Files.readString(f);
                    return TOUCHES.matcher(text).find() && !text.contains("NumberTablesReset.class)");
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }).map(Path::toString).sorted().toList();
            assertEquals(List.of(), without);
        }
    }

    /** One state added by itself had number 0, which is air's. */
    @Test
    void theModernStatesHaveTheirNumbers() throws Exception {
        assertSame(Blocks.AIR.defaultBlockState(), Block.stateById(0));
        assertSame(Blocks.TNT.defaultBlockState(), Block.stateById(Block.getId(Blocks.TNT.defaultBlockState())));
        var map = Block.BLOCK_STATE_REGISTRY;
        GameForTests.clearStates();
        map.add(Blocks.STONE.defaultBlockState());
        NumberTablesReset.reset();
        assertSame(Blocks.AIR.defaultBlockState(), Block.stateById(0));
        assertTrue(Block.getId(Blocks.TNT.defaultBlockState()) > 0);
    }

    /** A chunk thread that still reads by the world that was left must not put its answer into the next one's. */
    @Test
    void aPrimersKnownStatesAreMadeAnewWithTheNumbers() throws Exception {
        var known = legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer.class.getDeclaredField("BY_ID");
        known.setAccessible(true);
        Object[] left = (Object[]) known.get(null);
        NumberTablesReset.reset();
        assertNotSame(left, known.get(null));
    }
}
