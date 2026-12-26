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
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mod's own configured feature (1.13's {@code CompositeFeature}), which asks a dimension first and then lets {@code super.place} run: the game must reach
 * its {@code place}, and the super call the game's method, not the mod's again.
 */
class CompositeFeatures1132Test {
    private static final String CF = "net/minecraft/world/level/levelgen/feature/ConfiguredFeature";
    private static final String CONFIG = "net/minecraft/world/level/levelgen/feature/configurations/";
    private static final String W = "org/kylebeep/legacyconnector/v1_17_1/world/";
    private static final String OLD = "(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/level/chunk/ChunkGenerator;Ljava/util/Random;Lnet/minecraft/core/BlockPos;";
    private static final String NEW = "(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z";
    private static final String FOUR = "(Lnet/minecraft/world/level/levelgen/feature/Feature;L" + CONFIG + "FeatureConfiguration;L" + W + "FeatureDecorator1171;L" + W
            + "DecoratorConfiguration1171;)V";

    @Test
    void aCompositeFeatureOf1132() {
        check("1.13.2", OLD + "L" + CONFIG + "NoneFeatureConfiguration;)Z", 5);
    }

    @Test
    void aConfiguredFeatureOf1144And1152() {
        check("1.14.4", OLD + ")Z", 4);
        check("1.15.2", OLD + ")Z", 4);
    }

    @Test
    void itsConstructorMakesADecoratedFeature() {
        ClassNode n = node();
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", FOUR, null, null);
        for (int i = 0; i <= 4; i++) init.instructions.add(new VarInsnNode(Opcodes.ALOAD, i));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, CF, "<init>", FOUR, false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        init.maxStack = init.maxLocals = 5;
        n.methods.add(init);
        apply(n, "1.13.2");
        assertEquals(List.of("compositeFeature", "compositeConfig", "<init>(Lnet/minecraft/world/level/levelgen/feature/Feature;L" + CONFIG + "FeatureConfiguration;)V"),
                calls(init).stream().map(c -> c.name.equals("<init>") ? c.name + c.desc : c.name).toList());
    }

    private static void check(String source, String desc, int args) {
        ClassNode n = node();
        MethodNode place = new MethodNode(Opcodes.ACC_PUBLIC, "place", desc, null, null);
        for (int i = 0; i <= args; i++) place.instructions.add(new VarInsnNode(Opcodes.ALOAD, i));
        place.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, CF, "place", desc, false));
        place.instructions.add(new InsnNode(Opcodes.IRETURN));
        place.maxStack = place.maxLocals = args + 1;
        n.methods.add(place);
        apply(n, source);

        MethodInsnNode up = calls(place).stream().filter(c -> c.getOpcode() == Opcodes.INVOKESPECIAL).findFirst().orElse(null);
        assertNotNull(up, source + ": the super call stays a super call");
        assertEquals(CF + ".place" + NEW, up.owner + "." + up.name + up.desc, source);
        MethodNode bridge = n.methods.stream().filter(x -> x.name.equals("place") && x.desc.equals(NEW)).findFirst().orElse(null);
        assertNotNull(bridge, source + ": the game's place reaches the mod's");
        MethodInsnNode last = calls(bridge).get(calls(bridge).size() - 1);
        assertEquals("test/Composite.place" + desc, last.owner + "." + last.name + last.desc, source);
    }

    private static ClassNode node() {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V1_8;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "test/Composite";
        n.superName = CF;
        n.interfaces = new ArrayList<>();
        return n;
    }

    private static void apply(ClassNode n, String source) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource(source));
    }

    private static List<MethodInsnNode> calls(MethodNode m) {
        List<MethodInsnNode> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) out.add(c);
        return out;
    }
}
