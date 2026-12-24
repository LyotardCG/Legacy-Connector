package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.invoke.MethodHandles;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A Scala lambda as a Supplier that declared the bridge {@code ()IForgeRegistryEntry}: with that type erased to Object the bridge equals
 * {@code get()Object} and the JVM refused the generated lambda class (bdlib's RegistryManager, Advanced Generators did not construct).
 */
class LambdaBridges1201Test {
    static final Handle ALT = new Handle(Opcodes.H_INVOKESTATIC, LambdaBridges1201.LMF, "altMetafactory",
            "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;[Ljava/lang/Object;)Ljava/lang/invoke/CallSite;", false);

    /** A class in this test's package: static make() returns a Supplier made by altMetafactory with the given trailing arguments. */
    static ClassNode lambdaClass(String name, Object... tail) {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER;
        c.name = "org/kylepitcock/legacyconnector/loader/transform/" + name;
        c.superName = "java/lang/Object";
        MethodNode body = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, "lambda$0", "()Ljava/lang/Object;", null, null);
        body.instructions.add(new LdcInsnNode("entry"));
        body.instructions.add(new InsnNode(Opcodes.ARETURN));
        c.methods.add(body);
        MethodNode make = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make", "()Ljava/util/function/Supplier;", null, null);
        Object[] args = new Object[3 + tail.length];
        args[0] = Type.getMethodType("()Ljava/lang/Object;");
        args[1] = new Handle(Opcodes.H_INVOKESTATIC, c.name, "lambda$0", "()Ljava/lang/Object;", false);
        args[2] = Type.getMethodType("()Ljava/lang/Object;");
        System.arraycopy(tail, 0, args, 3, tail.length);
        make.instructions.add(new InvokeDynamicInsnNode("get", "()Ljava/util/function/Supplier;", ALT, args));
        make.instructions.add(new InsnNode(Opcodes.ARETURN));
        c.methods.add(make);
        return c;
    }

    static Object run(ClassNode c) throws Throwable {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        c.accept(w);
        Class<?> k = MethodHandles.lookup().defineClass(w.toByteArray());
        Supplier<?> s = (Supplier<?>) k.getMethod("make").invoke(null);
        return s.get();
    }

    @Test
    void aBridgeEqualToTheInterfaceMethodIsDropped() throws Throwable {
        Type erased = Type.getMethodType("()Ljava/lang/Object;");
        ClassNode before = lambdaClass("LambdaBridgesBefore", LambdaBridges1201.FLAG_BRIDGES, 1, erased);
        Throwable t = assertThrows(Throwable.class, () -> run(before));
        assertTrue(String.valueOf(t).contains("Duplicate") || String.valueOf(t.getCause()).contains("Duplicate"), String.valueOf(t));

        ClassNode after = lambdaClass("LambdaBridgesAfter", LambdaBridges1201.FLAG_BRIDGES, 1, erased);
        assertEquals(1, LambdaBridges1201.apply(after));
        assertEquals("entry", run(after));
    }

    @Test
    void distinctBridgesAndMarkersStayAndDuplicatesGo() {
        ClassNode c = lambdaClass("LambdaBridgesMarkers", LambdaBridges1201.FLAG_MARKERS | LambdaBridges1201.FLAG_BRIDGES,
                3, Type.getObjectType("java/io/Serializable"), Type.getObjectType("java/util/function/Supplier"), Type.getObjectType("java/io/Serializable"),
                2, Type.getMethodType("()Ljava/lang/String;"), Type.getMethodType("()Ljava/lang/String;"));
        assertEquals(1, LambdaBridges1201.apply(c));
        InvokeDynamicInsnNode indy = (InvokeDynamicInsnNode) c.methods.get(1).instructions.getFirst();
        assertEquals(java.util.List.of(1, Type.getObjectType("java/io/Serializable"), 1, Type.getMethodType("()Ljava/lang/String;")),
                java.util.List.of(indy.bsmArgs).subList(4, 8));
        assertEquals(8, indy.bsmArgs.length);
        assertEquals(0, LambdaBridges1201.apply(c));
    }

    @Test
    void cleanBridgesAreLeftAlone() throws Throwable {
        ClassNode c = lambdaClass("LambdaBridgesClean", LambdaBridges1201.FLAG_BRIDGES, 1, Type.getMethodType("()Ljava/lang/String;"));
        assertFalse(LambdaBridges1201.clean((InvokeDynamicInsnNode) c.methods.get(1).instructions.getFirst()));
    }
}
