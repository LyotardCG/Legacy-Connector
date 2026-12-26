package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Hooks of one mixin class that hand a value to each other. When a partner cannot be moved to 1.21.1, a hook would run on a value nobody set (AzureLib's
 * armour hook read a null stack and stopped the game):
 * <ul>
 *   <li>a {@code @Share} of one target method: when a hook that sets it is gone, all hooks that name it are left out;</li>
 *   <li>a field the mixin adds: when every hook that wrote it is gone and nothing else in the mixin writes it, the hooks that only read it are left out.
 *       A gone reader costs nothing else: many hooks set a mixin's fields for uses of their own (Oculus' {@code pipeline}), and those keep working.</li>
 * </ul>
 */
final class SharedHooks {
    private static final String SHARE = "Lcom/llamalad7/mixinextras/sugar/Share;";
    private static final String REF = "com/llamalad7/mixinextras/sugar/ref/";
    private static final String SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;";

    /** One hook as the mod wrote it: its id for the report and its targets. */
    private record Hook(MethodNode handler, String id, List<String> methods, String kind) {}

    /** @param sources the hooks that set the value @param users the hooks to leave out without it (for a {@code @Share} the whole group)
     *  @param shared a {@code @Share}: one gone source is enough */
    private record Group(String what, List<Hook> sources, List<Hook> users, boolean shared) {}

    private final ClassNode node;
    private final List<Group> groups = new ArrayList<>();

    private SharedHooks(ClassNode node) {
        this.node = node;
    }

