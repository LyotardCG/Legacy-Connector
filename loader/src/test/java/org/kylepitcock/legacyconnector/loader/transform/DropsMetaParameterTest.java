package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

class DropsMetaParameterTest {
    private static final String WORLD = "legacyconnector/v1_7_10/net/minecraft/world/World";
    private static final String DESC = "(L" + WORLD + ";IIIII)Ljava/util/ArrayList;";

    private static ClassNode block(String name, String desc, boolean writesY) {
        ClassNode c = new ClassNode();
        c.name = "mod/BlockOre";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        if (writesY) {
            m.visitIincInsn(3, 1);
        }
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitVarInsn(Opcodes.ILOAD, 2);
        m.visitVarInsn(Opcodes.ILOAD, 3);
        m.visitVarInsn(Opcodes.ILOAD, 4);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, WORLD, "getBlockMetadata", "(III)I", false);
        m.visitVarInsn(Opcodes.ISTORE, 7);
        m.visitInsn(Opcodes.ACONST_NULL);
        m.visitInsn(Opcodes.ARETURN);
        c.methods.add(m);
        return c;
    }

    private static boolean readsWorldMeta(ClassNode c) {
        for (AbstractInsnNode insn : c.methods.get(0).instructions) {
            if (insn instanceof MethodInsnNode mi && mi.name.equals("getBlockMetadata")) return true;
        }
        return false;
    }

    @Test
    void ownPositionMetadataInGetDropsBecomesTheParameter() {
        ClassNode c = block("getDrops", DESC, false);
        assertEquals(1, DropsMetaParameter.apply(c, LegacyVersion.V1_7_10));
        assertFalse(readsWorldMeta(c));
        AbstractInsnNode first = c.methods.get(0).instructions.getFirst();
        assertTrue(first instanceof VarInsnNode v && v.getOpcode() == Opcodes.ILOAD && v.var == 5);
    }

    @Test
    void otherMethodsAndModifiedCoordinatesStay() {
        ClassNode other = block("onBlockActivated", DESC, false);
        assertEquals(0, DropsMetaParameter.apply(other, LegacyVersion.V1_7_10));
        assertTrue(readsWorldMeta(other));
        ClassNode shifted = block("getDrops", DESC, true);
        assertEquals(0, DropsMetaParameter.apply(shifted, LegacyVersion.V1_7_10));
        assertTrue(readsWorldMeta(shifted));
        ClassNode newer = block("getDrops", DESC, false);
        assertEquals(0, DropsMetaParameter.apply(newer, LegacyVersion.V1_12_2));
    }
}
