package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

class RepeatedMethodsTest {
    /** The walk of ForgeMultipart 1.0.0.219: an interface's methods, then those of each parent, repeats included. */
    private static List<String[]> walk(Class<?> type) throws Exception {
        List<String[]> out = new ArrayList<>();
        ClassNode node = new ClassNode();
        try (var in = type.getResourceAsStream("/" + Type.getInternalName(type) + ".class")) {
            new ClassReader(in.readAllBytes()).accept(node, 0);
        }
        for (MethodNode m : node.methods) if ((m.access & Opcodes.ACC_ABSTRACT) != 0) out.add(new String[]{m.name, m.desc});
        for (Class<?> parent : type.getInterfaces()) out.addAll(walk(parent));
        return out;
    }

    private static byte[] generated(String name, List<String[]> methods, boolean differ) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        int n = 0;
        for (String[] m : methods) {
            var mv = cw.visitMethod(Opcodes.ACC_PUBLIC, m[0], m[1], null, null);
            mv.visitCode();
            mv.visitIntInsn(Opcodes.BIPUSH, differ ? n++ : 7);
            mv.visitInsn(Opcodes.IRETURN);
            mv.visitMaxs(1, 8);
            mv.visitEnd();
        }
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static Class<?> define(byte[] bytes) throws Exception {
        var define = ClassLoader.class.getDeclaredMethod("defineClass", byte[].class, int.class, int.class);
        return (Class<?>) ReflectionCompat.invoke(define, new ClassLoader(RepeatedMethodsTest.class.getClassLoader()) {}, bytes, 0, bytes.length);
    }

    @Test void aPassThroughClassOverTheHostedEnergyInterfacesLoadsWithEachMethodOnce() throws Exception {
        boolean anyRepeats = false;
        for (Class<?> type : List.of(
                legacyconnector.v1_7_10.cofh.api.energy.IEnergyHandler.class,
                legacyconnector.v1_12_2.cofh.api.energy.IEnergyReceiver.class,
                legacyconnector.v1_12_2.cofh.api.energy.IEnergyProvider.class,
                legacyconnector.v1_12_2.cofh.redstoneflux.api.IEnergyReceiver.class)) {
            List<String[]> methods = walk(type);
            var distinct = new HashSet<String>();
            for (String[] m : methods) distinct.add(m[0] + m[1]);
            anyRepeats |= distinct.size() < methods.size();
            var names = new HashSet<String>();
            var declared = define(generated("Pass" + type.getSimpleName(), methods, false)).getDeclaredMethods();
            for (var m : declared) names.add(m.getName() + Type.getMethodDescriptor(m));
            assertEquals(distinct, names, type.getName());
            assertEquals(distinct.size(), declared.length, type.getName());
        }
        assertTrue(anyRepeats, "the walk must meet a repeat, otherwise this test shows nothing");
    }

    @Test void repeatsThatDifferAreStillRefused() {
        var twice = List.of(new String[]{"a", "()I"}, new String[]{"a", "()I"});
        var e = assertThrows(InvocationTargetException.class, () -> define(generated("Differ", twice, true)));
        assertInstanceOf(ClassFormatError.class, e.getCause());
    }

    @Test void aClassWithoutRepeatsIsLeftAlone() {
        assertNull(RepeatedMethods.withoutRepeats(generated("Plain", List.of(new String[]{"a", "()I"}, new String[]{"a", "(I)I"}), false)));
    }
}
