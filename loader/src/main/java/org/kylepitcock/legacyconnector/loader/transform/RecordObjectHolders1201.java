package org.kylepitcock.legacyconnector.loader.transform;

import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;

/**
 * A static final {@code @ObjectHolder} field of a record class (Elementalcraft's {@code AirMillGrindingRecipe.SERIALIZER}). Forge filled such fields
 * reflectively; the layer writes static finals through {@code Unsafe}, which the JVM refuses for record (and hidden) classes ("can't get base address on
 * a record class"), so the field stayed null and every recipe of that serializer failed to sync. Such fields lose {@code final}: a plain reflective write
 * fills them, and code reading them is unchanged.
 */
final class RecordObjectHolders1201 {
    static final String HOLDER = "Lnet/minecraftforge/registries/ObjectHolder;";

    private RecordObjectHolders1201() {}

    /** The number of fields opened. */
    static int apply(ClassNode node) {
        if (!"java/lang/Record".equals(node.superName) || node.fields == null) return 0;
        boolean classHolder = has(node.visibleAnnotations) || has(node.invisibleAnnotations);
        int n = 0;
        for (FieldNode f : node.fields) {
            if ((f.access & (Opcodes.ACC_STATIC | Opcodes.ACC_FINAL)) != (Opcodes.ACC_STATIC | Opcodes.ACC_FINAL) || f.value != null) continue;
            boolean reference = f.desc.startsWith("L") || f.desc.startsWith("[");
            // a class-level holder (Forge up to 1.18) filled its public static final reference fields
            boolean holder = has(f.visibleAnnotations) || has(f.invisibleAnnotations) || (classHolder && reference && (f.access & Opcodes.ACC_PUBLIC) != 0);
            if (!holder) continue;
            f.access &= ~Opcodes.ACC_FINAL;
            n++;
        }
        return n;
    }

    private static boolean has(List<AnnotationNode> annotations) {
        if (annotations == null) return false;
        // Forge's annotation, under whatever package the class renames moved it to
        for (AnnotationNode a : annotations) if (HOLDER.equals(a.desc) || a.desc.endsWith("/registries/ObjectHolder;")) return true;
        return false;
    }
}
