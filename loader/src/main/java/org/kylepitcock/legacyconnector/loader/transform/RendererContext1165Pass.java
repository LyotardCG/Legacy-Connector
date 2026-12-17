package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forward stage A1 (1.16.5 to 1.17.1): renderers are built from a provider context. A 1.16 entity renderer constructor took the
 * {@code EntityRenderDispatcher} first (and some an {@code ItemRenderer} after it), a block entity renderer constructor the
 * {@code BlockEntityRenderDispatcher}; 1.17 takes {@code EntityRendererProvider.Context} / {@code BlockEntityRendererProvider.Context}, which carries the
 * dispatcher, the item renderer and the models. A call of a Minecraft renderer constructor that 1.21.1 no longer has becomes the one with the context in
 * the dispatcher's place (and the item renderer dropped where 1.21.1 dropped it), the context made from the dispatcher by
 * {@code org.kylepitcock.legacyconnector.v1_16_5.migrate.Render1165}. Names are the host's.
 */
final class RendererContext1165Pass {
    static final String HELPER = "org/kylepitcock/legacyconnector/v1_16_5/migrate/Render1165";
    static final String ENTITY_DISPATCHER = "net/minecraft/client/renderer/entity/EntityRenderDispatcher";
    static final String ENTITY_CONTEXT = "net/minecraft/client/renderer/entity/EntityRendererProvider$Context";
    static final String BE_DISPATCHER = "net/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher";
    static final String BE_CONTEXT = "net/minecraft/client/renderer/blockentity/BlockEntityRendererProvider$Context";
    static final String ITEM_RENDERER = "net/minecraft/client/renderer/entity/ItemRenderer";

    private RendererContext1165Pass() {}

    static int apply(ClassNode node, Mc1201Hierarchy h) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (!(in instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKESPECIAL || !call.name.equals("<init>")) continue;
                String context = call.desc.startsWith("(L" + ENTITY_DISPATCHER + ";") ? ENTITY_CONTEXT
                        : call.desc.startsWith("(L" + BE_DISPATCHER + ";") ? BE_CONTEXT : null;
                if (context == null || !h.isMinecraft(call.owner)) continue;
                var members = McMembers1201.get(call.owner);
                if (members == null || members.methods().contains("<init>" + call.desc)) continue;
                String now = withContext(call.desc, context, members.methods());
                if (now == null) continue;
                rewrite(m, call, now, context);
                n++;
            }
        }
        return n;
    }

    /** The 1.21.1 constructor descriptor that is {@code old} with the context for the dispatcher (and without item renderers), or null. */
    static String withContext(String old, String context, java.util.Set<String> declared) {
        Type[] args = Type.getArgumentTypes(old);
        StringBuilder all = new StringBuilder("(L" + context + ";");
        StringBuilder noItems = new StringBuilder(all);
        for (int i = 1; i < args.length; i++) {
            all.append(args[i].getDescriptor());
            if (!(args[i].getSort() == Type.OBJECT && args[i].getInternalName().equals(ITEM_RENDERER))) noItems.append(args[i].getDescriptor());
        }
        for (String c : List.of(all + ")V", noItems + ")V")) if (declared.contains("<init>" + c)) return c;
        return null;
    }

    private static void rewrite(MethodNode m, MethodInsnNode call, String now, String context) {
        Type[] old = Type.getArgumentTypes(call.desc);
        Type[] neu = Type.getArgumentTypes(now);
        int[] slot = new int[old.length];
        int next = m.maxLocals;
        for (int i = 0; i < old.length; i++) {
            slot[i] = next;
            next += old[i].getSize();
        }
        m.maxLocals = next;
        InsnList il = new InsnList();
        for (int i = old.length - 1; i >= 0; i--) il.add(new VarInsnNode(old[i].getOpcode(Opcodes.ISTORE), slot[i]));
        il.add(new VarInsnNode(Opcodes.ALOAD, slot[0]));
        String dispatcher = old[0].getInternalName();
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, context.equals(ENTITY_CONTEXT) ? "entityContext" : "blockEntityContext",
                "(L" + dispatcher + ";)L" + context + ";", false));
        // the old arguments after the dispatcher, in order, without those the new descriptor dropped
        List<Integer> kept = new ArrayList<>();
        int o = 1;
        for (int j = 1; j < neu.length; j++) {
            while (o < old.length && !old[o].equals(neu[j])) o++;
            kept.add(o++);
        }
        for (int i : kept) il.add(new VarInsnNode(old[i].getOpcode(Opcodes.ILOAD), slot[i]));
        m.instructions.insertBefore(call, il);
        call.desc = now;
        m.maxStack += 2;
    }
}
