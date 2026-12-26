package org.kylebeep.legacyconnector.v1_7_10.client;

import java.io.IOException;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Whether a mod's class that overrides a method of a shim class still runs the shim's. */
final class SuperCalls {
    private SuperCalls() {}

    /** Whether every class below the shim that declares the method calls the one it overrides (from any of its methods). True when none declares it. */
    static boolean made(Class<?> cls, String name, String desc) {
        for (Class<?> c = cls; c != null && !c.getName().startsWith("legacyconnector."); c = c.getSuperclass()) {
            if (!made(c.getName(), read(c), name, desc)) return false;
        }
        return true;
    }

    private static byte[] read(Class<?> c) {
        try (var in = c.getResourceAsStream(c.getName().substring(c.getName().lastIndexOf('.') + 1) + ".class")) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    /** A class that cannot be read counts as one that makes the call: nearly all do. */
    private static boolean made(String cls, byte[] bytes, String name, String desc) {
        if (bytes == null) return true;
        boolean[] found = new boolean[2]; // declared, called
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String method, String type, String signature, String[] exceptions) {
                if (method.equals(name) && type.equals(desc)) found[0] = true;
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String called, String calledDesc, boolean itf) {
                        if (opcode == Opcodes.INVOKESPECIAL && called.equals(name) && calledDesc.equals(desc) && !owner.equals(cls.replace('.', '/'))) found[1] = true;
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return !found[0] || found[1];
    }
}
