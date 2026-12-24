package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Forge 1.20.1 data JSON carried its load conditions under {@code conditions}; the data converter moves them to NeoForge's {@code neoforge:conditions}
 * (so NeoForge skips a recipe of an absent mod). 1.20.1 code that reads the conditions itself (a recipe reloader re-reading recipe JSON, then
 * {@code CraftingHelper.processConditions}) asks for {@code "conditions"} and would find none, so recipes 1.20.1 skipped are parsed and fail.
 * Where the literal {@code "conditions"} goes straight into a JSON object read ({@code JsonObject.has/get/...}, {@code GsonHelper.*(JsonObject,
 * String...)}), the key is chosen at run time: {@code neoforge:conditions} when the object has only that one, else {@code conditions} as before (loot
 * pools and entries keep their own {@code conditions}).
 */
final class ConditionsKey1201 {
    static final String HELPER = "org/kylepitcock/legacyconnector/v1_20_1/migrate/RecipeCompat";
    static final String HELPER_DESC = "(Lcom/google/gson/JsonObject;Ljava/lang/String;)Ljava/lang/String;";

    private ConditionsKey1201() {
    }

    static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (!(in instanceof LdcInsnNode l) || !"conditions".equals(l.cst)) continue;
                AbstractInsnNode next = l.getNext();
                while (next != null && next.getOpcode() < 0) next = next.getNext();
                if (!(next instanceof MethodInsnNode call) || !readsJsonObjectKey(call)) continue;
                // [object, "conditions"] -> [object, key]
                InsnList fix = new InsnList();
                fix.add(new InsnNode(Opcodes.DUP2));
                fix.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "conditionsKey", HELPER_DESC, false));
                fix.add(new InsnNode(Opcodes.SWAP));
                fix.add(new InsnNode(Opcodes.POP));
                m.instructions.insert(l, fix);
                m.maxStack += 2;
                n++;
            }
        }
        return n;
    }

    /** A call whose two last pushed operands are a JSON object and the key: JsonObject.x(String) or a static x(JsonObject, String) (nothing after the key). */
    private static boolean readsJsonObjectKey(MethodInsnNode call) {
        if (call.getOpcode() == Opcodes.INVOKEVIRTUAL && call.owner.equals("com/google/gson/JsonObject")) return call.desc.startsWith("(Ljava/lang/String;)");
        return call.getOpcode() == Opcodes.INVOKESTATIC && call.desc.startsWith("(Lcom/google/gson/JsonObject;Ljava/lang/String;)");
    }
}
