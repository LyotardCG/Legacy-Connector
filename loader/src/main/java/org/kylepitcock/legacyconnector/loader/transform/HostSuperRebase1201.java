package org.kylepitcock.legacyconnector.loader.transform;

import java.util.List;
import java.util.Map;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * A mod class that extends a Forge 1.20.1 class only as a base, whose NeoForge 1.21.1 counterpart keeps its constructor to itself (an event NeoForge
 * alone posts): the class links, but constructing it fails with an {@code IllegalAccessError}. Such a class is moved onto the nearest ancestor that
 * mods may construct, when it uses nothing of the class it extended but the constructor (it is never posted as that event).
 * Runs on the names after the Forge to NeoForge renames.
 */
final class HostSuperRebase1201 {
    private HostSuperRebase1201() {}

    /** Host classes whose no-argument constructor mods cannot call, with the ancestor a subclass moves to. */
    static final Map<String, String> REBASE = Map.of(
            "net/neoforged/neoforge/registries/NewRegistryEvent", "net/neoforged/bus/api/Event");

    /** Returns the number of classes moved. */
    static int apply(List<ClassNode> nodes) {
        int moved = 0;
        for (ClassNode n : nodes) {
            String to = n.superName == null ? null : REBASE.get(n.superName);
            if (to == null || !onlyConstructs(n, n.superName)) continue;
            String from = n.superName;
            n.superName = to;
            for (MethodNode m : n.methods) {
                if (!m.name.equals("<init>") || m.instructions == null) continue;
                for (AbstractInsnNode in : m.instructions) {
                    if (in instanceof MethodInsnNode mi && mi.getOpcode() == Opcodes.INVOKESPECIAL && mi.owner.equals(from) && mi.name.equals("<init>")) {
                        mi.owner = to;
                    }
                }
            }
            moved++;
        }
        return moved;
    }

    /** Whether the class names {@code host} only in its super constructor calls (no other member, cast, field or signature of it). */
    private static boolean onlyConstructs(ClassNode n, String host) {
        for (MethodNode m : n.methods) {
            if (m.desc.contains("L" + host + ";")) return false;
            if (m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof MethodInsnNode mi && mi.owner.equals(host)) {
                    if (!(mi.getOpcode() == Opcodes.INVOKESPECIAL && mi.name.equals("<init>") && mi.desc.equals("()V") && m.name.equals("<init>"))) return false;
                } else if (in instanceof MethodInsnNode mi && mi.desc.contains("L" + host + ";")) {
                    return false;
                } else if (in instanceof FieldInsnNode f && (f.owner.equals(host) || f.desc.contains("L" + host + ";"))) {
                    return false;
                } else if (in instanceof TypeInsnNode t && t.desc.equals(host)) {
                    return false;
                }
            }
        }
        for (var f : n.fields) if (f.desc.contains("L" + host + ";")) return false;
        return true;
    }
}
