package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Reads of an installed library's registry constants. In 1.20.1 every one was a {@code RegistryObject} ({@code DeferredHolder} after the renames); a 1.21.1
 * build declares the same constant as a {@code Supplier}, a {@code Holder}, or a {@code DeferredItem}/{@code DeferredBlock}, as its author liked, and the
 * JVM finds a field by its type too. What the installed jar declares decides here, so a library needs no row per constant ({@code lib-fields.tsv} rows still
 * win: they are read first, and also cover the fields that were renamed).
 */
final class LibraryRegistryFields1201 {
    private LibraryRegistryFields1201() {}

    private static final String REGISTRIES = "Lnet/neoforged/neoforge/registries/";
    static final String DEFERRED = REGISTRIES + "DeferredHolder;";
    static final String HELPER = "org/kylebeep/legacyconnector/v1_20_1/migrate/RegistryCompat";
    /** The types a constant can have now, with the {@code RegistryCompat} method that answers the holder; empty for a subclass of the holder. */
    private static final String[][] NOW = {{REGISTRIES + "DeferredItem;", ""}, {REGISTRIES + "DeferredBlock;", ""},
            {"Ljava/util/function/Supplier;", "fromSupplier"}, {"Lnet/minecraft/core/Holder;", "fromHolder"}};

    static boolean apply(MethodNode m, FieldInsnNode f, Mc1201Hierarchy h) {
        if (f.getOpcode() != Opcodes.GETSTATIC || !f.desc.equals(DEFERRED) || h.isMod(f.owner)) return false;
        Deque<String> todo = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        todo.add(f.owner);
        while (!todo.isEmpty()) {
            String owner = todo.poll();
            if (!seen.add(owner)) continue;
            NativeClasses1201.Info info = NativeClasses1201.info(owner);
            if (info == null) continue;
            if (info.fields() != null) {
                if (info.fields().contains(f.name + ":" + DEFERRED)) return false;
                for (String[] now : NOW) {
                    if (!info.fields().contains(f.name + ":" + now[0])) continue;
                    f.desc = now[0];
                    if (!now[1].isEmpty()) {
                        m.instructions.insert(f, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, now[1], "(" + now[0] + ")" + DEFERRED, false));
                    }
                    return true;
                }
            }
            todo.addAll(info.supers());
        }
        return false;
    }
}
