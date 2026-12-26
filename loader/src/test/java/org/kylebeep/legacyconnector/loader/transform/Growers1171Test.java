package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * What a sapling grows is asked in its version's form: 1.15.2 to 1.17.1's grower answers a configured feature for a {@code Random}, 1.18.2's a holder for a
 * {@code Random}, 1.19.2's a holder for a {@code RandomSource}. An answer nothing asks for is a sapling that never grows.
 */
class Growers1171Test {
    private static final String MIG = "org/kylebeep/legacyconnector/v1_20_1/migrate/", MARKS = "org/kylebeep/legacyconnector/v1_17_1/migrate/Trees1171$";
    private static final String FEATURE = "Lnet/minecraft/world/level/levelgen/feature/ConfiguredFeature;", HOLDER = "Lnet/minecraft/core/Holder;", KEY = "Lnet/minecraft/resources/ResourceKey;";

    private static ClassNode grower(String version, String random, String answer) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "test/PalmTree";
        node.superName = MIG + "LegacyMegaTreeGrower";
        for (String[] m : new String[][] {{"getConfiguredFeature", "(" + random + "Z)" + answer}, {"getConfiguredMegaFeature", "(" + random + ")" + answer}}) {
            MethodNode method = new MethodNode(Opcodes.ACC_PROTECTED, m[0], m[1], null, null);
            method.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
            method.maxStack = 1;
            method.maxLocals = 3;
            node.methods.add(method);
        }
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        // the order of Forge1201Transformer
        Mc1201Tables tables = Mc1201Tables.forSource(version);
        Random1182Pass.apply(node, h, tables.calls.keySet(), tables);
        Mc1201Migration.apply(node, h, tables);
        return node;
    }

    private static List<String> methods(ClassNode node) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : node.methods) out.add(m.name + m.desc);
        return out;
    }

    @Test
    void aConfiguredFeatureIsAskedThroughTheMarkers() {
        for (String version : new String[] {"1.15.2", "1.16.5", "1.17.1"}) {
            ClassNode node = grower(version, Random1182Pass.RANDOM, FEATURE);
            assertEquals(List.of(MARKS + "Grower", MARKS + "MegaGrower"), node.interfaces, version);
            for (MethodNode m : node.methods) assertTrue((m.access & Opcodes.ACC_PUBLIC) != 0, version + " " + m.name);
        }
    }

    @Test
    void aHolderAnswersTheKeyTheGrowerAsksFor() {
        for (String[] v : new String[][] {{"1.18.2", Random1182Pass.RANDOM}, {"1.19.2", Random1182Pass.SOURCE}}) {
            List<String> has = methods(grower(v[0], v[1], HOLDER));
            assertTrue(has.contains("getConfiguredFeature(" + Random1182Pass.SOURCE + "Z)" + KEY), v[0] + " " + has);
            assertTrue(has.contains("getConfiguredMegaFeature(" + Random1182Pass.SOURCE + ")" + KEY), v[0] + " " + has);
        }
    }
}
