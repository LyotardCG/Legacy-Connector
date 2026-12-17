package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Which stand-ins of the soft link ({@link SoftLink1201}) sit on a LOAD path: code that runs while the game starts (class initializers and constructors of the
 * {@code @Mod} classes, registration, setup and lifecycle event handlers, and what they call). A stand-in there that throws takes the start down; one off the path
 * only costs a feature. Java counterpart of {@code tools/compat/load_path.py} (same roots and the same event pattern), run inside the loader on the classes
 * of the jar being translated so the report line can say it. The call graph is approximate (calls resolve by name and descriptor within the related classes).
 */
public final class LoadPath1201 {
    /** Same pattern as REGISTRY_EVENT in tools/compat/load_path.py. */
    private static final Pattern LOAD_EVENT = Pattern.compile("(Register|Setup|InterMod|Config|ReloadListener|Registry|CreativeModeTab|EntityAttribute|ParticleFactory|"
            + "ModelEvent|TextureStitch|ColorHandler|Lifecycle|DataPack|CommandsEvent|ServerStarting|ServerAboutToStart|LoadComplete|"
            + "AddPackFinders|AddReloadListener|CreateAttributes|SpawnPlacement|ModifyDefaults|BuildContents|EntityRenderers|Layer)", Pattern.CASE_INSENSITIVE);
    private static final String MOD = "Lnet/neoforged/fml/common/Mod;";
    private static final String SUBSCRIBE = "Lnet/neoforged/bus/api/SubscribeEvent;";

    private LoadPath1201() {}

    /** The symbols (of {@code holders}) reachable from the load roots. */
    public static Set<String> onLoadPath(Collection<ClassNode> nodes, Map<String, Set<String>> holders) {
        Map<String, ClassNode> byName = new HashMap<>();
        for (ClassNode n : nodes) byName.put(n.name, n);
        Map<String, Set<String>> related = new HashMap<>(); // class -> itself, supers and subclasses inside the jar
        for (ClassNode n : nodes) {
            Set<String> chain = related.computeIfAbsent(n.name, k -> new HashSet<>());
            chain.add(n.name);
            Deque<String> up = new ArrayDeque<>();
            up.add(n.name);
            Set<String> seen = new HashSet<>();
            while (!up.isEmpty()) {
                ClassNode c = byName.get(up.poll());
                if (c == null || !seen.add(c.name)) continue;
                if (c.superName != null) up.add(c.superName);
                up.addAll(c.interfaces);
            }
            for (String sup : seen) {
                chain.add(sup);
                related.computeIfAbsent(sup, k -> new HashSet<>()).add(n.name);
            }
        }
        Deque<String> work = new ArrayDeque<>();
        Set<String> reached = new HashSet<>();
        Set<String> initialized = new HashSet<>();
        for (ClassNode n : nodes) {
            boolean mod = has(n.visibleAnnotations, MOD) || has(n.invisibleAnnotations, MOD);
            for (MethodNode m : n.methods) {
                boolean root = mod && (m.name.equals("<init>") || m.name.equals("<clinit>"));
                if (!root && m.visibleAnnotations != null && has(m.visibleAnnotations, SUBSCRIBE)) {
                    Type[] a = Type.getArgumentTypes(m.desc);
                    root = a.length == 1 && LOAD_EVENT.matcher(a[0].getClassName()).find();
                }
                if (root) work.add(n.name + "." + m.name + m.desc);
            }
        }
        Map<String, MethodNode> methods = new HashMap<>();
        for (ClassNode n : nodes) for (MethodNode m : n.methods) methods.put(n.name + "." + m.name + m.desc, m);
        while (!work.isEmpty()) {
            String key = work.poll();
            if (!reached.add(key)) continue;
            MethodNode m = methods.get(key);
            if (m == null || m.instructions == null) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in instanceof MethodInsnNode mi) {
                    call(mi.owner, mi.name, mi.desc, related, byName, work, initialized, mi.getOpcode() == Opcodes.INVOKESTATIC);
                } else if (in instanceof InvokeDynamicInsnNode d) {
                    for (Object arg : d.bsmArgs) if (arg instanceof Handle h) call(h.getOwner(), h.getName(), h.getDesc(), related, byName, work, initialized, false);
                } else if (in instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW) {
                    init(t.desc, byName, work, initialized);
                } else if (in instanceof FieldInsnNode f && (f.getOpcode() == Opcodes.GETSTATIC || f.getOpcode() == Opcodes.PUTSTATIC)) {
                    init(f.owner, byName, work, initialized);
                }
            }
        }
        Set<String> out = new TreeSet<>();
        for (Map.Entry<String, Set<String>> e : holders.entrySet()) if (reached.contains(e.getKey())) out.addAll(e.getValue());
        return out;
    }

    private static void call(String owner, String name, String desc, Map<String, Set<String>> related, Map<String, ClassNode> byName, Deque<String> work,
            Set<String> initialized, boolean isStatic) {
        Set<String> classes = related.get(owner);
        if (classes == null) return;
        for (String c : classes) work.add(c + "." + name + desc);
        if (isStatic || name.equals("<init>")) init(owner, byName, work, initialized);
    }

    private static void init(String cls, Map<String, ClassNode> byName, Deque<String> work, Set<String> initialized) {
        ClassNode n = byName.get(cls);
        if (n == null || !initialized.add(cls)) return;
        work.add(cls + ".<clinit>()V");
        if (n.superName != null) init(n.superName, byName, work, initialized);
    }

    private static boolean has(java.util.List<AnnotationNode> list, String desc) {
        if (list == null) return false;
        for (AnnotationNode a : list) if (desc.equals(a.desc)) return true;
        return false;
    }
}
