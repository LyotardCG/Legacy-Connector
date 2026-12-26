package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** {@code table[Block.getIdFromBlock(block)]} allows for a number the old game did not have; other reads stay as they are. */
class NumberTableReadsTest implements Opcodes {
    private static final String SHIM = "legacyconnector/v1_7_10/", BLOCK = SHIM + "net/minecraft/block/Block", ITEM = SHIM + "net/minecraft/item/Item";

    /** m(Block block, Item item, int i, Object[] own) */
    private static List<String> applied(int expected, Object... code) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "m", "(L" + BLOCK + ";L" + ITEM + ";I[Ljava/lang/Object;)V", null, null);
        m.maxStack = 6;
        m.maxLocals = 6;
        for (Object o : code) m.instructions.add(o instanceof AbstractInsnNode n ? n : new InsnNode((Integer) o));
        m.instructions.add(new InsnNode(RETURN));
        ClassNode c = new ClassNode();
        c.version = V1_8;
        c.name = "mod/Tables";
        c.superName = "java/lang/Object";
        c.methods.add(m);
        assertEquals(expected, NumberTableReads.apply(c, SHIM));
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            if (i instanceof MethodInsnNode call && call.owner.equals(NumberTableReads.HELPER)) out.add(call.name + call.desc);
            else if (i instanceof TypeInsnNode t) out.add("cast " + t.desc);
            else if (i.getOpcode() >= IALOAD && i.getOpcode() <= SALOAD) out.add("load");
        }
        return out;
    }

    private static FieldInsnNode table(String desc) {
        return new FieldInsnNode(GETSTATIC, "mod/Tables", "table", desc);
    }

    private static AbstractInsnNode number(boolean block) {
        return new MethodInsnNode(INVOKESTATIC, block ? BLOCK : ITEM, block ? "getIdFromBlock" : "getIdFromItem", "(L" + (block ? BLOCK : ITEM) + ";)I", false);
    }

    @Test
    void aByteTable() {
        assertEquals(List.of("byteAt(Ljava/lang/Object;II)I"), applied(1, table("[B"), new VarInsnNode(ALOAD, 0), number(true), BALOAD, POP));
    }

    @Test
    void theGamesStatisticsKeepTheirType() {
        assertEquals(List.of("at([Ljava/lang/Object;II)Ljava/lang/Object;", "cast mod/Stat"),
                applied(1, table("[Lmod/Stat;"), new VarInsnNode(ALOAD, 0), number(true), AALOAD, POP));
    }

    @Test
    void theNumberMayStandInALocal() {
        assertEquals(List.of("at([III)I"), applied(1, new VarInsnNode(ALOAD, 1), number(false), new VarInsnNode(ISTORE, 4), table("[I"), new VarInsnNode(ILOAD, 4), IALOAD, POP));
    }

    @Test
    void otherIndexesStay() {
        assertEquals(List.of("load"), applied(0, new VarInsnNode(ALOAD, 0), number(true), POP, table("[I"), new VarInsnNode(ILOAD, 2), IALOAD, POP));
        // the table's type is not known here
        assertEquals(List.of("load"), applied(0, new VarInsnNode(ALOAD, 3), new VarInsnNode(ALOAD, 0), number(true), AALOAD, POP));
    }
}
