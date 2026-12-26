package org.kylebeep.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyVibrationListener1192;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

/** A 1.18.2 mixin names {@code VibrationListener.handleGameEvent} without a descriptor and Mixin takes the first of the name, so that must be 1.18.2's. */
class OldSensorOrder1182Test {
    @Test
    void theFirstHandleGameEventIsTheOneOf1182() throws IOException {
        ClassNode node = new ClassNode();
        try (InputStream in = LegacyVibrationListener1192.class.getResourceAsStream("LegacyVibrationListener1192.class")) {
            new ClassReader(in).accept(node, ClassReader.SKIP_CODE);
        }
        assertEquals("(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/gameevent/GameEvent;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/BlockPos;)Z",
                node.methods.stream().filter(m -> m.name.equals("handleGameEvent")).findFirst().orElseThrow().desc);
    }
}
