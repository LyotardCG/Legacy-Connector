package org.kylebeep.legacyconnector.loader.tools.copysurvey;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

/** The classes of an old Minecraft, named as the shim names them (MCP members, relocated packages), with the look-ups {@link CopyRules} needs. */
final class OldGame {
    /** A method and the class that declares it. */
    record OldMethod(ClassNode owner, MethodNode method) {
        String key() {
            return owner.name + "." + method.name + method.desc;
        }
    }

    record OldField(ClassNode owner, FieldNode field) {
        String key() {
            return owner.name + "." + field.name + ":" + field.desc;
        }
    }

    private final Map<String, ClassNode> classes = new HashMap<>();
    private final Map<String, List<ClassNode>> below = new HashMap<>();
    /** Static fields some method outside their class initialiser assigns. */
    final Set<String> assignedLater = new HashSet<>();
    /** Static array fields read in a method that also stores into an array of that type (outside the class initialiser): their content may change. */
    final Set<String> arraysWritten = new HashSet<>();

    OldGame(Collection<ClassNode> nodes) {
        for (ClassNode c : nodes) classes.put(c.name, c);
        for (ClassNode c : nodes) {
            if (c.superName != null) below.computeIfAbsent(c.superName, k -> new ArrayList<>()).add(c);
            for (String i : c.interfaces) below.computeIfAbsent(i, k -> new ArrayList<>()).add(c);
        }
        for (ClassNode c : nodes) for (MethodNode m : c.methods) writes(c, m);
    }

    private void writes(ClassNode c, MethodNode m) {
        List<OldField> arrays = new ArrayList<>();
        boolean stores = false;
        for (AbstractInsnNode i : m.instructions) {
            int op = i.getOpcode();
            if (op >= Opcodes.IASTORE && op <= Opcodes.SASTORE) stores = true;
            if (!(i instanceof FieldInsnNode f) || op != Opcodes.PUTSTATIC && op != Opcodes.GETSTATIC) continue;
            OldField of = field(f.owner, f.name, f.desc);
            if (of == null || m.name.equals("<clinit>") && of.owner() == c) continue;
            if (op == Opcodes.PUTSTATIC) assignedLater.add(of.key());
            else if (f.desc.startsWith("[")) arrays.add(of);
        }
        if (stores) for (OldField f : arrays) arraysWritten.add(f.key());
    }

    ClassNode get(String name) {
        return classes.get(name);
    }

    int size() {
        return classes.size();
    }

    /** The declaration a call of {@code owner.name desc} reaches: superclasses first, then interfaces. */
    OldMethod method(String owner, String name, String desc) {
        ArrayDeque<String> todo = new ArrayDeque<>(List.of(owner));
        Set<String> seen = new HashSet<>();
        OldMethod abs = null;
        while (!todo.isEmpty()) {
            String n = todo.poll();
            ClassNode c = seen.add(n) ? classes.get(n) : null;
            if (c == null) continue;
            for (MethodNode m : c.methods) {
                if (!m.name.equals(name) || !m.desc.equals(desc)) continue;
                if ((m.access & Opcodes.ACC_ABSTRACT) == 0) return new OldMethod(c, m);
                if (abs == null) abs = new OldMethod(c, m);
            }
            if (name.equals("<init>")) return null;
            if (c.superName != null) todo.addFirst(c.superName);
            todo.addAll(c.interfaces);
        }
        return abs;
    }

    OldField field(String owner, String name, String desc) {
        ArrayDeque<String> todo = new ArrayDeque<>(List.of(owner));
        Set<String> seen = new HashSet<>();
        while (!todo.isEmpty()) {
            String n = todo.poll();
            ClassNode c = seen.add(n) ? classes.get(n) : null;
            if (c == null) continue;
            for (FieldNode f : c.fields) if (f.name.equals(name) && f.desc.equals(desc)) return new OldField(c, f);
            todo.addAll(c.interfaces);
            if (c.superName != null) todo.add(c.superName);
        }
        return null;
    }

    /** The old classes under {@code owner} that declare their own {@code name desc} with a body. */
    List<OldMethod> overrides(String owner, String name, String desc) {
        List<OldMethod> out = new ArrayList<>();
        ArrayDeque<String> todo = new ArrayDeque<>(List.of(owner));
        Set<String> seen = new HashSet<>();
        while (!todo.isEmpty()) {
            for (ClassNode c : below.getOrDefault(todo.poll(), List.of())) {
                if (!seen.add(c.name)) continue;
                todo.add(c.name);
                for (MethodNode m : c.methods) {
                    if (m.name.equals(name) && m.desc.equals(desc) && (m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_STATIC)) == 0) out.add(new OldMethod(c, m));
                }
            }
        }
        return out;
    }

    /** {@code name} and everything above it that the old game declares; names it does not declare (java.*, Forge) are included as leaves. */
    Set<String> ancestry(String name) {
        Set<String> out = new java.util.LinkedHashSet<>();
        ArrayDeque<String> todo = new ArrayDeque<>(List.of(name));
        while (!todo.isEmpty()) {
            String n = todo.poll();
            if (n == null || !out.add(n)) continue;
            ClassNode c = classes.get(n);
            if (c == null) continue;
            if (c.superName != null) todo.add(c.superName);
            todo.addAll(c.interfaces);
        }
        return out;
    }
}
