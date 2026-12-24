package org.kylepitcock.legacyconnector.loader.transform.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs the class passes of this package (adapters written against one version of one mod) so that a pass that does not match the class it finds
 * (the mod was updated, the class has another shape) is skipped instead of failing the translation of the whole jar: the class is put back as it was
 * before the pass, the translation note and the log say which pass was skipped on which class and why, and the remaining passes run. Without a pass
 * the mod loads as the generic translation leaves it, so the behaviour that pass adapted may be missing.
 *
 * <p>Restoring needs a copy taken before the pass. The passes only change classes of the mods they adapt ({@link #OWNED}), so a copy is taken for those
 * classes, and for every class of a jar that holds one of them; a pass that throws on any other class still fails the jar, as before.
 */
public final class CompatPassGuard1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/CompatPasses");

    /** Packages of the mods whose classes the passes adapt. */
    static final String[] OWNED = {"net/habb/alienevo/", "net/threetag/palladium", "com/yellowbrossproductions/illageandspillage/",
            "blusunrize/immersiveengineering/"};

    private final boolean jarOwned;
    private final List<String> notes;
    private int skipped;

    /** A guard for the classes of one jar; {@code notes} is the translation note. */
    public CompatPassGuard1201(Iterable<ClassNode> jarClasses, List<String> notes) {
        boolean owned = false;
        for (ClassNode n : jarClasses) {
            if (owned(n.name)) {
                owned = true;
                break;
            }
        }
        this.jarOwned = owned;
        this.notes = notes;
    }

    static boolean owned(String name) {
        if (name == null) return false;
        for (String p : OWNED) if (name.startsWith(p)) return true;
        return false;
    }

    /** How many passes were skipped in this jar. */
    public int skipped() {
        return skipped;
    }

    /** Runs {@code pass} on {@code node}; answers its count, or 0 when it was skipped. */
    public int run(ClassNode node, ToIntFunction<ClassNode> pass) {
        if (!jarOwned && !owned(node.name)) return pass.applyAsInt(node);
        ClassNode before = copy(node);
        try {
            return pass.applyAsInt(node);
        } catch (RuntimeException e) {
            restore(node, before);
            skipped++;
            String which = passName(e);
            String why = e.getMessage() == null ? e.getClass().getName() : e.getMessage();
            notes.add("Compat pass " + which + " skipped on " + node.name.replace('/', '.') + ": " + why
                    + ". The class is translated without it, so what that pass adapted may be missing (the mod's version may differ from the one the pass was written for).");
            LOG.warn("Compat pass {} skipped on {}: the class does not have the shape the pass was written for; it is translated without it", which, node.name, e);
            return 0;
        }
    }

    /**
     * Runs a pass over the jar's resources ({@code path -> bytes}); a pass that throws leaves the resources as they were before it and is noted as
     * skipped, like a class pass.
     */
    public static int runResources(java.util.Map<String, byte[]> resources, ToIntFunction<java.util.Map<String, byte[]>> pass, List<String> notes) {
        java.util.Map<String, byte[]> before = new java.util.LinkedHashMap<>(resources);
        try {
            return pass.applyAsInt(resources);
        } catch (RuntimeException e) {
            resources.clear();
            resources.putAll(before);
            String which = passName(e);
            String why = e.getMessage() == null ? e.getClass().getName() : e.getMessage();
            notes.add("Compat pass " + which + " skipped on the jar's resources: " + why
                    + ". The resources are kept as they were, so what that pass adapted may be missing (the mod's version may differ from the one the pass was written for).");
            LOG.warn("Compat pass {} skipped on the jar's resources: they do not have the shape the pass was written for", which, e);
            return 0;
        }
    }

    /** The pass's class and method, from the first frame of this package in the exception (the passes are called through method references). */
    static String passName(Throwable e) {
        String pkg = CompatPassGuard1201.class.getPackageName() + ".";
        for (StackTraceElement f : e.getStackTrace()) {
            String c = f.getClassName();
            if (c.startsWith(pkg) && !c.equals(CompatPassGuard1201.class.getName())) {
                return c.substring(pkg.length()) + "." + f.getMethodName();
            }
        }
        return "(unknown)";
    }

    static ClassNode copy(ClassNode node) {
        ClassNode out = new ClassNode(Opcodes.ASM9);
        node.accept(out);
        return out;
    }

    /** Puts {@code node} back to {@code from} in place (the jar's list keeps the same object). */
    static void restore(ClassNode node, ClassNode from) {
        node.interfaces = new ArrayList<>();
        node.innerClasses = new ArrayList<>();
        node.fields = new ArrayList<>();
        node.methods = new ArrayList<>();
        node.signature = null;
        node.sourceFile = null;
        node.sourceDebug = null;
        node.module = null;
        node.outerClass = null;
        node.outerMethod = null;
        node.outerMethodDesc = null;
        node.visibleAnnotations = null;
        node.invisibleAnnotations = null;
        node.visibleTypeAnnotations = null;
        node.invisibleTypeAnnotations = null;
        node.attrs = null;
        node.nestHostClass = null;
        node.nestMembers = null;
        node.permittedSubclasses = null;
        node.recordComponents = null;
        from.accept(node);
    }
}
