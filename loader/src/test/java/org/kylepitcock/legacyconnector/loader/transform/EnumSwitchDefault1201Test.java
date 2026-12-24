package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** The throwing default of an exhaustive switch over a game enum, in an override of a game method, becomes a super call. */
class EnumSwitchDefault1201Test implements Opcodes {
    private static final String MOB = "net/minecraft/world/entity/Mob";
    private static final String STACK = "net/minecraft/world/item/ItemStack";
    private static final String SLOT = "net/minecraft/world/entity/EquipmentSlot";
    private static final String GET = "(L" + SLOT + ";)L" + STACK + ";";

    @BeforeAll
    static void index() {
        Mc1201Hierarchy.setMinecraftForTests(Map.of(MOB, new String[] {"java/lang/Object"}));
        McMembers1201.setForTests(Map.of(MOB, new McMembers1201.Members(Set.of("<init>()V", "getItemBySlot" + GET), Set.of())));
    }

    @AfterAll
    static void restore() {
        McMembers1201.setForTests(null);
        Mc1201Hierarchy.setMinecraftForTests(null);
    }

    /** {@code switch (slot.getType()) { case HAND -> a; case ARMOR -> b; }} as javac compiles it, in a method {@code name}. */
    private static ClassNode crow(String name) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "mod/Crow";
        n.superName = MOB;
        MethodNode m = (MethodNode) n.visitMethod(ACC_PUBLIC, name, GET, null, null);
        m.visitCode();
        Label hand = new Label(), armor = new Label(), dflt = new Label(), end = new Label();
        m.visitFieldInsn(GETSTATIC, "mod/Crow$1", "$SwitchMap$net$minecraft$world$entity$EquipmentSlot$Type", "[I");
        m.visitVarInsn(ALOAD, 1);
        m.visitMethodInsn(INVOKEVIRTUAL, SLOT, "ordinal", "()I", false);
        m.visitInsn(IALOAD);
        m.visitLookupSwitchInsn(dflt, new int[] {1, 2}, new Label[] {hand, armor});
        m.visitLabel(dflt);
        m.visitTypeInsn(NEW, "java/lang/IncompatibleClassChangeError");
        m.visitInsn(DUP);
        m.visitMethodInsn(INVOKESPECIAL, "java/lang/IncompatibleClassChangeError", "<init>", "()V", false);
        m.visitInsn(ATHROW);
        m.visitLabel(hand);
        m.visitInsn(ACONST_NULL);
        m.visitJumpInsn(GOTO, end);
        m.visitLabel(armor);
        m.visitInsn(ACONST_NULL);
        m.visitLabel(end);
        m.visitInsn(ARETURN);
        m.visitMaxs(2, 2);
        m.visitEnd();
        return n;
    }

    private static boolean throwsIcce(ClassNode n) {
        for (AbstractInsnNode in : n.methods.get(0).instructions) {
            if (in instanceof TypeInsnNode t && t.desc.equals("java/lang/IncompatibleClassChangeError")) return true;
        }
        return false;
    }

    @Test
    void anOverrideAnswersANewConstantAsTheGameDoes() {
        ClassNode c = crow("getItemBySlot");
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        assertEquals(1, EnumSwitchDefault1201.apply(c, Map.of(c.name, c), h));
        assertFalse(throwsIcce(c));
        boolean superCall = false;
        for (AbstractInsnNode in : c.methods.get(0).instructions) {
            if (in instanceof MethodInsnNode mi && mi.getOpcode() == INVOKESPECIAL && mi.owner.equals(MOB) && mi.name.equals("getItemBySlot")) superCall = true;
        }
        assertTrue(superCall, "the default calls the overridden game method");
    }

    @Test
    void aMethodOverridingNothingKeepsTheThrow() {
        ClassNode c = crow("slotItem");
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        assertEquals(0, EnumSwitchDefault1201.apply(c, Map.of(c.name, c), h));
        assertTrue(throwsIcce(c));
    }
}
