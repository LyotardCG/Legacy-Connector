package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.ACC_PUBLIC;
import static org.objectweb.asm.Opcodes.ALOAD;
import static org.objectweb.asm.Opcodes.ARETURN;
import static org.objectweb.asm.Opcodes.INVOKESPECIAL;
import static org.objectweb.asm.Opcodes.INVOKESTATIC;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A {@code self:} bridge (mc-bridges row answered by a helper through an interface) passes a marked super call on to the superclass, as the other bridges
 * do: a 1.18.2 model wrapper's {@code super.getQuads(state, side, rand, data)} is redirected to a helper that calls the 1.21.1 {@code getQuads} on the
 * object, which lands in the class's own bridge; without the forward the bridge ran the mod's old method again, whose guard then looked for the old
 * method in NeoForge's {@code BakedModelWrapper} (AbstractMethodError while meshing a chunk: Connected Glass panes).
 */
class SelfBridgeSuperCall1182Test {

    private static final String WRAPPER = "net/neoforged/neoforge/client/model/BakedModelWrapper";
    private static final String OLD = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;Ljava/util/Random;"
            + "Lnet/neoforged/neoforge/client/model/data/ModelData;)Ljava/util/List;";
    private static final String NEW = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;Lnet/minecraft/util/RandomSource;"
            + "Lnet/neoforged/neoforge/client/model/data/ModelData;Lnet/minecraft/client/renderer/RenderType;)Ljava/util/List;";

    @Test
    void aSelfBridgeForwardsAMarkedSuperCallToTheSuperclass() {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = ACC_PUBLIC;
        n.name = "test/PaneModel";
        n.superName = WRAPPER;
        n.interfaces = new ArrayList<>();
        MethodNode quads = new MethodNode(ACC_PUBLIC, "getQuads", OLD, null, null);
        for (int i = 0; i <= 4; i++) quads.instructions.add(new VarInsnNode(ALOAD, i));
        quads.instructions.add(new MethodInsnNode(INVOKESPECIAL, WRAPPER, "getQuads", OLD, false));
        quads.instructions.add(new InsnNode(ARETURN));
        n.methods.add(quads);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.18.2"));

        MethodNode bridge = null;
        for (MethodNode m : n.methods) if (m.name.equals("getQuads") && m.desc.equals(NEW)) bridge = m;
        assertNotNull(bridge, "the 1.21.1 getQuads is bridged");
        boolean forward = false;
        boolean superNew = false;
        boolean helper = false;
        for (AbstractInsnNode insn : bridge.instructions) {
            if (!(insn instanceof MethodInsnNode mi)) continue;
            if (mi.getOpcode() == INVOKESTATIC && mi.owner.endsWith("/SuperCalls") && mi.name.equals("forward")) forward = true;
            if (mi.getOpcode() == INVOKESPECIAL && mi.owner.equals(WRAPPER) && mi.name.equals("getQuads") && mi.desc.equals(NEW)) superNew = true;
            if (mi.getOpcode() == INVOKESTATIC && mi.owner.endsWith("/Render1182") && mi.name.equals("getQuads")) helper = true;
        }
        assertTrue(helper, "the bridge is answered by the self: helper");
        assertTrue(forward, "a marked super call is passed on");
        assertTrue(superNew, "to the superclass's 1.21.1 getQuads");
    }
}
