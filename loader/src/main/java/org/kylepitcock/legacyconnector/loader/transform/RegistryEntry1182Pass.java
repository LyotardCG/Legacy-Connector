package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forward stage B: a mod class that extended Forge 40's {@code ForgeRegistryEntry} extends {@code Object} after the rename (forge-classes.tsv). On Forge 40
 * the entry's own {@code getRegistryName}/{@code setRegistryName}/{@code getRegistryType} were inherited from that superclass and won over a default of
 * one of the mod's interfaces; without them such a default runs instead (one that asks another object of the mod for the name loops back), and an
 * abstract one is missing. The class gets the entry's methods it does not declare itself, answered by {@code RegistryNames1182} (synthetic: that
 * helper never calls them back).
 */
final class RegistryEntry1182Pass {
    static final String ENTRY = "net/minecraftforge/registries/ForgeRegistryEntry";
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

    /** Adds the entry methods {@code node} (whose superclass was ForgeRegistryEntry) lacks; returns how many. */
    static int apply(ClassNode node) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0) return 0;
        int n = 0;
        for (String[] nd : METHODS) {
            String name = nd[0], desc = nd[1];
            boolean declared = false;
            for (MethodNode m : node.methods) if (m.name.equals(name) && m.desc.equals(desc)) declared = true;
            if (declared) continue;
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
}
