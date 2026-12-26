package org.kylebeep.legacyconnector.loader.transform;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.NotchNames;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

/**
 * Jars for 1.7.10 to 1.12.2 that name Minecraft by its obfuscated names ({@code ave.A()Lave;}). Nearly all mods of these versions are in SRG names, but Forge
 * renamed every class it loaded from obfuscated to SRG names (FMLDeobfuscatingRemapper), so a jar that skipped the reobfuscation to SRG ran as well. The same step
 * is done here before anything else looks at the classes, with the table of the version the jar was built for: the letters mean other classes in each version.
 * (1.4.7 to 1.6.4 jars are named by {@link LegacyRemapper} itself.)  Unlike Forge's, a class that the jar itself or another jar of the set has in the
 * default package keeps its name. A class file that cannot be read stays as it is, as everywhere in the translation.
 */
final class ObfuscatedNames {
    private ObfuscatedNames() {}

    /** Below this share of members the table knows, the jar was obfuscated by another release (the letters change with each one; 1.8 and 1.8.8 are read as 1.8.9). */
    private static final int KNOWN_PERCENT = 60;

    /** {@code others}: the class names of the other jars of the set, for those in the default package. */
    static List<String> apply(LegacyJar jar, Map<String, byte[]> classes, Set<String> others) {
        return apply(jar, classes, others, () -> {});
    }

    /** {@code foreign} hears when the letters are another release's: nothing after this step may read them by this version's table either. */
    static List<String> apply(LegacyJar jar, Map<String, byte[]> classes, Set<String> others, Runnable foreign) {
        LegacyVersion family = jar.version.family();
        if (family != LegacyVersion.V1_7_10 && family != LegacyVersion.V1_12_2 || jar.version.numericIds()) return List.of();
        LegacyVersion built = jar.sourceVersion != null ? jar.sourceVersion : jar.version;
        Map<String, Set<String>> users = new HashMap<>();
        Set<String> named = new TreeSet<>();
        for (Map.Entry<String, byte[]> e : classes.entrySet()) {
            Set<String> bare;
            try {
                bare = bareClasses(e.getValue());
            } catch (RuntimeException unreadable) {
                continue;
            }
            bare.removeIf(n -> classes.containsKey(n) || others.contains(n));
            if (bare.isEmpty()) continue;
            users.put(e.getKey(), bare);
            named.addAll(bare);
        }
        if (users.isEmpty()) return List.of();
        NotchNames table = NotchNames.get(built.id());
        if (table.isEmpty()) {
            // a jar's reference to a class of a missing mod in the default package looks the same: only the obfuscator's short names are worth a line
            named.removeIf(n -> n.length() > 3);
            return named.size() < 3 ? List.of() : List.of("Names Minecraft by obfuscated names of " + built.id() + ", for which there is no table (" + first(named) + ")");
        }
        named.removeIf(n -> table.mcpClass(n) == null);
        if (named.isEmpty()) return List.of();

        Map<String, String[]> locals = new HashMap<>();
        classes.forEach((name, bytes) -> {
            ClassReader r;
            try {
                r = new ClassReader(bytes);
            } catch (RuntimeException unreadable) {
                return;
            }
            String[] up = new String[1 + r.getInterfaces().length];
            up[0] = r.getSuperName();
            System.arraycopy(r.getInterfaces(), 0, up, 1, up.length - 1);
            locals.put(r.getClassName(), up);
        });
        int[] members = {0, 0};
        for (String user : users.keySet()) count(classes.get(user), table, locals, others, members);
        if (members[1] * 100 < members[0] * KNOWN_PERCENT) {
            foreign.run();
            return List.of("Names Minecraft by obfuscated names (" + first(named) + ") that are not those of " + built.id() + ": of " + members[0] + " members it uses the table has "
                    + members[1] + ", so they are left as they are");
        }
        Remapper names = new Remapper() {
            @Override
            public String map(String type) {
                if (type.indexOf('/') >= 0 || locals.containsKey(type) || others.contains(type)) return type;
                String mcp = table.mcpClass(type);
                return mcp == null ? type : mcp;
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                if (owner.startsWith("[") || name.startsWith("<")) return name;
                String srg = table.method(owner, name, desc, locals);
                return srg == null ? name : srg;
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                // by name and type, as Forge: a mod's own field may have the letter of a game field above it
                String srg = table.typedField(owner, name, desc, locals);
                return srg == null ? name : srg;
            }
        };
        // every class: one that names no game class itself can still call an inherited member through another class of the jar
        classes.replaceAll((name, bytes) -> {
            if (!locals.containsKey(name)) return bytes;
            try {
                ClassWriter w = new ClassWriter(0);
                new ClassReader(bytes).accept(new LambdaNames(new ClassRemapper(w, names), names), 0);
                return w.toByteArray();
            } catch (RuntimeException unreadable) {
                return bytes;
            }
        });
        return List.of("Names Minecraft by the obfuscated names of " + built.id() + ": " + named.size() + " class(es) and their members are named as Forge did when it loaded them");
    }

