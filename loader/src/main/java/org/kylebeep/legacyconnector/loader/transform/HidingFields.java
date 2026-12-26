package org.kylebeep.legacyconnector.loader.transform;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * A mod class with a field of its own named like a game field it inherits ({@code head} in a model that also uses {@code field_78116_c}, Mojang's
 * {@code head}): two fields on Forge, which ran with SRG ids. Once the id has Mojang's name, an access through the mod's class finds the mod's field, which
 * hides the game's (a null part, the wrong value). The access is made through the superclass above the hiding field instead, where the inherited one is found;
 * no field is renamed. The field side of {@link SelfCallCollisions}; run on the jar's classes before its SRG ids are renamed.
 */
final class HidingFields {
    private HidingFields() {}

    private record Fields(String superName, Set<String> own) {}

    /**
     * @param classes the jar's classes by internal name, changed in place
     * @param srgName the Mojang name of an SRG field id, or null when the name is not one
     * @return the number of accesses moved to a superclass
     */
    static int apply(Map<String, byte[]> classes, Function<String, String> srgName) {
        Map<String, Fields> jar = new HashMap<>();
        for (byte[] data : classes.values()) {
            try {
                ClassReader r = new ClassReader(data);
                Set<String> own = new HashSet<>();
                r.accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override
                    public FieldVisitor visitField(int access, String name, String desc, String signature, Object value) {
                        own.add(name + ":" + desc);
                        return null;
                    }
                }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                jar.put(r.getClassName(), new Fields(r.getSuperName(), own));
            } catch (RuntimeException e) {
                // an unreadable class is reported where it is translated
            }
        }
        int[] moved = {0};
        for (Map.Entry<String, byte[]> e : classes.entrySet()) {
            if (!jar.containsKey(e.getKey())) continue;
            int before = moved[0];
            try {
                ClassReader reader = new ClassReader(e.getValue());
                if (!names(reader, jar, srgName)) continue;
                ClassWriter writer = new ClassWriter(reader, 0);
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                        return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, desc, signature, exceptions)) {
                            @Override
                            public void visitFieldInsn(int opcode, String owner, String field, String fieldDesc) {
                                String to = owner(jar, srgName, owner, field, fieldDesc);
                                if (!to.equals(owner)) moved[0]++;
                                super.visitFieldInsn(opcode, to, field, fieldDesc);
                            }
                        };
                    }
                }, 0);
                if (moved[0] != before) e.setValue(writer.toByteArray());
            } catch (RuntimeException ex) {
                moved[0] = before; // its code cannot be read: left as it is, and reported where it is translated
            }
        }
        return moved[0];
    }

    /** Whether the class's constant pool names a field whose access moves: nearly no class does, and those are not written anew. */
    private static boolean names(ClassReader r, Map<String, Fields> jar, Function<String, String> srgName) {
        char[] buffer = new char[r.getMaxStringLength()];
        for (int i = 1; i < r.getItemCount(); i++) {
            int at = r.getItem(i);
            if (at == 0 || r.readByte(at - 1) != 9) continue; // CONSTANT_Fieldref: class, name and type
            int type = r.getItem(r.readUnsignedShort(at + 2));
            String owner = r.readClass(at, buffer);
            if (!owner(jar, srgName, owner, r.readUTF8(type, buffer), r.readUTF8(type + 2, buffer)).equals(owner)) return true;
        }
        return false;
    }

    /** The superclass of the topmost jar class from {@code owner} up that has a field of the id's Mojang name; {@code owner} when none has. */
    private static String owner(Map<String, Fields> jar, Function<String, String> srgName, String owner, String field, String desc) {
        String mojang = srgName.apply(field);
        if (mojang == null || mojang.equals(field)) return owner;
        String out = owner;
        Set<String> seen = new HashSet<>();
        for (String c = owner; c != null && seen.add(c); ) {
            Fields f = jar.get(c);
            if (f == null || f.own.contains(field + ":" + desc)) break; // the game's class, or a mixin that shadows the id itself
            if (f.own.contains(mojang + ":" + desc)) out = f.superName;
            c = f.superName;
        }
        return out;
    }
}
