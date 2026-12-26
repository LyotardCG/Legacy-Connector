package org.kylebeep.legacyconnector.mixinplugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Mixin's local capture shrinks a frame at a CHOP by the frame's whole size, so a capture after the tooltip's image loop (at {@code popPose}) lost the
 * tooltip's y and every later local. After the rewrite the frame there is a full frame that still names them, and no CHOP frame is left.
 */
class LocalCaptureFramesTest {
    private static ClassNode graphics() throws Exception {
        return graphics(0);
    }

    private static ClassNode graphics(int flags) throws Exception {
        ClassNode node = new ClassNode();
        try (InputStream in = LocalCaptureFramesTest.class.getResourceAsStream("/net/minecraft/client/gui/GuiGraphics.class")) {
            new ClassReader(in).accept(node, flags);
        }
        return node;
    }

    @Test
    void theExpandedNodeAlreadyNamesThemSoOnlyMixinsKeptCopyChops() throws Exception {
        // ModLauncher reads the target with expanded frames: the node is right, the frames Mixin kept from the compiled class are not (refreshChops)
        ClassNode owner = graphics(ClassReader.EXPAND_FRAMES);
        MethodNode render = method(owner, "renderTooltipInternal");
        FrameNode frame = frameBefore(render, "popPose");
        assertEquals(Opcodes.F_NEW, frame.type);
        assertEquals(17, frame.local.size());
        assertTrue(LocalCaptureFrames.fullChops(owner).isEmpty(), "nothing to rewrite in an expanded node");
    }

    private static MethodNode method(ClassNode owner, String name) {
        for (MethodNode m : owner.methods) if (m.name.equals(name)) return m;
        throw new AssertionError(name);
    }