    /** The method a lambda or method reference implements is named by the interface it makes; ASM's remapper leaves it alone. Forge's FMLRemappingAdapter did the same. */
    private static final class LambdaNames extends ClassVisitor {
        private final Remapper names;

        LambdaNames(ClassVisitor next, Remapper names) {
            super(Opcodes.ASM9, next);
            this.names = names;
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
            return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, desc, signature, exceptions)) {
                @Override
                public void visitInvokeDynamicInsn(String method, String made, Handle maker, Object... args) {
                    if (maker.getOwner().equals("java/lang/invoke/LambdaMetafactory") && args.length > 0 && args[0] instanceof Type implemented
                            && Type.getReturnType(made).getSort() == Type.OBJECT) {
                        method = names.mapMethodName(Type.getReturnType(made).getInternalName(), method, implemented.getDescriptor());
                    }
                    super.visitInvokeDynamicInsn(method, made, maker, args);
                }
            };
        }
    }

    /** Adds the members of obfuscated game classes a class uses to {@code members[0]}, and those the table has to {@code members[1]}. */
    private static void count(byte[] bytes, NotchNames table, Map<String, String[]> locals, Set<String> others, int[] members) {
        ClassReader r = new ClassReader(bytes);
        char[] buffer = new char[r.getMaxStringLength()];
        for (int i = 1; i < r.getItemCount(); i++) {
            int at = r.getItem(i);
            if (at == 0) continue;
            int tag = bytes[at - 1];
            if (tag == 5 || tag == 6) i++;
            if (tag < 9 || tag > 11) continue;
            String owner = r.readClass(at, buffer);
            if (owner.indexOf('/') >= 0 || owner.startsWith("[") || locals.containsKey(owner) || others.contains(owner)) continue;
            int member = r.getItem(r.readUnsignedShort(at + 2));
            String name = r.readUTF8(member, buffer), desc = r.readUTF8(member + 2, buffer);
            if (name.length() > 3) continue; // <init>, Java's own (equals, values) and what Forge added keep their names
            members[0]++;
            if ((tag == 9 ? table.typedField(owner, name, desc, locals) : table.method(owner, name, desc, locals)) != null) members[1]++;
        }
    }

    private static String first(Set<String> names) {
        return String.join(", ", names.stream().limit(5).toList());
    }

    /** The classes without a package a class refers to, in class constants and in descriptors. */
    private static Set<String> bareClasses(byte[] bytes) {
        Set<String> out = new HashSet<>();
        ClassReader r = new ClassReader(bytes);
        char[] buffer = new char[r.getMaxStringLength()];
        for (int i = 1; i < r.getItemCount(); i++) {
            int at = r.getItem(i);
            if (at == 0) continue;
            int tag = bytes[at - 1];
            if (tag == 7) {
                String name = r.readUTF8(at, buffer);
                if (name.startsWith("[")) fromDescriptor(name, out);
                else if (name.indexOf('/') < 0) out.add(name);
            } else if (tag == 12) {
                fromDescriptor(r.readUTF8(at + 2, buffer), out);
            }
            if (tag == 5 || tag == 6) i++;
        }
        return out;
    }

    private static void fromDescriptor(String desc, Set<String> out) {
        for (int i = desc.indexOf('L'); i >= 0; ) {
            int end = desc.indexOf(';', i);
            if (end < 0) return;
            String name = desc.substring(i + 1, end);
            if (name.indexOf('/') < 0) out.add(name);
            i = desc.indexOf('L', end);
        }
    }
}
