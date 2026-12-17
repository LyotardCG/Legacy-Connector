package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Annotated handlers of a generic event declared for one type argument get the type guard; others are left alone. */
class GenericEventGuards1201Test implements Opcodes {
    private static MethodNode handler(String name, String desc, String signature, boolean annotated, int access) {
        MethodNode m = new MethodNode(access, name, desc, signature, null);
        if (annotated) m.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode(GenericEventGuards1201.SUBSCRIBE)));
        m.instructions.add(new InsnNode(RETURN));
        return m;
    }

    @Test
    void handlersDeclaredForOneTypeGetTheGuard() {
        ClassNode n = new ClassNode();
        n.name = "test/Handlers";
        n.superName = "java/lang/Object";
        MethodNode power = handler("onPower", "(Ltest/RegEvent;)V", "(Ltest/RegEvent<Ltest/Power<**>;>;)V", true, ACC_PUBLIC | ACC_STATIC);
        MethodNode inner = handler("onInner", "(Ltest/RegEvent;)V", "(Ltest/RegEvent<Ltest/Outer$Kind;>;)V", true, ACC_PUBLIC);
        MethodNode any = handler("onAny", "(Ltest/RegEvent;)V", "(Ltest/RegEvent<*>;)V", true, ACC_PUBLIC | ACC_STATIC);
        MethodNode bounded = handler("onBounded", "(Ltest/RegEvent;)V", "(Ltest/RegEvent<+Ltest/Power;>;)V", true, ACC_PUBLIC | ACC_STATIC);
        MethodNode plain = handler("notAHandler", "(Ltest/RegEvent;)V", "(Ltest/RegEvent<Ltest/Power;>;)V", false, ACC_PUBLIC | ACC_STATIC);
        MethodNode attach = handler("onAttach", "(L" + AttachGuards1201.EVENT + ";)V", "(L" + AttachGuards1201.EVENT + "<Lnet/minecraft/world/entity/Entity;>;)V",
                true, ACC_PUBLIC | ACC_STATIC);
        n.methods.addAll(List.of(power, inner, any, bounded, plain, attach));
        assertEquals(2, GenericEventGuards1201.apply(n));
        assertGuard(power, 0, "test.Power");
        assertGuard(inner, 1, "test.Outer$Kind");
        for (MethodNode m : List.of(any, bounded, plain, attach)) assertEquals(1, m.instructions.size(), m.name);
    }

    private static void assertGuard(MethodNode m, int slot, String type) {
        var first = m.instructions.getFirst();
        assertEquals(slot, ((org.objectweb.asm.tree.VarInsnNode) first).var);
        assertEquals(type, ((LdcInsnNode) first.getNext()).cst);
        MethodInsnNode call = (MethodInsnNode) first.getNext().getNext();
        assertEquals(GenericEventGuards1201.HELPER + ".genericMismatch(Ljava/lang/Object;Ljava/lang/String;)Z", call.owner + "." + call.name + call.desc);
    }

    @Test
    void typeArguments() {
        assertEquals("a/B", GenericEventGuards1201.firstTypeArgument("(La/E<La/B;>;)V"));
        assertEquals("a/B", GenericEventGuards1201.firstTypeArgument("(La/E<La/B<La/C;>;La/D;>;)V"));
        assertNull(GenericEventGuards1201.firstTypeArgument("(La/E<TT;>;)V"));
        assertNull(GenericEventGuards1201.firstTypeArgument("(La/E;)V"));
        assertNull(GenericEventGuards1201.firstTypeArgument("(La/E<-La/B;>;)V"));
    }
}
