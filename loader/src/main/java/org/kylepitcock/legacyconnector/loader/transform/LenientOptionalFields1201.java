package org.kylepitcock.legacyconnector.loader.transform;

import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * DataFixerUpper's {@code codec.optionalFieldOf(name[, default...])} for the in-place sources (1.16.5, 1.18.2, 1.19.2, 1.20.1: DFU 4.0.26, 4.1.27,
 * 5.0.28, 6.0.8). In those versions an optional field whose value failed to parse read as absent (its default): {@code OptionalFieldCodec.decode}
 * answered {@code success(Optional.empty())} for a failed parse. DFU 7 (1.20.5) made {@code optionalFieldOf} strict, so the whole decode fails, and
 * added {@code lenientOptionalFieldOf} with the old behaviour (DFU 8.0.16, 1.21.1: the same default-value mapping on top of a lenient
 * {@code optionalField}). A mod's call is renamed to the lenient form, so its data reads as it did. Only translated jars pass through here.
 *
 * <p>A call qualifies by its owner: a DFU class (in {@code com.mojang.serialization} only codecs have a method of this name and shape: {@code Codec},
 * {@code PrimitiveCodec} of {@code Codec.INT}, {@code UnboundedMapCodec}...), or a game or mod class that is a {@code Codec}
 * ({@code StringRepresentable.EnumCodec}, a mod's own codec class). Left alone: a call a call row already rewrites (a 1.16 registry was its own
 * codec: its helper is lenient itself), a mod class that declares its own {@code optionalFieldOf} of that shape, and look-alikes of other shapes
 * (a byte codec's {@code optionalFieldOf(Function)}, a static helper's {@code optionalFieldOf(Codec, String)}).
 */
final class LenientOptionalFields1201 {
    static final String CODEC = "com/mojang/serialization/Codec";
    static final String NAME = "optionalFieldOf";
    static final String LENIENT = "lenientOptionalFieldOf";
    /** The four instance forms of DFU 4 to 6, unchanged in DFU 8 (each has a lenient twin of the same descriptor). */
    static final Set<String> SHAPES = Set.of(
            "(Ljava/lang/String;)Lcom/mojang/serialization/MapCodec;",
            "(Ljava/lang/String;Ljava/lang/Object;)Lcom/mojang/serialization/MapCodec;",
            "(Ljava/lang/String;Ljava/lang/Object;Lcom/mojang/serialization/Lifecycle;)Lcom/mojang/serialization/MapCodec;",
            "(Ljava/lang/String;Lcom/mojang/serialization/Lifecycle;Ljava/lang/Object;Lcom/mojang/serialization/Lifecycle;)Lcom/mojang/serialization/MapCodec;");

    private LenientOptionalFields1201() {}

    /** Renames the qualifying calls of {@code node}; {@code rows} are the source's call-table keys ({@code owner.name desc}). Returns how many. */
    static int apply(ClassNode node, Mc1201Hierarchy hierarchy, Set<String> rows) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (!(in instanceof MethodInsnNode mi) || !qualifies(mi, hierarchy, rows)) continue;
                mi.name = LENIENT;
                n++;
            }
        }
        return n;
    }

    static boolean qualifies(MethodInsnNode mi, Mc1201Hierarchy hierarchy, Set<String> rows) {
        int op = mi.getOpcode();
        if (op != Opcodes.INVOKEINTERFACE && op != Opcodes.INVOKEVIRTUAL) return false;
        if (!mi.name.equals(NAME) || !SHAPES.contains(mi.desc)) return false;
        if (rows != null && rows.contains(mi.owner + "." + mi.name + mi.desc)) return false;
        if (mi.owner.startsWith("com/mojang/serialization/")) return true;
        if (hierarchy == null || !hierarchy.isSubclassOf(mi.owner, CODEC)) return false;
        // a mod's codec class with an optionalFieldOf of its own: the call means that method, not DFU's
        return !hierarchy.hasNonSyntheticModDeclaration(mi.owner, mi.name, mi.desc);
    }
}
