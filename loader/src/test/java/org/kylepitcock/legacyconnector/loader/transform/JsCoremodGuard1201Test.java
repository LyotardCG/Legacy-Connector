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

    /** A patch of a vanilla method 1.21.1 lacks gets the 1.21.1 method of coremod-targets.tsv, defined for the guard's retarget step. */
    @Test
    void retargetsTheScriptNamesAreDefinedForTheGuard() {
        String script = "function initializeCoreMod() { return { 'seed': { 'target': { 'type': 'METHOD', 'class': "
                + "'net.minecraft.world.level.levelgen.WorldGenSettings', 'methodName': '<init>', "
                + "'methodDesc': '(JZZLnet/minecraft/core/Registry;Ljava/util/Optional;)V' }, 'transformer': function (m) { return m; } } }; }\n";
        Map<String, String[]> retargets = Map.of(
                "net/minecraft/world/level/levelgen/WorldGenSettings.<init>(JZZLnet/minecraft/core/Registry;Ljava/util/Optional;)V",
                new String[] {"net/minecraft/world/level/levelgen/WorldOptions", "<init>", "(JZZLjava/util/Optional;)V"},
                "net/minecraft/world/level/Other.gone()V", new String[] {"net/minecraft/world/level/Other", "kept", "()V"});
        String out = JsCoremods1201.guarded(script, retargets);
        assertTrue(out.contains("var lcRetargets = {"), out);
        assertTrue(out.contains("'net/minecraft/world/level/levelgen/WorldGenSettings.<init>(JZZLnet/minecraft/core/Registry;Ljava/util/Optional;)V': "
                + "['net/minecraft/world/level/levelgen/WorldOptions', '<init>', '(JZZLjava/util/Optional;)V']"), out);
        // a row for a class the script never names is left out
        assertTrue(!out.contains("Other.gone"), out);
        assertTrue(out.indexOf("var lcRetargets") < out.indexOf("lcRetargets["), out);
        // no row the script names: the plain guard
        assertEquals(JsCoremods1201.guarded(script), JsCoremods1201.guarded(script, Map.of()));
    }
}
