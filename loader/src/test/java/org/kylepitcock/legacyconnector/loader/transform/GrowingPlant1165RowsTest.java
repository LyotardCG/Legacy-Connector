package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** 1.16's GrowingPlantBlock.canAttachToBlock(Block), 1.17+'s canAttachTo(BlockState): stage A1 rows (GrowingPlant1165). */
class GrowingPlant1165RowsTest {
    private static final Mc1201Tables CHAIN = Mc1201Tables.loadChain(ForwardStage.chainFrom("1.16.5"));
    private static final String BODY = "net/minecraft/world/level/block/GrowingPlantBodyBlock";
    private static final String OLD = "(Lnet/minecraft/world/level/block/Block;)Z";
    private static final String HELPER = "org/kylepitcock/legacyconnector/v1_16_5/migrate/GrowingPlant1165";

    private static ClassNode plant(String name) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = name;
        node.superName = BODY;
        return node;
    }

    /** {@code boolean name(Block b) { return this.<call>(b); }} through the given opcode and owner. */
    private static MethodNode asking(String name, int opcode, String owner) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, OLD, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new MethodInsnNode(opcode, owner, "canAttachToBlock", OLD, false));
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        m.maxStack = 2;
        m.maxLocals = 2;
        return m;
    }

    private static void migrate(ClassNode node) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, CHAIN);
    }

    private static List<MethodInsnNode> calls(MethodNode m) {
        return Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> (MethodInsnNode) i).toList();
    }

    @Test
    void aCallOfTheOldMethodAsksTheNewOne() {
        ClassNode moss = plant("mod/MossBlock");
        MethodNode survive = asking("check", Opcodes.INVOKEVIRTUAL, "mod/MossBlock");
        moss.methods.add(survive);
        migrate(moss);
        MethodInsnNode call = calls(survive).get(0);
        assertEquals(HELPER, call.owner);
        assertEquals("canAttachToBlock", call.name);
        assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
    }

    @Test
    void anOverrideIsBridgedAndItsSuperCallGoesToTheGameClass() {
        ClassNode vine = plant("mod/VineBlock");
        MethodNode own = asking("canAttachToBlock", Opcodes.INVOKESPECIAL, BODY);
        vine.methods.add(own);
        migrate(vine);
        MethodNode bridge = vine.methods.stream().filter(m -> m.name.equals("canAttachTo") && m.desc.equals("(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
                .findFirst().orElse(null);
        assertNotNull(bridge, "1.21.1's canAttachTo(BlockState) reaches the override");
        assertTrue(calls(bridge).stream().anyMatch(c -> c.owner.equals(HELPER) && c.name.equals("block")), "the state's block is the old argument");
        assertTrue(calls(bridge).stream().anyMatch(c -> c.name.equals("canAttachToBlock") && c.desc.equals(OLD)), "the override answers");
        // the super call is marked around the helper (SuperCalls), as every super call of a bridged method
        assertTrue(calls(own).stream().anyMatch(c -> c.owner.equals(HELPER) && c.name.equals("baseCanAttachToBlock")),
                calls(own).stream().map(c -> c.owner + "." + c.name).toList().toString());
        assertTrue(calls(own).stream().noneMatch(c -> c.getOpcode() == Opcodes.INVOKESPECIAL), "no super call of the old method is left");
    }
}
