package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A 1.15 mod's own decorator overrides {@code getPositions(level, generator, random, config, pos)}; the layer asks a decorator with 1.16's decoration
 * context. Without the bridge the mod's method is never called and every feature lands on the chunk's corner, with nothing unresolved to show for it.
 */
class Decorators1152Test {
    private static final String W = "org/kylebeep/legacyconnector/v1_17_1/world/";
    private static final String TOP_SOLID = "org/kylebeep/legacyconnector/v1_15_2/migrate/LegacyTopSolid1152";
    private static final String TAIL = "Ljava/util/Random;L" + W + "DecoratorConfiguration1171;Lnet/minecraft/core/BlockPos;)Ljava/util/stream/Stream;";
    private static final String OLD = "(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/level/chunk/ChunkGenerator;" + TAIL;
    private static final String NEW = "(L" + W + "DecorationContext1171;" + TAIL;

    @Test
    void aModsDecoratorIsAskedInItsOwnShape() {
        bridged(W + "FeatureDecorator1171", "1.15.2");
        bridged(TOP_SOLID, "1.15.2");
    }

    @Test
    void soIsOneOf1144() {
        bridged(W + "FeatureDecorator1171", "1.14.4");
    }

    private static void bridged(String superName, String source) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V1_8;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "test/Placement";
        n.superName = superName;
        n.interfaces = new ArrayList<>();
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "getPositions", OLD, null, null);
        m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 1;
        m.maxLocals = 6;
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource(source));

        MethodNode bridge = n.methods.stream().filter(x -> x.name.equals("getPositions") && x.desc.equals(NEW)).findFirst().orElse(null);
        assertNotNull(bridge, "the layer's getPositions is bridged for a " + source + " decorator extending " + superName);
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode in : bridge.instructions) if (in instanceof MethodInsnNode c) calls.add(c.owner + "." + c.name);
        assertEquals(List.of(TOP_SOLID + ".level", TOP_SOLID + ".generator", "test/Placement.getPositions"), calls);
    }
}
