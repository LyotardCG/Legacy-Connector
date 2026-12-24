package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forge 36's {@code VersionChecker.CheckResult} had public final fields; Forge 37 made it a record, whose fields are private. A 1.16.5 mod reading
 * {@code result.status} (an update notice in a mod's manual, read in common setup) failed with IllegalAccessError, which ended the whole handler.
 */
class VersionCheckResult1165Test {
    private static final String RESULT = "net/neoforged/fml/VersionChecker$CheckResult";

    @Test
    void fieldReadsCallTheRecordAccessors() {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Manual";
        node.superName = "java/lang/Object";
        String status = "Lnet/neoforged/fml/VersionChecker$Status;";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "status", "(L" + RESULT + ";)" + status, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, RESULT, "status", status));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 1;
        m.maxLocals = 1;
        node.methods.add(m);
        MethodNode changes = new MethodNode(Opcodes.ACC_STATIC, "changes", "(L" + RESULT + ";)Ljava/util/Map;", null, null);
        changes.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        changes.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, RESULT, "changes", "Ljava/util/Map;"));
        changes.instructions.add(new InsnNode(Opcodes.ARETURN));
        changes.maxStack = 1;
        changes.maxLocals = 1;
        node.methods.add(changes);

        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.loadChain(ForwardStage.chainFrom("1.16.5")));

        for (MethodNode x : new MethodNode[] {m, changes}) {
            assertTrue(Arrays.stream(x.instructions.toArray()).noneMatch(i -> i instanceof FieldInsnNode), x.name + ": no field read is left");
            MethodInsnNode call = Arrays.stream(x.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> (MethodInsnNode) i).findFirst().orElseThrow();
            assertEquals("org/kylepitcock/legacyconnector/v1_16_5/migrate/Forge1165", call.owner);
            assertEquals(x == m ? "checkStatus" : "checkChanges", call.name);
            assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
        }
    }
}
