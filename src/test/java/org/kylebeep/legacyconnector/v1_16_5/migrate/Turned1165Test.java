package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import org.junit.jupiter.api.Test;

/** A structure asks an old block entity's {@code mirror}, then its {@code rotate}, as the templates of 1.13 to 1.16 did. */
class Turned1165Test {
    private static final class Both implements Turned1165.Mirrors, Turned1165.Rotates {
        final List<Object> asked = new ArrayList<>();

        public void mirror(Mirror mirror) {
            asked.add(mirror);
        }

        public void rotate(Rotation rotation) {
            asked.add(rotation);
        }
    }

    @Test
    void theMirrorComesFirst() {
        Both both = new Both();
        Turned1165.turn((Object) both, Mirror.LEFT_RIGHT, Rotation.CLOCKWISE_90);
        assertEquals(List.of(Mirror.LEFT_RIGHT, Rotation.CLOCKWISE_90), both.asked);
        Turned1165.turn(new Object(), Mirror.NONE, Rotation.NONE); // every other block entity is left alone
    }
}
