package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mod's own {@code PackResources} (a built-in or generated pack, Berezka API's) answers for data under the 1.20.1 directory names. Its
 * {@code getResource} and {@code listResources} are renamed and replaced by bridges that translate the request and the listed locations
 * ({@code PackPaths1201} of the runtime); recipes they serve are converted to the 1.21.1 shape there.
 */
final class PackPaths1201 {
    static final String PACK = "net/minecraft/server/packs/PackResources";
    static final String HELPER = "org/kylepitcock/legacyconnector/v1_20_1/migrate/PackPaths1201";
    static final String GET_DESC = "(Lnet/minecraft/server/packs/PackType;Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/server/packs/resources/IoSupplier;";
    static final String LIST_DESC = "(Lnet/minecraft/server/packs/PackType;Ljava/lang/String;Ljava/lang/String;Lnet/minecraft/server/packs/PackResources$ResourceOutput;)V";
    static final String OUT = "Lnet/minecraft/server/packs/PackResources$ResourceOutput;";

    private PackPaths1201() {}

    static int apply(ClassNode node) {
        return apply(node, java.util.Map.of());
    }

    /**
     * {@code ownSupers}: the jar's own classes to their super class and interfaces. A pack reaches {@code PackResources} through the mod's own types too
     * (a scripting mod: its abstract generated pack implements the mod's own pack interface, which extends {@code PackResources}; it serves
     * a modpack's data folder in the 1.20.1 layout, so a recipe the pack empties to remove it stayed, and its recipes were not seen).
     * Vanilla pack classes above a mod's class are not followed: a mod pack over its own (translated) jar keeps its answers.
     */
    static int apply(ClassNode node, java.util.Map<String, String[]> ownSupers) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0 || !isPack(node, ownSupers)) return 0;
        MethodNode get = find(node, "getResource", GET_DESC);
        MethodNode list = find(node, "listResources", LIST_DESC);
        if (get == null && list == null) return 0;
        int n = 0;
        if (get != null) {
            get.name = "mcc$getResource0";
            get.access = (get.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PRIVATE;
            MethodNode b = new MethodNode(Opcodes.ACC_PUBLIC, "getResource", GET_DESC, null, null);
            InsnList i = b.instructions;
            i.add(new VarInsnNode(Opcodes.ALOAD, 0));
            i.add(new VarInsnNode(Opcodes.ALOAD, 1));
            i.add(new VarInsnNode(Opcodes.ALOAD, 1));
            i.add(new VarInsnNode(Opcodes.ALOAD, 2));
            i.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "location",
                    "(Lnet/minecraft/server/packs/PackType;Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/resources/ResourceLocation;", false));
            i.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, node.name, "mcc$getResource0", GET_DESC, false));
            // the content: a recipe the mod wrote in the 1.20.1 shape is handed out in the 1.21.1 one
            i.add(new VarInsnNode(Opcodes.ALOAD, 1));
            i.add(new VarInsnNode(Opcodes.ALOAD, 2));
            i.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "content", "(Lnet/minecraft/server/packs/resources/IoSupplier;"
                    + "Lnet/minecraft/server/packs/PackType;Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/server/packs/resources/IoSupplier;", false));
            i.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ARETURN));
            b.maxStack = 4;
            b.maxLocals = 3;
            node.methods.add(b);
            n++;
        }
        if (list != null) {
            list.name = "mcc$listResources0";
            list.access = (list.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PRIVATE;
            MethodNode b = new MethodNode(Opcodes.ACC_PUBLIC, "listResources", LIST_DESC, null, null);
            InsnList i = b.instructions;
            i.add(new VarInsnNode(Opcodes.ALOAD, 0));
            i.add(new VarInsnNode(Opcodes.ALOAD, 1));
            i.add(new VarInsnNode(Opcodes.ALOAD, 2));
            i.add(new VarInsnNode(Opcodes.ALOAD, 1));
            i.add(new VarInsnNode(Opcodes.ALOAD, 3));
            i.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "path", "(Lnet/minecraft/server/packs/PackType;Ljava/lang/String;)Ljava/lang/String;", false));
            // the listing in the spelling the caller asked for: a legacy caller asking "recipes" strips that prefix from what it gets
            i.add(new VarInsnNode(Opcodes.ALOAD, 1));
            i.add(new VarInsnNode(Opcodes.ALOAD, 3));
            i.add(new VarInsnNode(Opcodes.ALOAD, 4));
            i.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "output",
                    "(Lnet/minecraft/server/packs/PackType;Ljava/lang/String;" + OUT + ")" + OUT, false));
            i.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, node.name, "mcc$listResources0", LIST_DESC, false));
            i.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
            b.maxStack = 7;
            b.maxLocals = 5;
            node.methods.add(b);
            n++;
        }
        return n;
    }

    private static boolean isPack(ClassNode node, java.util.Map<String, String[]> ownSupers) {
        java.util.ArrayDeque<String> todo = new java.util.ArrayDeque<>(node.interfaces);
        if (node.superName != null) todo.add(node.superName);
        java.util.Set<String> seen = new java.util.HashSet<>();
        while (!todo.isEmpty()) {
            String t = todo.poll();
            if (t.equals(PACK)) return true;
            if (!seen.add(t)) continue;
            String[] up = ownSupers.get(t);
            if (up != null) java.util.Collections.addAll(todo, up);
        }
        return false;
    }

    private static MethodNode find(ClassNode node, String name, String desc) {
        for (MethodNode m : node.methods) {
            if (m.name.equals(name) && m.desc.equals(desc) && (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) == 0) return m;
        }
        return null;
    }
}
