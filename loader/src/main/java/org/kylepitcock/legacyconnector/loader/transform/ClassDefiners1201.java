package org.kylepitcock.legacyconnector.loader.transform;

import java.util.List;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A mod that defines classes of its own jar itself (a trait or mixin compiler that reads a class's bytes, rewrites them and calls
 * {@code ClassLoader.defineClass} through reflection) needs those classes not loaded yet: the runtime's class preload (ClassPreloader, a warm-up on spare
 * cores) would load them first and the mod's definition fails as a duplicate. Such a jar gets the marker {@link #MARKER}; the preload leaves it alone.
 */
final class ClassDefiners1201 {
    /** Resource of a translated jar whose classes the runtime must not preload (read by the runtime's ClassPreloader). */
    static final String MARKER = "META-INF/legacyconnector/no-preload";

    private ClassDefiners1201() {}

    /** Whether a class of the jar names {@code ClassLoader.defineClass} as a string (a reflective lookup of it). */
    static boolean definesClasses(List<ClassNode> nodes) {
        for (ClassNode n : nodes) {
            for (MethodNode m : n.methods) {
                if (m.instructions == null) continue;
                for (AbstractInsnNode in : m.instructions) {
                    if (in instanceof LdcInsnNode ldc && "defineClass".equals(ldc.cst)) return true;
                }
            }
        }
        return false;
    }
}
