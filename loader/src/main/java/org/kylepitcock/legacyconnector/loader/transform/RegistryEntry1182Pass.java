package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forward stage B: a mod class that extended Forge 40's {@code ForgeRegistryEntry} extends {@code Object} after the rename (forge-classes.tsv). On Forge 40
 * the entry's own {@code getRegistryName}/{@code setRegistryName}/{@code getRegistryType} were inherited from that superclass and won over a default of
 * one of the mod's interfaces; without them such a default runs instead (one that asks another object of the mod for the name loops back), and an
 * abstract one is missing. The class gets the entry's methods it does not declare itself, answered by {@code RegistryNames1182} (synthetic: that
 * helper never calls them back).
 * <p>{@code getRegistryType()} was Forge's {@code TypeToken} of the {@code V} in {@code ForgeRegistryEntry<V>}: a mod's own registry type
 * (Astral Sorcery 1.16's constellations are {@code ForgeRegistryEntry<IConstellation>}, filed and registered under that type). The rename drops the
 * superclass and its type argument, so when the original signature names a class there, the class keeps it: {@code getRegistryType()} answers it, and
 * a synthetic static {@code mcc$registryType()} records it for {@code RegistryNames1182}, which answers the calls the tables send it.</p>
 */
final class RegistryEntry1182Pass {
    static final String ENTRY = "net/minecraftforge/registries/ForgeRegistryEntry";
    /** Forge 36-40's {@code ForgeRegistryEntry.UncheckedRegistryEntry}: the same base without the type check, renamed to Object the same way. */
    static final String UNCHECKED_ENTRY = ENTRY + "$UncheckedRegistryEntry";

    /** Whether {@code superName} is one of Forge's registry entry base classes. */
    static boolean isEntry(String superName) {
        return ENTRY.equals(superName) || UNCHECKED_ENTRY.equals(superName);
    }
    private static final String HELPER = "org/kylepitcock/legacyconnector/v1_18_2/migrate/RegistryNames1182";
    private static final String RL = "Lnet/minecraft/resources/ResourceLocation;";
    private static final String[][] METHODS = {
        {"getRegistryName", "()" + RL},
        {"setRegistryName", "(" + RL + ")Ljava/lang/Object;"},
        {"setRegistryName", "(Ljava/lang/String;)Ljava/lang/Object;"},
        {"setRegistryName", "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/Object;"},
        {"getRegistryType", "()Ljava/lang/Class;"},
    };

    private RegistryEntry1182Pass() {}

    /** The static method that records a class's declared registry type for {@code RegistryNames1182}. */
    static final String TYPE_MARKER = "mcc$registryType";

    /** Adds the entry methods {@code node} (whose superclass was ForgeRegistryEntry) lacks; returns how many. */
    static int apply(ClassNode node) {
        return apply(node, null);
    }

    /**
     * As {@link #apply(ClassNode)}; {@code registryType} is the (renamed) internal name of the class argument of {@code ForgeRegistryEntry<V>} in the
     * original signature, or null.
     */
    static int apply(ClassNode node, String registryType) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0) return 0;
        int n = 0;
        if (registryType != null) {
            boolean has = false;
            for (MethodNode m : node.methods) if (m.name.equals(TYPE_MARKER)) has = true;
            if (!has) {
                MethodNode t = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, TYPE_MARKER, "()Ljava/lang/Class;", null, null);
                t.instructions.add(new LdcInsnNode(Type.getObjectType(registryType)));
                t.instructions.add(new InsnNode(Opcodes.ARETURN));
                t.maxStack = 1;
                node.methods.add(t);
                n++;
            }
        }
        for (String[] nd : METHODS) {
            String name = nd[0], desc = nd[1];
            boolean declared = false;
            for (MethodNode m : node.methods) if (m.name.equals(name) && m.desc.equals(desc)) declared = true;
            if (declared) continue;
            if (registryType != null && name.equals("getRegistryType")) {
                MethodNode b = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_SYNTHETIC, name, desc, null, null);
                b.instructions.add(new LdcInsnNode(Type.getObjectType(registryType)));
                b.instructions.add(new InsnNode(Opcodes.ARETURN));
                b.maxLocals = 1;
                b.maxStack = 1;
                node.methods.add(b);
                n++;
                continue;
            }
            MethodNode b = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_SYNTHETIC, name, desc, null, null);
            b.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            int slot = 1;
            for (Type t : Type.getArgumentTypes(desc)) {
                b.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot));
                slot += t.getSize();
            }
            String helperDesc = "(Ljava/lang/Object;" + desc.substring(1);
            b.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, name, helperDesc, false));
            b.instructions.add(new InsnNode(Opcodes.ARETURN));
            b.maxLocals = slot;
            b.maxStack = slot;
            node.methods.add(b);
            n++;
        }
        return n;
    }

    /**
     * The internal name of the class argument {@code V} of the {@code ForgeRegistryEntry<V>} the class extends, from its original generic signature;
     * null without a signature or when {@code V} is a type variable.
     */
    static String entryTypeArgument(String signature) {
        if (signature == null) return null;
        String[] found = new String[1];
        try {
            new org.objectweb.asm.signature.SignatureReader(signature).accept(new org.objectweb.asm.signature.SignatureVisitor(Opcodes.ASM9) {
                private boolean inSuper;
                private int depth;   // class types entered inside the superclass
                private boolean argument;

                @Override
                public org.objectweb.asm.signature.SignatureVisitor visitSuperclass() {
                    inSuper = true;
                    return this;
                }

                @Override
                public org.objectweb.asm.signature.SignatureVisitor visitInterface() {
                    inSuper = false;
                    return this;
                }

                @Override
                public void visitClassType(String name) {
                    if (!inSuper) return;
                    if (depth == 0 && !isEntry(name)) inSuper = false;
                    else if (depth == 1 && argument && found[0] == null) found[0] = name;
                    depth++;
                }

                @Override
                public org.objectweb.asm.signature.SignatureVisitor visitTypeArgument(char wildcard) {
                    argument = inSuper && depth == 1 && wildcard == '=';
                    return this;
                }

                @Override
                public void visitEnd() {
                    if (inSuper) depth--;
                }
            });
        } catch (RuntimeException e) {
            return null;
        }
        return found[0];
    }
}
