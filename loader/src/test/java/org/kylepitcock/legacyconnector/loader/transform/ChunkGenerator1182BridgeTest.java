package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forward stage B: a 1.18.2 chunk generator's overrides of the generation steps answer the 1.21.1 forms, which take the world's RandomState (1.19) and
 * the structure placement state (1.19.3); its calls of the old forms reach the helper. Run through the real 1.18.2 chain.
 */
class ChunkGenerator1182BridgeTest implements Opcodes {
    private static final String GENERATOR = "net/minecraft/world/level/chunk/ChunkGenerator";
    private static final String HELPER = "org/kylepitcock/legacyconnector/v1_18_2/world/structure/Generators1182";
    private static final String OLD_FILL = "(Ljava/util/concurrent/Executor;Lnet/minecraft/world/level/levelgen/blending/Blender;"
            + "Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/chunk/ChunkAccess;)Ljava/util/concurrent/CompletableFuture;";
    private static final String NEW_FILL = "(Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;"
            + "Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/chunk/ChunkAccess;)Ljava/util/concurrent/CompletableFuture;";
    private static final String OLD_STRUCTURES = "(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/StructureManager;"
            + "Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;J)V";
    private static final String NEW_STRUCTURES = "(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;"
            + "Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/chunk/ChunkAccess;"
            + "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;)V";

    private static MethodNode returning(String name, String desc) {
        MethodNode m = new MethodNode(ACC_PUBLIC, name, desc, null, null);
        if (desc.endsWith(")V")) {
            m.instructions.add(new InsnNode(RETURN));
        } else {
            m.instructions.add(new InsnNode(ACONST_NULL));
            m.instructions.add(new InsnNode(ARETURN));
        }
        m.maxStack = 1;
        m.maxLocals = org.objectweb.asm.Type.getArgumentsAndReturnSizes(desc) >> 2;
        return m;
    }

    private static MethodNode find(ClassNode n, String name, String desc) {
        for (MethodNode m : n.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    private static boolean calls(MethodNode m, String owner, String name, String desc) {
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof MethodInsnNode c && c.owner.equals(owner) && c.name.equals(name) && c.desc.equals(desc)) return true;
        }
        return false;
    }

    @Test
    void aGeneratorsOldStepsAnswerTheOnesThatTakeTheWorldsState() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/SkyGenerator";
        n.superName = GENERATOR;
        n.methods.add(returning("fillFromNoise", OLD_FILL));
        n.methods.add(returning("createStructures", OLD_STRUCTURES));
        Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource("1.18.2"));

        MethodNode fill = find(n, "fillFromNoise", NEW_FILL);
        assertNotNull(fill, "fillFromNoise of 1.21.1");
        assertTrue(calls(fill, "org/kylepitcock/legacyconnector/v1_20_1/migrate/MigrateContext", "remember", "(Ljava/lang/Object;)V"), "remembers the state");
        assertTrue(calls(fill, "test/SkyGenerator", "fillFromNoise", OLD_FILL), "calls the mod's step");
        // the remembered parameter is the RandomState (slot 2: this, blender)
        for (AbstractInsnNode i : fill.instructions) {
            if (i instanceof MethodInsnNode c && c.name.equals("remember")) {
                assertEquals(2, ((VarInsnNode) c.getPrevious()).var);
                break;
            }
        }

        MethodNode structures = find(n, "createStructures", NEW_STRUCTURES);
        assertNotNull(structures, "createStructures of 1.21.1");
        assertTrue(calls(structures, HELPER, "levelSeed", "(Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;)J"), "the seed from the placement state");
        assertTrue(calls(structures, "test/SkyGenerator", "createStructures", OLD_STRUCTURES));
    }

    @Test
    void aWrappersCallOfItsDelegatesOldStepReachesTheHelper() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/Wrapper";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC, "run", "(L" + GENERATOR + ";)V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, GENERATOR, "fillFromNoise", OLD_FILL, false));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = 5;
        m.maxLocals = 2;
        n.methods.add(m);
        Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource("1.18.2"));
        assertTrue(calls(m, HELPER, "fillFromNoise", "(L" + GENERATOR + ";" + OLD_FILL.substring(1)));
    }

    /** A mod's blended noise subclass calls 1.18.2's constructor with the sampling settings; 1.19 takes the scales, factors and a smear. */
    @Test
    void aBlendedNoiseSubclassCallsTheConstructorOfScalesAndFactors() {
        String settings = "org/kylepitcock/legacyconnector/v1_18_2/world/NoiseSamplingSettings1182";
        String old = "(Lnet/minecraft/util/RandomSource;L" + settings + ";II)V";
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/ModNoise";
        n.superName = "net/minecraft/world/level/levelgen/synth/BlendedNoise";
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", old, null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new VarInsnNode(ALOAD, 1));
        init.instructions.add(new VarInsnNode(ALOAD, 2));
        init.instructions.add(new VarInsnNode(ILOAD, 3));
        init.instructions.add(new VarInsnNode(ILOAD, 4));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, n.superName, "<init>", old, false));
        init.instructions.add(new InsnNode(RETURN));
        init.maxStack = 5;
        init.maxLocals = 5;
        n.methods.add(init);
        Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource("1.18.2"));
        assertTrue(calls(init, n.superName, "<init>", "(Lnet/minecraft/util/RandomSource;DDDDD)V"));
        assertTrue(calls(init, settings, "xzScale", "()D"));
        assertTrue(calls(init, "org/kylepitcock/legacyconnector/v1_18_2/world/NoiseChunks1182", "smear", "(I)D"));
    }

    /** A 1.18.2 piece that chose its noise effect implements the layer's PieceBeardifierModifier through which the beardifier asks it. */
    @Test
    void aPieceThatChoseItsNoiseEffectReportsItToTheBeardifier() {
        String effect = "org/kylepitcock/legacyconnector/v1_18_2/world/structure/NoiseEffect1182";
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/TowerPiece";
        n.superName = "net/minecraft/world/level/levelgen/structure/StructurePiece";
        MethodNode m = returning("getNoiseEffect", "()L" + effect + ";");
        m.access = ACC_PROTECTED;
        n.methods.add(m);
        Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource("1.18.2"));
        assertTrue(n.interfaces.contains("org/kylepitcock/legacyconnector/v1_18_2/world/structure/LegacyNoiseEffectPiece1182"));
        assertEquals(ACC_PUBLIC, m.access & (ACC_PUBLIC | ACC_PROTECTED));
    }
}
