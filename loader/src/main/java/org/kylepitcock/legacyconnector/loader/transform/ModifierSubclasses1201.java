package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Predicate;

/**
 * Subclasses of the attribute modifier (1.16 to 1.20.1, stage D). The modifier was a class a mod could extend, mostly to compute its amount
 * ({@code getAmount()} overridden by an anonymous class); 1.21.1's modifier is a final record. A subclass
 * extends the layer's {@code LegacyAttributeModifier1201} instead (its constructors and methods are the old modifier's), and each
 * {@code new Sub(...)}, in any class of the set, is followed by {@code LegacyAttributeModifier1201.record(sub)}, which makes the 1.21.1 modifier and
 * remembers its source: the mod's code then holds a modifier as it declared. The 1.20.1 call table reads the source's amount again when such a
 * modifier is added to an attribute or read ({@code addTransientModifier}, {@code addPermanentModifier}, {@code getAmount}).
 *
 * <p>A subclass named as a type (a field or variable typed by the subclass, a call of its own method on it) is not covered: the value is the
 * 1.21.1 modifier. Mods name these classes only as the modifier (anonymous classes).
 */
final class ModifierSubclasses1201 {
    private ModifierSubclasses1201() {
    }

    static final String MODIFIER = "net/minecraft/world/entity/ai/attributes/AttributeModifier";
    static final String BASE = "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyAttributeModifier1201";

    /** {@code subclasses}: the classes of the jar and of the other jars of the set whose superclass is the modifier. Returns the changes made. */
    static int apply(ClassNode node, Predicate<String> subclasses) {
        int n = 0;
        if (MODIFIER.equals(node.superName)) {
            node.superName = BASE;
            n++;
            for (MethodNode m : node.methods) {
                if (m.instructions == null) continue;
                for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                    // the super constructor call and super.getAmount() and the like go to the layer's class
                    if (in instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL && call.owner.equals(MODIFIER)) {
                        call.owner = BASE;
                        n++;
                    }
                }
            }
        }
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            // the NEW instructions not yet constructed, innermost last: a constructor call with one pending is a construction, else a super call
            Deque<String> pending = new ArrayDeque<>();
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in instanceof TypeInsnNode type && type.getOpcode() == Opcodes.NEW) {
                    pending.push(type.desc);
                } else if (in instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL && call.name.equals("<init>")) {
                    if (pending.isEmpty() || !pending.peek().equals(call.owner)) continue;
                    pending.pop();
                    if (!subclasses.test(call.owner)) continue;
                    MethodInsnNode record = new MethodInsnNode(Opcodes.INVOKESTATIC, BASE, "record", "(Ljava/lang/Object;)L" + MODIFIER + ";", false);
                    m.instructions.insert(call, record);
                    in = record;
                    n++;
                }
            }
        }
        return n;
    }
}
