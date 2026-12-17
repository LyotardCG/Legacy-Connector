package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class JsCoremodGuard1201Test {
    private static final String LOADS_LOCAL = """
            var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
            function initializeCoreMod() { return {}; }
            // hook(Lnet/minecraft/network/chat/Component;Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/network/chat/Component;
            """;

    @Test
    void scriptThatLoadsLocalsGetsTheGuardWithSubtypesOfItsGameTypes() {
        String out = JsCoremods1201.convert(LOADS_LOCAL, s -> s, Map.of());
        assertTrue(out.startsWith(LOADS_LOCAL), out);
        assertTrue(out.contains("Legacy Connector: guard"), out);
        // CompoundTag is final: nothing else can stand in for it
        assertTrue(out.contains("\"net/minecraft/nbt/CompoundTag\":[\"net/minecraft/nbt/CompoundTag\"]"), out);
        assertTrue(!out.contains("__LC_SUBTYPES__"), out);
    }

    @Test
    void scriptWithoutLocalLoadsIsLeftAsConverted() {
        String script = "function initializeCoreMod() { return {}; }\n";
        assertEquals(script, JsCoremods1201.convert(script, s -> s, Map.of()));
    }
}
