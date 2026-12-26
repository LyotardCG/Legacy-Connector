package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * An {@code @Accessor} or {@code @Invoker} named like a method 1.21.1's target class has by now ({@code BlockEntity.setBlockState}, which 1.16.5 lacked):
 * Mixin puts the generated method in that one's place, so the game's callers reach the bare field access, and every other mixin's hook in the method is
 * gone. The accessor gets a name of its own, and so do its calls; they still do just what they did in the mod's own version.
 */
final class AccessorNames1201 {
    static final String PREFIX = "legacyconnector$";
    private static final String GEN = "Lorg/spongepowered/asm/mixin/gen/";

    private AccessorNames1201() {}

    /** Renames them in an accessor interface and notes "owner.name+desc" to the new name. Returns what was renamed. */
    static List<String> rename(ClassNode node, List<String> targets, Mc1201Hierarchy h, Map<String, String> renamed) {
        List<String> out = new ArrayList<>();
        if ((node.access & Opcodes.ACC_INTERFACE) == 0) return out;
        for (MethodNode m : node.methods) {
            String now = newName(m, targets, h);
            if (now == null) continue;
            AnnotationNode a = annotation(m);
            if (value(a) == null) { // Mixin would read the member's name off the new name
                if (a.values == null) a.values = new ArrayList<>();
                a.values.add("value");
                a.values.add(member(m, a));
            }
            renamed.put(node.name + "." + m.name + m.desc, now);
            out.add(m.name + m.desc);
            m.name = now;
        }
        return out;
    }

    /** The name the accessor gets, or null when it keeps its own. */
    static String newName(MethodNode m, List<String> targets, Mc1201Hierarchy h) {
        if ((m.access & Opcodes.ACC_ABSTRACT) == 0 || (m.access & Opcodes.ACC_STATIC) != 0) return null;
        AnnotationNode a = annotation(m);
        if (a == null || value(a) == null && member(m, a) == null) return null;
        for (String target : targets) {
            if (Boolean.TRUE.equals(Mixin1201.targetChainHas(target, m.name + m.desc, true, h))) return PREFIX + m.name;
        }
        return null;
    }

    private static AnnotationNode annotation(MethodNode m) {
        for (String kind : new String[] {"Accessor;", "Invoker;"}) {
            AnnotationNode a = Mixin1201.find(m.invisibleAnnotations, GEN + kind);
            if (a == null) a = Mixin1201.find(m.visibleAnnotations, GEN + kind);
            if (a != null) return a;
        }
        return null;
    }

    private static String value(AnnotationNode a) {
        if (a.values != null) for (int i = 0; i + 1 < a.values.size(); i += 2) if ("value".equals(a.values.get(i)) && a.values.get(i + 1) instanceof String s && !s.isEmpty()) return s;
        return null;
    }

    private static String member(MethodNode m, AnnotationNode a) {
        return a.desc.endsWith("/Accessor;") ? Mixin1201.accessorTargetName(m.name) : Mixin1201.invokerTargetName(m.name);
    }

    /**
     * What the accessors of other jars that this jar's calls may reach were renamed to: those of the interfaces the called ones extend too, whose names and
     * interfaces are noted in {@code parents}.
     */
    static void ofPeers(String owner, Map<String, List<String>> mine, Map<String, ClassInfo> peers, Map<String, String> renamed, Map<String, List<String>> parents) {
        if (owner.startsWith("java/") || owner.startsWith("net/minecraft/") || owner.startsWith("com/mojang/") || owner.startsWith("net/neoforged/")) return;
        if (parents.containsKey(owner)) return;
        List<String> up = mine.get(owner);
        if (up == null) {
            ClassInfo info = peers.get(owner);
            if (info == null) return;
            renamed.putAll(info.renamedAccessors);
            up = info.interfaces;
        }
        parents.put(owner, up);
        for (String i : up) ofPeers(i, mine, peers, renamed, parents);
    }

    /** The interfaces each class of the jar names. */
    static Map<String, List<String>> interfaces(Iterable<ClassNode> nodes) {
        Map<String, List<String>> out = new HashMap<>();
        for (ClassNode c : nodes) out.put(c.name, c.interfaces == null ? List.of() : c.interfaces);
        return out;
    }

    private static String find(String owner, String member, Map<String, String> renamed, Map<String, List<String>> parents) {
        String now = renamed.get(owner + "." + member);
        if (now != null) return now;
        for (String i : parents.getOrDefault(owner, List.of())) if ((now = find(i, member, renamed, parents)) != null) return now;
        return null;
    }

    /** The calls and method references of the renamed accessors, also through an interface that extends the accessor's. */
    static int redirect(Iterable<ClassNode> nodes, Map<String, String> renamed, Map<String, List<String>> peerParents) {
        if (renamed.isEmpty()) return 0;
        Map<String, List<String>> parents = interfaces(nodes);
        peerParents.forEach(parents::putIfAbsent);
        int n = 0;
        for (ClassNode c : nodes) for (MethodNode m : c.methods) for (AbstractInsnNode in : m.instructions.toArray()) {
            if (in instanceof MethodInsnNode call) {
                String now = call.itf ? find(call.owner, call.name + call.desc, renamed, parents) : null;
                if (now == null) continue;
                call.name = now;
                n++;
            } else if (in instanceof InvokeDynamicInsnNode indy) {
                for (int i = 0; i < indy.bsmArgs.length; i++) {
                    if (!(indy.bsmArgs[i] instanceof Handle ref)) continue;
                    String now = ref.isInterface() ? find(ref.getOwner(), ref.getName() + ref.getDesc(), renamed, parents) : null;
                    if (now == null) continue;
                    indy.bsmArgs[i] = new Handle(ref.getTag(), ref.getOwner(), now, ref.getDesc(), ref.isInterface());
                    n++;
                }
            }
        }
        return n;
    }
}