    private static FrameNode frameBefore(MethodNode method, String call) {
        FrameNode last = null;
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof FrameNode frame) last = frame;
            if (insn instanceof MethodInsnNode m && m.name.equals(call)) return last;
        }
        throw new AssertionError(call);
    }

    @Test
    void theTooltipsLocalsStayInScopeAtPopPose() throws Exception {
        ClassNode owner = graphics();
        MethodNode render = method(owner, "renderTooltipInternal");
        assertEquals(Opcodes.F_CHOP, frameBefore(render, "popPose").type, "vanilla still chops right before popPose");

        List<MethodNode> changed = LocalCaptureFrames.fullChops(owner);
        assertTrue(changed.contains(render));
        FrameNode frame = frameBefore(render, "popPose");
        assertEquals(Opcodes.F_FULL, frame.type);
        // this, font, components, mouseX, mouseY, positioner, preEvent, i, j, i2, j2, vector2ic, l, i1, j1, colorEvent, k1
        assertEquals(17, frame.local.size());
        assertEquals("org/joml/Vector2ic", frame.local.get(11));
        assertEquals(Opcodes.INTEGER, frame.local.get(13));
        assertEquals("net/neoforged/neoforge/client/event/RenderTooltipEvent$Color", frame.local.get(15));
        for (MethodNode m : owner.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext())
                assertFalse(insn instanceof FrameNode f && f.type == Opcodes.F_CHOP, "a CHOP frame is left in " + m.name);
        }
    }

    @Test
    void theStartFrameListsThisAndTheParameters() {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "m", "(JLjava/lang/String;[I)V", null, null);
        assertEquals(List.of("a/B", Opcodes.LONG, "java/lang/String", "[I"), LocalCaptureFrames.initialLocals("a/B", m));
    }

    /**
     * Mixin forgets the locals of an ended branch only at a full frame: kept as expanded frames, the floats of LivingEntity.travel's water branch were
     * back at the ground friction, and a native mod's {@code @ModifyVariable} that needs exactly one float there failed the start of the game.
     */
    @Test
    void theFramesKeptForMixinAreFullFramesWithTheSameLocals() throws Exception {
        ClassNode owner = new ClassNode();
        try (InputStream in = LocalCaptureFramesTest.class.getResourceAsStream("/net/minecraft/world/entity/LivingEntity.class")) {
            new ClassReader(in).accept(owner, ClassReader.EXPAND_FRAMES);
        }
        MethodNode travel = method(owner, "travel");
        List<FrameNode> expanded = frames(travel);
        List<FrameNode> kept = frames(LocalCaptureFrames.framesOnly(travel));
        assertFalse(expanded.isEmpty());
        assertEquals(expanded.size(), kept.size());
        for (int i = 0; i < kept.size(); i++) {
            assertEquals(Opcodes.F_NEW, expanded.get(i).type, "the node itself is not changed");
            assertEquals(Opcodes.F_FULL, kept.get(i).type);
            assertEquals(expanded.get(i).local, kept.get(i).local);
        }
    }

    private static List<FrameNode> frames(MethodNode method) {
        List<FrameNode> out = new java.util.ArrayList<>();
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) if (insn instanceof FrameNode f) out.add(f);
        return out;
    }

    private static MethodNode handler(ClassNode mixin, String annotation, Object... values) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "handler" + mixin.methods.size(), "(F)F", null, null);
        org.objectweb.asm.tree.AnnotationNode a = new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/injection/" + annotation + ";");
        a.values = new java.util.ArrayList<>(List.of(values));
        m.visibleAnnotations = new java.util.ArrayList<>(List.of(a));
        mixin.methods.add(m);
        return m;
    }

    @Test
    void onlyMethodsWhoseLocalsAMixinReadsAreSelected() {
        ClassNode mixin = new ClassNode();
        handler(mixin, "Inject", "method", List.of("tick"));
        assertTrue(LocalCaptureFrames.capturing(mixin).isEmpty(), "a hook without locals changes nothing for the other mods");
        handler(mixin, "Inject", "method", List.of("render(II)V"), "locals", new String[] {"LLocalCapture;", "CAPTURE_FAILHARD"});
        handler(mixin, "ModifyVariable", "method", List.of("Lnet/minecraft/world/entity/LivingEntity;hurt(LX;F)Z"));
        MethodNode sugar = handler(mixin, "ModifyArg", "method", List.of("<init>"));
        @SuppressWarnings("unchecked")
        List<org.objectweb.asm.tree.AnnotationNode>[] parameters = new List[] {List.of(new org.objectweb.asm.tree.AnnotationNode("Lcom/llamalad7/mixinextras/sugar/Local;"))};
        sugar.invisibleParameterAnnotations = parameters;
        assertEquals(java.util.Set.of("render", "hurt", "<init>"), LocalCaptureFrames.capturing(mixin));
        handler(mixin, "ModifyVariable", "method", List.of("lambda$tick*"));
        assertTrue(LocalCaptureFrames.capturing(mixin).contains(LocalCaptureFrames.ANY), "a pattern can match any method");
    }

    /** What the game shows the plugin: MixinExtras has moved the injector into its wrapper and the parameters' annotations beside it. */
    @Test
    void aHandlerMixinExtrasHasWrappedIsStillRead() {
        ClassNode mixin = new ClassNode();
        MethodNode local = handler(mixin, "ModifyArg", "method", List.of("tick"));
        LegacyHookTargetsTest.wrap(local, "Lcom/llamalad7/mixinextras/sugar/Local;");
        MethodNode shared = handler(mixin, "Inject", "method", List.of("render"));
        LegacyHookTargetsTest.wrap(shared, "Lcom/llamalad7/mixinextras/sugar/Share;");
        assertEquals(java.util.Set.of("tick"), LocalCaptureFrames.capturing(mixin), "@Share reads no local of the method");
    }

    @Test
    void methodsThatWereNotSelectedKeepTheirFrames() throws Exception {
        ClassNode owner = graphics();
        List<MethodNode> changed = LocalCaptureFrames.fullChops(owner, java.util.Set.of("renderTooltipInternal"));
        assertEquals(List.of("renderTooltipInternal"), changed.stream().map(m -> m.name).distinct().toList());
    }
}
