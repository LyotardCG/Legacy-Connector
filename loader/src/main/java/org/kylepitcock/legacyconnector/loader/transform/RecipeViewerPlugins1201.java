package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A translated mod's recipe viewer plugin is built when the viewer first uses it, not while mods are constructed. The viewer (JEI) builds every plugin
 * it finds by its annotation inside its own mod constructor. A 1.20.1 plugin that reads in its constructor what its mod's constructor set up (machines
 * the mod discovered from its config files) won that race on Forge; translated, the mod's constructor is slower, the plugin saw empty state and its
 * recipe categories had no recipe type. Waiting for the mod there is no way out: construction follows the sorted mod list, so a mod after the viewer
 * cannot start while the viewer waits. Instead the annotation moves from the plugin class to a generated subclass of the layer's
 * {@code LazyJeiPlugin} ({@code <plugin>$LcLazyJei}), which the viewer builds at once and which builds the mod's plugin on the first call (when the
 * viewer starts, after all mods are constructed) and hands it every plugin method.
 */
final class RecipeViewerPlugins1201 {
    private RecipeViewerPlugins1201() {}

    static final String ANNOTATION = "Lmezz/jei/api/JeiPlugin;";
    static final String LAZY = "org/kylepitcock/legacyconnector/v1_20_1/migrate/LazyJeiPlugin";
    static final String SUFFIX = "$LcLazyJei";
    /** The viewer's own package: its plugins stay as they are. */
    static final String VIEWER_PACKAGE = "mezz/jei/";

    /**
     * For a plugin class: takes its plugin annotation off and answers the generated class that carries it now; null for any other class (and for a
     * plugin that has no constructor without arguments, which the viewer could not build either).
     */
    static ClassNode wrap(ClassNode node) {
        if ((node.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE)) != 0) return null;
        // the viewer's own plugins (a hosted legacy JEI): it finds them by class among the plugins it built (JEI 9-15: the vanilla plugin must be a
        // VanillaPlugin, or it refuses to start), and they need nothing another mod's constructor sets up
        if (node.name.startsWith(VIEWER_PACKAGE)) return null;
        if (!hasNoArgConstructor(node)) return null;
        AnnotationNode annotation = take(node.visibleAnnotations);
        if (annotation == null) annotation = take(node.invisibleAnnotations);
        if (annotation == null) return null;

        ClassNode lazy = new ClassNode();
        lazy.version = Math.max(node.version, Opcodes.V17);
        lazy.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER | Opcodes.ACC_SYNTHETIC;
        lazy.name = node.name + SUFFIX;
        lazy.superName = LAZY;
        lazy.interfaces = new ArrayList<>();
        lazy.sourceFile = node.sourceFile;
        lazy.visibleAnnotations = new ArrayList<>(List.of(annotation));
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new LdcInsnNode(node.name.replace('/', '.')));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, LAZY, "<init>", "(Ljava/lang/String;)V", false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        init.maxStack = 2;
        init.maxLocals = 1;
        lazy.methods.add(init);
        return lazy;
    }

    private static boolean hasNoArgConstructor(ClassNode node) {
        for (MethodNode m : node.methods) if (m.name.equals("<init>") && m.desc.equals("()V")) return true;
        return false;
    }

    private static AnnotationNode take(List<AnnotationNode> annotations) {
        if (annotations == null) return null;
        for (Iterator<AnnotationNode> it = annotations.iterator(); it.hasNext(); ) {
            AnnotationNode a = it.next();
            if (ANNOTATION.equals(a.desc)) {
                it.remove();
                return a;
            }
        }
        return null;
    }
}
