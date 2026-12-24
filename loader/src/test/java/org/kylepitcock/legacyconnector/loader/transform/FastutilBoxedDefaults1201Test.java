package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** fastutil 8.5 (the test classpath's, as the host's) removed the boxed Map defaults 1.16's fastutil had; calls of them become the Map call they made. */
class FastutilBoxedDefaults1201Test implements Opcodes {
    @Test
    void aRemovedBoxedComputeIfAbsentBecomesTheMapCall() {
        MethodInsnNode c = call(INVOKEVIRTUAL, "it/unimi/dsi/fastutil/floats/Float2ObjectAVLTreeMap", "computeIfAbsent",
                "(Ljava/lang/Float;Ljava/util/function/Function;)Ljava/lang/Object;");
        MethodNode m = method(c);
        assertEquals(1, FastutilBoxedDefaults1201.apply(owner(m)));
        assertEquals("java/util/Map.computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;", c.owner + "." + c.name + c.desc);
        assertEquals(INVOKEINTERFACE, c.getOpcode());
    }

    @Test
    void aBoxedOverloadFastutil85KeptStays() {
        // Int2IntMap.putIfAbsent(Integer, Integer) is still in 8.5: the call is valid and keeps its own method
        MethodInsnNode c = call(INVOKEINTERFACE, "it/unimi/dsi/fastutil/ints/Int2IntMap", "putIfAbsent", "(Ljava/lang/Integer;Ljava/lang/Integer;)Ljava/lang/Integer;");
        assertEquals(0, FastutilBoxedDefaults1201.apply(owner(method(c))));
        assertEquals("it/unimi/dsi/fastutil/ints/Int2IntMap", c.owner);
    }

    @Test
    void aRemovedBoxedMergeOnAnInterfaceBecomesTheMapCall() {
        MethodInsnNode c = call(INVOKEINTERFACE, "it/unimi/dsi/fastutil/ints/Int2ObjectMap", "merge",
                "(Ljava/lang/Integer;Ljava/lang/Object;Ljava/util/function/BiFunction;)Ljava/lang/Object;");
        assertEquals(1, FastutilBoxedDefaults1201.apply(owner(method(c))));
        assertEquals("java/util/Map.merge(Ljava/lang/Object;Ljava/lang/Object;Ljava/util/function/BiFunction;)Ljava/lang/Object;", c.owner + "." + c.name + c.desc);
        AbstractInsnNode next = c.getNext();
        assertEquals(RETURN, next.getOpcode(), "an Object result needs no cast");
    }

    @Test
    void primitiveOverloadsAndOtherTypesStay() {
        assertFalse(FastutilBoxedDefaults1201.isRemoved("it/unimi/dsi/fastutil/floats/Float2ObjectAVLTreeMap", "computeIfAbsent",
                "(FLit/unimi/dsi/fastutil/floats/Float2ObjectFunction;)Ljava/lang/Object;"));
        assertFalse(FastutilBoxedDefaults1201.isRemoved("it/unimi/dsi/fastutil/floats/Float2ObjectAVLTreeMap", "computeIfAbsent",
                "(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;"));
        MethodInsnNode get = call(INVOKEINTERFACE, "it/unimi/dsi/fastutil/ints/Int2IntMap", "get", "(Ljava/lang/Object;)Ljava/lang/Integer;");
        assertEquals(0, FastutilBoxedDefaults1201.apply(owner(method(get))));
    }

    @Test
    void everyTableRowIsAbsentFromTheHostFastutil() throws Exception {
        // the test classpath's fastutil is the host's (8.5.12): none of the removed defaults may exist there, and each interface must
        for (String row : FastutilBoxedDefaults1201.removed()) {
            int dot = row.indexOf('.'), paren = row.indexOf('(');
            Class<?> itf = Class.forName(row.substring(0, dot).replace('/', '.'), false, getClass().getClassLoader());
            String name = row.substring(dot + 1, paren), desc = row.substring(paren);
            for (java.lang.reflect.Method m : itf.getMethods()) {
                assertFalse(m.getName().equals(name) && org.objectweb.asm.Type.getMethodDescriptor(m).equals(desc), row);
            }
        }
        assertTrue(FastutilBoxedDefaults1201.removed().size() > 100);
    }

    private static MethodInsnNode call(int op, String owner, String name, String desc) {
        return new MethodInsnNode(op, owner, name, desc, op == INVOKEINTERFACE);
    }

    private static MethodNode method(MethodInsnNode c) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "use", "()V", null, null);
        m.instructions.add(c);
        m.instructions.add(new InsnNode(RETURN));
        return m;
    }

    private static ClassNode owner(MethodNode m) {
        ClassNode n = new ClassNode();
        n.name = "m/Use";
        n.superName = "java/lang/Object";
        n.methods = new ArrayList<>(List.of(m));
        return n;
    }
}
