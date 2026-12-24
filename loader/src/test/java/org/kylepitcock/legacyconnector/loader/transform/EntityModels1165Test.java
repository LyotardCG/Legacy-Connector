package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** 1.16.5 rendering, round 5 (stage A1 rows): entity model constructors 1.17 replaced with baked roots, and the 1.16 block render dispatcher. */
class EntityModels1165Test {
    private static final String PART = "net/minecraft/client/model/geom/ModelPart";

    private static List<MethodInsnNode> calls(MethodNode m) {
        return Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> (MethodInsnNode) i).toList();
    }

    private static void migrate(ClassNode node) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.load(ForwardStage.A1_1165));
    }

    private static ClassNode subclass(String name, String superName) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = name;
        node.superName = superName;
        return node;
    }

    @Test
    void aQuadrupedSubclassBuildsTheBodyFromItsLegHeightAndPassesTheBabyArguments() {
        ClassNode node = subclass("mod/BoarModel", "net/minecraft/client/model/QuadrupedModel");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new IntInsnNode(Opcodes.BIPUSH, 6));
        m.instructions.add(new InsnNode(Opcodes.FCONST_0));
        m.instructions.add(new InsnNode(Opcodes.ICONST_0));
        m.instructions.add(new LdcInsnNode(4.0F));
        m.instructions.add(new LdcInsnNode(4.0F));
        m.instructions.add(new InsnNode(Opcodes.FCONST_2));
        m.instructions.add(new InsnNode(Opcodes.FCONST_2));
        m.instructions.add(new IntInsnNode(Opcodes.BIPUSH, 24));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, node.superName, "<init>", "(IFZFFFFI)V", false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 9;
        m.maxLocals = 1;
        node.methods.add(m);
        migrate(node);
        List<MethodInsnNode> c = calls(m);
        assertEquals(List.of("quadrupedRoot", "<init>"), c.stream().map(x -> x.name).toList());
        assertEquals("(IF)L" + PART + ";", c.get(0).desc);
        assertEquals("(L" + PART + ";ZFFFFI)V", c.get(1).desc);
        assertEquals("net/minecraft/client/model/QuadrupedModel", c.get(1).owner);
    }

    @Test
    void vanillaMobModelsBuiltInCodeTakeTheirLayerRoot() {
        String[][] cases = {
                {"net/minecraft/client/model/ZombieModel", "(FZ)V", "zombieRoot"},
                {"net/minecraft/client/model/SheepModel", "()V", "sheepRoot"},
                {"net/minecraft/client/model/SheepFurModel", "()V", "sheepFurRoot"},
                {"net/minecraft/client/model/SilverfishModel", "()V", "silverfishRoot"},
                {"net/minecraft/client/model/WitherBossModel", "(F)V", "witherRoot"},
                {"net/minecraft/client/model/ShulkerModel", "()V", "shulkerRoot"},
        };
        for (String[] k : cases) {
            ClassNode node = subclass("mod/Renderer", "java/lang/Object");
            MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "model", "()Ljava/lang/Object;", null, null);
            m.instructions.add(new TypeInsnNode(Opcodes.NEW, k[0]));
            m.instructions.add(new InsnNode(Opcodes.DUP));
            if (k[1].contains("F")) m.instructions.add(new InsnNode(Opcodes.FCONST_0));
            if (k[1].contains("Z")) m.instructions.add(new InsnNode(Opcodes.ICONST_1));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, k[0], "<init>", k[1], false));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            m.maxStack = 4;
            node.methods.add(m);
            migrate(node);
            List<MethodInsnNode> c = calls(m);
            assertEquals(List.of(k[2], "<init>"), c.stream().map(x -> x.name).toList(), k[0]);
            assertEquals("(L" + PART + ";)V", c.get(1).desc, k[0]);
        }
    }

    @Test
    void aSubclassedBlockRenderDispatcherGetsTheGamesBlockEntityItemRenderer() {
        String owner = "net/minecraft/client/renderer/block/BlockRenderDispatcher";
        ClassNode node = subclass("mod/CustomDispatcher", owner);
        String old = "(Lnet/minecraft/client/renderer/block/BlockModelShaper;Lnet/minecraft/client/color/block/BlockColors;)V";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", old, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, owner, "<init>", old, false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 3;
        m.maxLocals = 3;
        node.methods.add(m);
        migrate(node);
        List<MethodInsnNode> c = calls(m);
        assertEquals(List.of("blockEntityItemRenderer", "<init>"), c.stream().map(x -> x.name).toList());
        assertEquals("(Lnet/minecraft/client/renderer/block/BlockModelShaper;Lnet/minecraft/client/renderer/BlockEntityWithoutLevelRenderer;"
                + "Lnet/minecraft/client/color/block/BlockColors;)V", c.get(1).desc);
    }
}
