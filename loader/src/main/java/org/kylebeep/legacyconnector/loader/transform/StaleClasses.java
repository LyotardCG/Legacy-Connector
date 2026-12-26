package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Classes a jar carries over from a build of itself for an older Minecraft release (the author's output folder was not cleaned): their short game names belong to another obfuscation, so
 * the join table of the jar's own release turns them into unrelated classes (a Beta {@code World} became {@code argo.jdom.JsonNodeBuilder}). The original game never loaded them.
 *
 * <p>A class counts as left over when both hold: fewer than {@link #MIN_SHARE} of at least {@link #MIN_REFS} distinct obfuscated member references exist in the release, and no other class
 * of the jar names it (in code, a descriptor or a string), except classes that are left over themselves. A class something still uses stays and is reported by the link check.
 */
final class StaleClasses {
    static final int MIN_REFS = 8;
    static final double MIN_SHARE = 0.6;

    private StaleClasses() {}

    /** The left-over classes of {@code classes}; {@code entryPoints} (mod classes, classes other jars extend) are never among them. */
    static Set<String> find(Notch125To147.Table table, Map<String, byte[]> classes, Set<String> entryPoints) {
        Set<String> stale = new TreeSet<>();
        for (var e : classes.entrySet()) {
            String name = e.getKey();
            if (entryPoints.contains(name) || name.substring(name.lastIndexOf('/') + 1).startsWith("mod_")) continue;
            if (misfits(table, classes.keySet(), e.getValue())) stale.add(name);
        }
        if (stale.isEmpty()) return stale;
        Map<String, Set<String>> namedBy = new HashMap<>();
        for (var e : classes.entrySet()) namedBy.put(e.getKey(), names(e.getValue()));
        // a class that stays keeps what it names, which in turn keeps what that names
        boolean changed = true;
        while (changed) {
            changed = false;
            for (var e : namedBy.entrySet()) if (!stale.contains(e.getKey()) && stale.removeAll(e.getValue())) changed = true;
        }
        return stale;
    }

    private static boolean misfits(Notch125To147.Table table, Set<String> own, byte[] bytes) {
        Set<String> seen = new HashSet<>();
        int[] hits = {0};
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitFieldInsn(int op, String owner, String n, String d) {
                        count(owner, n, d);
                    }

                    @Override
                    public void visitMethodInsn(int op, String owner, String n, String d, boolean itf) {
                        count(owner, n, d);
                    }
                };
            }

            private void count(String owner, String n, String d) {
                if (owner.indexOf('/') >= 0 || owner.startsWith("[") || n.length() > 3 || own.contains(owner) || !seen.add(owner + "." + n + " " + d)) return;
                // a member inherited from a superclass is named through the receiver's class
                if (table.knows(owner, n, d) || table.hasClass(owner) && table.knowsLoose(n, d)) hits[0]++;
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return seen.size() >= MIN_REFS && hits[0] < MIN_SHARE * seen.size();
    }

    /** Every class name the class mentions: types in code and descriptors, and strings that could be a name for {@code Class.forName}. */
    private static Set<String> names(byte[] bytes) {
        Set<String> out = new HashSet<>();
        Remapper collect = new Remapper() {
            @Override
            public String map(String internalName) {
                out.add(internalName);
                return internalName;
            }

            @Override
            public String mapSignature(String signature, boolean typeSignature) {
                return signature; // may be damaged in jars of the era; the descriptors name the same classes
            }
        };
        new ClassReader(bytes).accept(new ClassRemapper(new ClassVisitor(Opcodes.ASM9, new ClassWriter(0)) {
            @Override
            public FieldVisitor visitField(int access, String name, String desc, String sig, Object value) {
                if (value instanceof String s) out.add(s.replace('.', '/'));
                return super.visitField(access, name, desc, sig, value);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, desc, sig, ex)) {
                    @Override
                    public void visitLdcInsn(Object value) {
                        if (value instanceof String s) out.add(s.replace('.', '/'));
                        super.visitLdcInsn(value);
                    }
                };
            }
        }, collect), ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return out;
    }
}
