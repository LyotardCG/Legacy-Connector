package legacyconnector.v1_7_10.net.minecraft.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.level.block.Block;
import org.junit.jupiter.api.Test;

/** {@code World.editingBlocks}: a portal under construction is not told about its own half-built frame. */
class EditingBlocksFlagsTest {
    @Test
    void neighboursHearNothingWhileEditing() {
        assertEquals(Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, World.mcc$flags(3, true));
        assertEquals(Block.UPDATE_KNOWN_SHAPE, World.mcc$flags(0, true));
        assertEquals(3, World.mcc$flags(3, false));
        assertEquals(0, World.mcc$flags(0, false));
    }
}
