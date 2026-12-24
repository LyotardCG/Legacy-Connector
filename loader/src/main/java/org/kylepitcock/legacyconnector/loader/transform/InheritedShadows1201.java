package org.kylepitcock.legacyconnector.loader.transform;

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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A mixin that extends another mixin of the jar ({@code AbstractArrowMixin extends ProjectileMixin extends EntityMixin}, Mixin's mixin inheritance) uses
 * the {@code @Shadow} members its mixin superclasses declare as {@code this.random}, {@code this.remove()}: references owned by the mixin class itself.
 * Mixin resolves them to the game members of the class it merges into, so they mean the game's members; the translation saw a member of the mod's own
 * class and gave them none of the rewrites the game's member gets (the shadow mixin's own references get them): {@code Entity.random} stayed a
 * {@code java.util.Random}, {@code Entity.remove()} a call of a method 1.21.1 lacks.
 *
 * <p>Such a reference is given the owner the shadow stands for: the declaring mixin's target. Mixin requires a mixin superclass's target to be a superclass
 * of the subclass mixin's target, so the owner holds in the merged class. Only members that the 1.21.1 target chain does not have with that name and
 * descriptor (removed, renamed or retyped since the jar's version) are moved: those are the references the call, field and member tables rewrite; a
 * shadow that still matches keeps working as it is and is left alone. Runs before the call and field rewrites.</p>
 */
final class InheritedShadows1201 {
    private InheritedShadows1201() {}

    static int apply(ClassNode node, Mc1201Hierarchy h) {
        if (!Mixin1201.isMixin(node) || node.methods.isEmpty()) return 0;
        Set<String> chain = new HashSet<>();
        chain.add(node.name);
        Set<String> own = new HashSet<>();
        for (FieldNode f : node.fields) own.add(f.name + ":" + f.desc);
        for (MethodNode m : node.methods) own.add(m.name + m.desc);
        Map<String, String> owners = new HashMap<>(); // "name:desc" / "name(desc)" of an inherited shadow -> the game class it stands for
        Set<String> seen = new HashSet<>();
        for (String s = node.superName; s != null && seen.add(s); ) {
            ClassNode sup = h.modClass(s);
            if (sup == null || !Mixin1201.isMixin(sup)) break;
            chain.add(sup.name);
            List<String> targets = Mixin1201.targetsOf(sup);
            String target = targets.size() == 1 && targets.get(0).startsWith("net/minecraft/") ? targets.get(0) : null;
            for (FieldNode f : sup.fields) {
                String key = f.name + ":" + f.desc;
                if (own.contains(key) || owners.containsKey(key)) continue;
                own.add(key); // the nearest declaration wins, shadow or not
                if (target == null || (f.access & Opcodes.ACC_STATIC) != 0 || !Mixin1201.plainShadow(f.invisibleAnnotations, f.visibleAnnotations)) continue;
                if (Boolean.FALSE.equals(Mixin1201.targetChainHas(target, key, false, h))) owners.put(key, target);
            }
            for (MethodNode m : sup.methods) {
                String key = m.name + m.desc;
                if (own.contains(key) || owners.containsKey(key)) continue;
                own.add(key);
                if (target == null || (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0 || m.name.startsWith("<")
                        || !Mixin1201.plainShadow(m.invisibleAnnotations, m.visibleAnnotations)) continue;
                if (Boolean.FALSE.equals(Mixin1201.targetChainHas(target, key, true, h))) owners.put(key, target);
            }
            s = sup.superName;
        }
        if (owners.isEmpty()) return 0;
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in instanceof FieldInsnNode f && (f.getOpcode() == Opcodes.GETFIELD || f.getOpcode() == Opcodes.PUTFIELD) && chain.contains(f.owner)) {
                    String to = owners.get(f.name + ":" + f.desc);
                    if (to != null) {
                        f.owner = to;
                        n++;
                    }
                } else if (in instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKEVIRTUAL && chain.contains(c.owner)) {
                    String to = owners.get(c.name + c.desc);
                    if (to != null) {
                        c.owner = to;
                        n++;
                    }
                }
            }
        }
        return n;
    }
}
