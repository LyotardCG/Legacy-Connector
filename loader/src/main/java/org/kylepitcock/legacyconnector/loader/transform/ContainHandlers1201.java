package org.kylepitcock.legacyconnector.loader.transform;

import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A {@code @SubscribeEvent} method of a mod whose event belongs to the mod bus (registration, setup, config, IMC and load complete events) runs inside FML's
 * loading: an exception ends the whole start. NeoForge registers these methods itself ({@code @EventBusSubscriber}), so the runtime cannot wrap them
 * where they are registered. The body is wrapped instead: {@code try { body } catch (Throwable t) { LoadGuard1201.contain(event, t); }}. The runtime helper
 * rethrows unless the exception can be attributed to a translated mod and the game is still loading (see {@code LoadGuard1201}).
 */
final class ContainHandlers1201 {
    private static final String SUBSCRIBE = "Lnet/neoforged/bus/api/SubscribeEvent;";
    private static final String HELPER = "org/kylepitcock/legacyconnector/v1_20_1/LoadGuard1201";

    private ContainHandlers1201() {}

    /** @return the number of handlers wrapped */
    static int apply(ClassNode node, Mc1201Hierarchy hierarchy, ShimIndex shim) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0 || (m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) continue;
            if (m.visibleAnnotations == null || m.visibleAnnotations.stream().noneMatch(a -> SUBSCRIBE.equals(a.desc))) continue;
            Type[] params = Type.getArgumentTypes(m.desc);
            if (params.length != 1 || params[0].getSort() != Type.OBJECT || Type.getReturnType(m.desc).getSort() != Type.VOID) continue;
            if (!ForgeBusDefault1201.modBusEvent(params[0].getInternalName(), hierarchy, shim)) continue;
            boolean isStatic = (m.access & Opcodes.ACC_STATIC) != 0;
            LabelNode start = new LabelNode();
            LabelNode end = new LabelNode();
            LabelNode handler = new LabelNode();
            int local = m.maxLocals;
            m.instructions.insert(start);
            m.instructions.add(end);
            InsnList h = new InsnList();
            h.add(handler);
            h.add(new VarInsnNode(Opcodes.ASTORE, local));
            h.add(new VarInsnNode(Opcodes.ALOAD, isStatic ? 0 : 1));
            h.add(new VarInsnNode(Opcodes.ALOAD, local));
            h.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "contain", "(Ljava/lang/Object;Ljava/lang/Throwable;)V", false));
            h.add(new InsnNode(Opcodes.RETURN));
            m.instructions.add(h);
            m.tryCatchBlocks.add(new TryCatchBlockNode(start, end, handler, "java/lang/Throwable"));
            m.maxLocals = local + 1;
            m.maxStack = Math.max(m.maxStack, 2);
            n++;
        }
        return n;
    }
}
