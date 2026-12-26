package legacyconnector.v1_12_2.net.minecraft.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** {@code Entity.getPosition()} is half a block up: a mirror's entity in the middle of its block looks for the block below that (#705). */
class EntityBlockAt1122Test {
    @Test void theMiddleOfABlockIsTheBlockAbove() {
        assertEquals(65, Entity.mcc$blockAt(10.5, 64.5, -3.5).getY());
        assertEquals(64, Entity.mcc$blockAt(10.5, 64.0, -3.5).getY());
        assertEquals(-4, Entity.mcc$blockAt(10.5, 64.0, -3.5).getZ());
    }
}
