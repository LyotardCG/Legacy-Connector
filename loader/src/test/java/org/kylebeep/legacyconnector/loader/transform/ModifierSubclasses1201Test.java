package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * An anonymous subclass of the attribute modifier computing its amount, built in its outer class's constructor: the subclass extends the layer's
 * modifier class, and the construction becomes a 1.21.1 modifier remembering its source.
 */
class ModifierSubclasses1201Test {
    private static final String SUB = "mod/Mob$1";
    private static final String OP = "Lnet/minecraft/world/entity/ai/attributes/AttributeModifier$Operation;";
    private static final String CTOR = "(Lmod/Mob;Ljava/util/UUID;Ljava/lang/String;D" + OP + ")V";

    private static ClassNode subclass() {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.name = SUB;
        node.superName = ModifierSubclasses1201.MODIFIER;
        MethodNode init = new MethodNode(0, "<init>", CTOR, null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        init.instructions.add(new VarInsnNode(Opcodes.DLOAD, 4));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 6));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, ModifierSubclasses1201.MODIFIER, "<init>",
                "(Ljava/util/UUID;Ljava/lang/String;D" + OP + ")V", false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(init);
        MethodNode amount = new MethodNode(Opcodes.ACC_PUBLIC, "getAmount", "()D", null, null);
        amount.instructions.add(new LdcInsnNode(2.0));
        amount.instructions.add(new InsnNode(Opcodes.DRETURN));
        node.methods.add(amount);
        return node;
    }

    /** {@code Mob() { super(); this.modifier = new Mob$1(this, uuid, "x", 0, op); }}: one super call and one construction. */
    private static ClassNode outer() {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.name = "mod/Mob";
        node.superName = "java/lang/Object";
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new TypeInsnNode(Opcodes.NEW, SUB));
        init.instructions.add(new InsnNode(Opcodes.DUP));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        init.instructions.add(new LdcInsnNode("x"));
        init.instructions.add(new InsnNode(Opcodes.DCONST_0));
        init.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, SUB, "<init>", CTOR, false));
        init.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.PUTFIELD, "mod/Mob", "modifier",
                "L" + ModifierSubclasses1201.MODIFIER + ";"));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(init);
        return node;
    }

    private static List<String> calls(ClassNode node) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : node.methods) {
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in instanceof MethodInsnNode c) out.add(c.getOpcode() + " " + c.owner + "." + c.name);
            }
        }
        return out;
    }

    @Test
    void theSubclassExtendsTheLayersModifierAndItsConstructionBecomesTheRecord() {
        ClassNode sub = subclass();
        ClassNode outer = outer();
        Set<String> subs = Set.of(SUB);
        assertTrue(ModifierSubclasses1201.apply(sub, subs::contains, (o, m) -> true) > 0);
        assertTrue(ModifierSubclasses1201.apply(outer, subs::contains, (o, m) -> true) > 0);
        assertEquals(ModifierSubclasses1201.BASE, sub.superName);
        assertEquals(List.of(Opcodes.INVOKESPECIAL + " " + ModifierSubclasses1201.BASE + ".<init>"), calls(sub));
        // Object's super call is left alone; the construction is followed by the record
        assertEquals(List.of(Opcodes.INVOKESPECIAL + " java/lang/Object.<init>", Opcodes.INVOKESPECIAL + " " + SUB + ".<init>",
                Opcodes.INVOKESTATIC + " " + ModifierSubclasses1201.BASE + ".record"), calls(outer));
    }

    @Test
    void aClassThatIsNotASubclassIsUntouched() {
        ClassNode outer = outer();
        assertEquals(0, ModifierSubclasses1201.apply(outer, n -> false, (o, m) -> true));
    }
}
