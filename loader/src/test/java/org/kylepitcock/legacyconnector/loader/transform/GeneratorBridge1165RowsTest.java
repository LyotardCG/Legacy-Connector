package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * 1.16 chunk generators (stage A1 rows, GeneratorBridge1165): a mod generator that overrides the 1.16 steps gets the 1.21.1-shaped steps, which
 * 1.21.1's ChunkStatusTasks calls, and the two abstract methods 1.16 never had; its calls of vanilla's 1.16 steps go to the helpers.
 */
class GeneratorBridge1165RowsTest {
    private static final Mc1201Tables CHAIN = Mc1201Tables.loadChain(ForwardStage.chainFrom("1.16.5"));
    private static final String CG = "net/minecraft/world/level/chunk/ChunkGenerator";
    private static final String NB = "net/minecraft/world/level/levelgen/NoiseBasedChunkGenerator";
    private static final String BRIDGE = "org/kylepitcock/legacyconnector/v1_16_5/world/GeneratorBridge1165";
    private static final String R = "Lnet/minecraft/server/level/WorldGenRegion;";
    private static final String CA = "Lnet/minecraft/world/level/chunk/ChunkAccess;";
    private static final String SM = "Lnet/minecraft/world/level/StructureManager;";
    private static final String RS = "Lnet/minecraft/world/level/levelgen/RandomState;";
    private static final String LA = "Lnet/minecraft/world/level/LevelAccessor;";
    private static final String BM = "Lnet/minecraft/world/level/biome/BiomeManager;";
    private static final String CV = "Lnet/minecraft/world/level/levelgen/GenerationStep$Carving;";
    private static final String LHA = "Lnet/minecraft/world/level/LevelHeightAccessor;";
    private static final String HT = "Lnet/minecraft/world/level/levelgen/Heightmap$Types;";

    /** A method that does nothing but return a default of its type. */
    private static MethodNode stub(String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        Type ret = Type.getReturnType(desc);
        switch (ret.getSort()) {
            case Type.VOID -> m.instructions.add(new InsnNode(Opcodes.RETURN));
            case Type.INT, Type.BOOLEAN -> { m.instructions.add(new InsnNode(Opcodes.ICONST_0)); m.instructions.add(new InsnNode(Opcodes.IRETURN)); }
            default -> { m.instructions.add(new InsnNode(Opcodes.ACONST_NULL)); m.instructions.add(new InsnNode(Opcodes.ARETURN)); }
        }
        m.maxStack = 1;
        m.maxLocals = Type.getArgumentsAndReturnSizes(desc) >> 2;
        return m;
    }

    private static ClassNode generator(String name, String superName) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = name;
        node.superName = superName;
        return node;
    }

    private static void migrate(ClassNode node) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, CHAIN);
    }

    private static MethodNode method(ClassNode node, String name, String desc) {
        return node.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc)).findFirst().orElse(null);
    }

    @Test
    void aModGeneratorGetsThe1211Steps() {
        ClassNode node = generator("mod/SkyGenerator", CG);
        node.methods.add(stub("codec", "()Lcom/mojang/serialization/Codec;"));
        node.methods.add(stub("buildSurfaceAndBedrock", "(" + R + CA + ")V"));
        node.methods.add(stub("fillFromNoise", "(" + LA + SM + CA + ")V"));
        node.methods.add(stub("applyCarvers", "(J" + BM + CA + CV + ")V"));
        node.methods.add(stub("getBaseHeight", "(II" + HT + ")I"));
        node.methods.add(stub("getBaseColumn", "(II)Lnet/minecraft/world/level/BlockGetter;"));
        node.methods.add(stub("getSeaLevel", "()I"));
        migrate(node);

        assertNotNull(method(node, "buildSurface", "(" + R + SM + RS + CA + ")V"), "buildSurface");
        assertNotNull(method(node, "fillFromNoise", "(Lnet/minecraft/world/level/levelgen/blending/Blender;" + RS + SM + CA + ")Ljava/util/concurrent/CompletableFuture;"),
                "fillFromNoise");
        assertNotNull(method(node, "applyCarvers", "(" + R + "J" + RS + BM + SM + CA + CV + ")V"), "applyCarvers");
        assertNotNull(method(node, "getBaseHeight", "(II" + HT + LHA + RS + ")I"), "getBaseHeight");
        assertNotNull(method(node, "getBaseColumn", "(II" + LHA + RS + ")Lnet/minecraft/world/level/NoiseColumn;"), "getBaseColumn");
        assertNotNull(method(node, "codec", "()Lcom/mojang/serialization/MapCodec;"), "codec (stage D)");
        assertNotNull(method(node, "getMinY", "()I"), "getMinY default");
        assertNotNull(method(node, "addDebugScreenInfo", "(Ljava/util/List;" + RS + "Lnet/minecraft/core/BlockPos;)V"), "addDebugScreenInfo default");
        // 1.16's base generator answered these; 1.18 made them abstract: the generator that inherited them gets 1.16's answers, its own stays alone
        assertNotNull(method(node, "spawnOriginalMobs", "(" + R + ")V"), "spawnOriginalMobs default");
        assertNotNull(method(node, "getGenDepth", "()I"), "getGenDepth default");
        assertEquals(1, node.methods.stream().filter(m -> m.name.equals("getSeaLevel") && m.desc.equals("()I")).count(), "the mod's getSeaLevel, no default beside it");
        // the steps whose new body is a helper reach the mod's method through the interfaces the class now implements
        assertTrue(node.interfaces.containsAll(List.of(BRIDGE + "$Fill", BRIDGE + "$Carvers", BRIDGE + "$Column")), node.interfaces.toString());
        // the mod's own 1.16 methods stay
        assertNotNull(method(node, "fillFromNoise", "(" + LA + SM + CA + ")V"));
        assertNotNull(method(node, "buildSurfaceAndBedrock", "(" + R + CA + ")V"));
    }

    @Test
    void aSuperCallOfVanillasStepGoesToTheHelper() {
        ClassNode node = generator("mod/TwilightLike", NB);
        MethodNode fill = new MethodNode(Opcodes.ACC_PUBLIC, "fillFromNoise", "(" + LA + SM + CA + ")V", null, null);
        fill.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        fill.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        fill.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        fill.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        fill.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, NB, "fillFromNoise", "(" + LA + SM + CA + ")V", false));
        fill.instructions.add(new InsnNode(Opcodes.RETURN));
        fill.maxStack = 4;
        fill.maxLocals = 4;
        node.methods.add(fill);
        migrate(node);
        List<MethodInsnNode> calls = Arrays.stream(fill.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> (MethodInsnNode) i).toList();
        MethodInsnNode helper = calls.stream().filter(c -> c.owner.equals(BRIDGE)).findFirst().orElse(null);
        assertNotNull(helper, calls.stream().map(c -> c.owner + "." + c.name).toList().toString());
        assertEquals(Opcodes.INVOKESTATIC, helper.getOpcode());
        // a super call runs the step above the mod's generator classes, not the class's own bridged override (GeneratorBridge1165.superStep)
        assertEquals("superFillFromNoise", helper.name);
        assertEquals("(L" + CG + ";" + LA + SM + CA + ")V", helper.desc);
        assertTrue(calls.stream().anyMatch(c -> c.name.equals("enter")), "super call marked");
        assertNotNull(method(node, "fillFromNoise", "(Lnet/minecraft/world/level/levelgen/blending/Blender;" + RS + SM + CA + ")Ljava/util/concurrent/CompletableFuture;"));
    }
}