    /** The groups of the mixin before its hooks are repaired. */
    static SharedHooks of(ClassNode node) {
        SharedHooks out = new SharedHooks(node);
        Map<String, List<Hook>> shares = new LinkedHashMap<>();
        Map<String, List<Hook>> writes = new LinkedHashMap<>();
        Map<String, List<Hook>> reads = new LinkedHashMap<>();
        for (MethodNode m : node.methods) {
            List<AnnotationNode> injectors = InjectionRepair.injectorAnnotations(m);
            if (injectors.isEmpty()) continue;
            List<String> methods = new ArrayList<>();
            for (AnnotationNode a : injectors) {
                List<Object> l = InjectionRepair.stringList(a, "method");
                if (l != null) for (Object o : l) methods.add(String.valueOf(o));
            }
            String kind = injectors.get(0).desc;
            Hook hook = new Hook(m, node.name + "." + m.name + m.desc, methods, kind.substring(kind.lastIndexOf('/') + 1));
            for (String id : shareIds(m)) for (String target : methods) {
                shares.computeIfAbsent(id + " of " + simpleName(target), k -> new ArrayList<>()).add(hook);
            }
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (!(in instanceof FieldInsnNode f) || !f.owner.equals(node.name) || !own(node, f)) continue;
                boolean write = f.getOpcode() == Opcodes.PUTFIELD || f.getOpcode() == Opcodes.PUTSTATIC;
                List<Hook> l = (write ? writes : reads).computeIfAbsent(f.name, k -> new ArrayList<>());
                if (!l.contains(hook)) l.add(hook);
            }
        }
        shares.forEach((what, hooks) -> {
            List<Hook> setters = hooks.stream().filter(h -> sets(h.handler)).toList();
            if (hooks.size() > 1 && !setters.isEmpty()) out.groups.add(new Group("the shared value " + what, setters, hooks, true));
        });
        writes.forEach((field, writers) -> {
            List<Hook> readers = new ArrayList<>(reads.getOrDefault(field, List.of()));
            readers.removeAll(writers);
            if (!readers.isEmpty() && !writtenElsewhere(node, field, writers)) out.groups.add(new Group("the field " + field, writers, readers, false));
        });
        return out;
    }

    /** Whether the hook may set a shared value: it calls {@code set} on a reference or hands one on. One that only reads costs its partners nothing. */
    private static boolean sets(MethodNode m) {
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
            if (in instanceof MethodInsnNode c && (c.owner.startsWith(REF) ? c.name.equals("set") : c.desc.contains("L" + REF))) return true;
            if (in instanceof InvokeDynamicInsnNode d && d.desc.contains("L" + REF)) return true;
        }
        return false;
    }

    /** A method that is no hook (the constructor's initial value, an accessor of the mod) sets the field too. */
    private static boolean writtenElsewhere(ClassNode node, String field, List<Hook> writers) {
        for (MethodNode m : node.methods) {
            if (writers.stream().anyMatch(h -> h.handler == m)) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in instanceof FieldInsnNode f && f.owner.equals(node.name) && f.name.equals(field)
                        && (f.getOpcode() == Opcodes.PUTFIELD || f.getOpcode() == Opcodes.PUTSTATIC)) return true;
            }
        }
        return false;
    }

    /** Leaves out the hooks whose shared value is gone. {@code firstNote}: where this mixin's notes begin (they name the hooks 1.21.1 covers). */
    boolean settle(InjectionRepair.Counts counts, int firstNote) {
        boolean changed = false;
        for (boolean again = true; again; ) {
            again = false;
            for (Group g : groups) {
                List<Hook> gone = g.sources.stream().filter(h -> roots(h.handler).isEmpty() && !covered(h, counts, firstNote)).toList();
                boolean shared = g.shared;
                if (gone.isEmpty() || !shared && gone.size() < g.sources.size()) continue;
                for (Hook h : g.users) {
                    List<MethodNode> roots = roots(h.handler);
                    if (roots.isEmpty()) continue;
                    for (MethodNode root : roots) strip(root);
                    String reason = (shared ? "shares " + g.what + " with " : "reads " + g.what + ", set by ") + gone.get(0).handler.name + ", which is left out";
                    for (String target : h.methods) {
                        counts.dropped++;
                        counts.notes.add("Mixin " + h.id + ": injection into " + target + " dropped: " + reason);
                        counts.droppedTargets.add("method\t" + target + "\t" + reason + "\t" + h.kind);
                    }
                    changed = again = true;
                }
            }
        }
        return changed;
    }

    private static boolean covered(Hook h, InjectionRepair.Counts counts, int firstNote) {
        String start = "Mixin " + h.id + ": injection into ";
        String point = "Mixin " + h.id + ": injection point at ";
        for (int i = firstNote; i < counts.notes.size(); i++) {
            String note = counts.notes.get(i);
            if ((note.startsWith(start) || note.startsWith(point)) && note.contains(" removed, covered by 1.21.1 (")) return true;
        }
        return false;
    }

    /** The methods with an injector that run this handler: itself, or the wrappers its annotation moved to. */
    private List<MethodNode> roots(MethodNode handler) {
        List<MethodNode> out = new ArrayList<>();
        Set<MethodNode> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        List<MethodNode> queue = new ArrayList<>(List.of(handler));
        while (!queue.isEmpty()) {
            MethodNode m = queue.remove(queue.size() - 1);
            if (!seen.add(m) || !node.methods.contains(m)) continue;
            if (!InjectionRepair.injectorAnnotations(m).isEmpty()) {
                out.add(m);
                continue; // a hook that calls another hook's handler is a hook of its own
            }
            for (MethodNode caller : node.methods) if (calls(caller, m)) queue.add(caller);
        }
        return out;
    }

    private boolean calls(MethodNode caller, MethodNode m) {
        for (AbstractInsnNode in = caller.instructions.getFirst(); in != null; in = in.getNext()) {
            if (in instanceof MethodInsnNode c && c.owner.equals(node.name) && c.name.equals(m.name) && c.desc.equals(m.desc)) return true;
            if (in instanceof InvokeDynamicInsnNode d) for (Object arg : d.bsmArgs) {
                if (arg instanceof Handle h && h.getOwner().equals(node.name) && h.getName().equals(m.name) && h.getDesc().equals(m.desc)) return true;
            }
        }
        return false;
    }

    /** Takes the hook off its method; the parameters lose their sugar, which Mixin allows on hooks only. */
    private static void strip(MethodNode m) {
        for (List<AnnotationNode> l : Arrays.asList(m.invisibleAnnotations, m.visibleAnnotations)) {
            if (l != null) l.removeIf(a -> a.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") || a.desc.startsWith("Lcom/llamalad7/mixinextras/"));
        }
        m.invisibleParameterAnnotations = null;
        m.visibleParameterAnnotations = null;
        TargetRemap.retire(m);
    }

    private static List<String> shareIds(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (List<AnnotationNode>[] params : Arrays.asList(m.invisibleParameterAnnotations, m.visibleParameterAnnotations)) {
            if (params == null) continue;
            for (List<AnnotationNode> l : params) {
                if (l == null) continue;
                for (AnnotationNode a : l) if (SHARE.equals(a.desc)) out.add(String.valueOf(value(a)));
            }
        }
        return out;
    }

    private static Object value(AnnotationNode a) {
        if (a.values != null) for (int i = 0; i + 1 < a.values.size(); i += 2) if ("value".equals(a.values.get(i))) return a.values.get(i + 1);
        return "";
    }

    private static String simpleName(String selector) {
        String s = selector.indexOf('(') < 0 ? selector : selector.substring(0, selector.indexOf('('));
        return s.substring(s.lastIndexOf(';') + 1);
    }

    /** A field the mixin adds itself (a {@code @Shadow} is the target's own). */
    private static boolean own(ClassNode node, FieldInsnNode f) {
        for (FieldNode n : node.fields) {
            if (!n.name.equals(f.name) || !n.desc.equals(f.desc)) continue;
            for (List<AnnotationNode> l : Arrays.asList(n.invisibleAnnotations, n.visibleAnnotations)) {
                if (l != null) for (AnnotationNode a : l) if (SHADOW.equals(a.desc)) return false;
            }
            return true;
        }
        return false;
    }
}
