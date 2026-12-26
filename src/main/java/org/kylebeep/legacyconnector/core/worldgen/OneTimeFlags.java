package org.kylebeep.legacyconnector.core.worldgen;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Whether a legacy world generator builds things once per world and notes that in a static flag of its own: {@code if (spawnTower) { spawnTower = false;
 * new Tower().generate(...); }}. The old game ran a generator once per chunk. A deep pass (ores only, before the normal pass) would use the flag up: the
 * building's blocks are refused there and the normal pass finds it built. Such a generator has no deep pass and keeps all its ores in the normal one.
 *
 * <p>Read from the class: a static boolean that {@code generate}, or a method of the class it calls, tests and sets, and that the class sets to one
 * constant only. A flag set to both is a guard against running inside itself; one it only tests is a setting.
 */
public final class OneTimeFlags {
    private static final Map<Class<?>, Boolean> KNOWN = new ConcurrentHashMap<>();

    private OneTimeFlags() {}

    public static boolean has(Class<?> generator) {
        return KNOWN.computeIfAbsent(generator, OneTimeFlags::read);
    }

    private static boolean read(Class<?> generator) {
        try (InputStream in = generator.getResourceAsStream("/" + generator.getName().replace('.', '/') + ".class")) {
            return in != null && has(in.readAllBytes());
        } catch (IOException | RuntimeException e) {
            return false; // unreadable: as before
        }
    }

    static boolean has(byte[] code) {
        ClassReader reader = new ClassReader(code);
        String self = reader.getClassName();
        Map<String, Method> methods = new HashMap<>();
        Map<String, Integer> stored = new HashMap<>(); // bit 1: false, bit 2: true
        reader.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                if (name.equals("<clinit>")) return null;
                Method method = methods.computeIfAbsent(name + desc, k -> new Method(new HashSet<>(), new HashSet<>(), new HashSet<>()));
                return new MethodVisitor(Opcodes.ASM9) {
                    private int constant;
                    private String read;

                    @Override
                    public void visitFieldInsn(int op, String owner, String field, String type) {
                        boolean flag = type.equals("Z") && owner.equals(self);
                        int value = constant;
                        other();
                        if (flag && op == Opcodes.GETSTATIC) read = field;
                        if (flag && op == Opcodes.PUTSTATIC && value != 0) {
                            method.stored.add(field);
                            stored.merge(field, value, (a, b) -> a | b);
                        }
                    }

                    @Override
                    public void visitInsn(int op) {
                        other();
                        if (op == Opcodes.ICONST_0) constant = 1;
                        if (op == Opcodes.ICONST_1) constant = 2;
                    }

                    @Override
                    public void visitJumpInsn(int op, org.objectweb.asm.Label to) {
                        if (read != null && (op == Opcodes.IFEQ || op == Opcodes.IFNE)) method.tested.add(read);
                        other();
                    }

                    private void other() {
                        constant = 0;
                        read = null;
                    }

                    @Override
                    public void visitVarInsn(int op, int slot) {
                        other();
                    }

                    @Override
                    public void visitIntInsn(int op, int operand) {
                        other();
                    }

                    @Override
                    public void visitTypeInsn(int op, String type) {
                        other();
                    }

                    @Override
                    public void visitLdcInsn(Object value) {
                        other();
                    }

                    @Override
                    public void visitMethodInsn(int op, String owner, String m, String d, boolean itf) {
                        if (owner.equals(self)) method.calls.add(m + d);
                        other();
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        Set<String> run = new HashSet<>(), tested = new HashSet<>(), used = new HashSet<>();
        ArrayDeque<String> open = new ArrayDeque<>();
        for (String m : methods.keySet()) if (m.startsWith("generate(") && run.add(m)) open.add(m);
        while (!open.isEmpty()) {
            Method m = methods.get(open.poll());
            tested.addAll(m.tested);
            used.addAll(m.stored);
            for (String next : m.calls) if (methods.containsKey(next) && run.add(next)) open.add(next);
        }
        tested.retainAll(used);
        for (String flag : tested) if (stored.get(flag) != 3) return true;
        return false;
    }

    /** What one method does: the flags it tests and sets to a constant, the methods of its own class it calls. */
    private record Method(Set<String> tested, Set<String> stored, Set<String> calls) {}
}
