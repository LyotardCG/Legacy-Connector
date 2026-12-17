package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;

/**
 * A mod's guarded reflective lookup of a Forge field ({@code ObfuscationReflectionHelper.findField} inside a {@code try}) is told which exceptions the
 * guard catches. Mods reached Forge internals this way and guarded the lookup with the checked exception they expected (often only
 * {@code IllegalAccessException}); NeoForge dropped some of those fields, and its {@code UnableToFindFieldException} (a runtime exception) then went past
 * the guard and failed the class's initialisation instead of running the mod's own fallback. The call becomes
 * {@code findField(owner, name, handlers)} of the runtime helper, which reports a missing field as the first of the guard's exception types that can
 * stand for it. Unguarded lookups are left as they are.
 */
final class GuardedLookups1201 {
    static final String HELPER = "org/kylepitcock/legacyconnector/v1_20_1/migrate/GuardedLookups1201";
    private static final String DESC = "(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/reflect/Field;";
    private static final String HELPER_DESC = "(Ljava/lang/Class;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/reflect/Field;";

    private GuardedLookups1201() {}

    static boolean isLookup(MethodInsnNode call) {
        return call.getOpcode() == Opcodes.INVOKESTATIC && call.name.equals("findField") && call.desc.equals(DESC)
                && (call.owner.equals("net/neoforged/fml/util/ObfuscationReflectionHelper") || call.owner.equals("net/minecraftforge/fml/util/ObfuscationReflectionHelper"));
    }

    static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.tryCatchBlocks == null || m.tryCatchBlocks.isEmpty() || m.instructions.size() == 0) continue;
            for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
                if (!(i instanceof MethodInsnNode call) || !isLookup(call)) continue;
                String handlers = handlers(m, call);
                if (handlers.isEmpty()) continue;
                InsnList before = new InsnList();
                before.add(new LdcInsnNode(handlers));
                m.instructions.insertBefore(call, before);
                call.owner = HELPER;
                call.desc = HELPER_DESC;
                m.maxStack = Math.max(m.maxStack, 3);
                n++;
            }
        }
        return n;
    }

    /** The exception types of the handlers covering {@code insn}, in the order the JVM tries them ({@code *} for a catch-all), comma separated. */
    static String handlers(MethodNode m, AbstractInsnNode insn) {
        int at = m.instructions.indexOf(insn);
        List<String> out = new ArrayList<>();
        for (TryCatchBlockNode t : m.tryCatchBlocks) {
            if (m.instructions.indexOf(t.start) <= at && at < m.instructions.indexOf(t.end)) out.add(t.type == null ? "*" : t.type);
        }
        return String.join(",", out);
    }
}
