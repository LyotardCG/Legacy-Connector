package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A 1.19.2 {@code @Inject} into {@code DebugScreenOverlay.render(PoseStack)} before the left text: 1.20+ draws the text in a lambda of render that
 * takes the GuiGraphics. The S row moves the injection into {@code lambda$render$2}; the selector keeps the old descriptor, and the proof re-signs it
 * like any GUI method whose PoseStack became a GuiGraphics (the handler is handed the graphics object's pose stack). Before, every {@code lambda$} name
 * was left unjudged, so the selector named a method that does not exist and the handler (a font scale on that pose stack) never ran.
 */
class LambdaMove1201Test {
    private static final String HOST = "net/minecraft/client/gui/components/DebugScreenOverlay";
    private static final String PS = "Lcom/mojang/blaze3d/vertex/PoseStack;";
    private static final String GG = "Lnet/minecraft/client/gui/GuiGraphics;";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String LAMBDA = "lambda$render$2";

    private static HostIndex index() {
        return new HostIndex() {
            public boolean hasClass(String owner) { return HOST.equals(owner); }
            public Lookup methods(String owner, String name) {
                if (!HOST.equals(owner)) return null;
                if ("render".equals(name) || LAMBDA.equals(name)) return new Lookup(List.of("(" + GG + ")V"), List.of("(" + GG + ")V"), true);
                return new Lookup(List.of(), List.of(), true);
            }
            public Boolean isStatic(String owner, String name, String desc) { return HOST.equals(owner) ? Boolean.FALSE : null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
    }

    @SuppressWarnings("unchecked")
    @Test
    void aHookMovedIntoTheRenderLambdaTakesTheGraphicsObject() {
        MethodNode h = new MethodNode(Opcodes.ACC_PUBLIC, "renderFontScaleBefore", "(" + PS + CI + ")V", null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", "L" + HOST + ";drawGameInformation(" + PS + ")V"));
        AnnotationNode a = new AnnotationNode(INJECT);
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("render")), "at", at));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        h.instructions.add(new InsnNode(Opcodes.FCONST_1));
        h.instructions.add(new InsnNode(Opcodes.FCONST_1));
        h.instructions.add(new InsnNode(Opcodes.FCONST_1));
        h.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "com/mojang/blaze3d/vertex/PoseStack", "scale", "(FFF)V", false));
        h.instructions.add(new InsnNode(Opcodes.RETURN));
        h.maxLocals = 3;
        h.maxStack = 4;
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/DebugMixin";
        node.methods.add(h);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(node, List.of(HOST), index(), Map.of(a, List.of("(" + PS + ")V")), counts));
        // the injector sits on the handler or on a wrapper of the new shape; either way it names the lambda as 1.21.1 declares it
        String selector = null;
        MethodNode carrier = null;
        for (MethodNode m : node.methods) {
            if (m.visibleAnnotations == null) continue;
            for (AnnotationNode n : m.visibleAnnotations) {
                if (!INJECT.equals(n.desc)) continue;
                List<Object> v = n.values;
                selector = (String) ((List<Object>) v.get(v.indexOf("method") + 1)).get(0);
                carrier = m;
            }
        }
        assertNotNull(carrier, "the injection is kept: " + counts.notes);
        assertEquals(LAMBDA + "(" + GG + ")V", selector, "the selector names the lambda with its 1.21.1 descriptor: " + counts.notes);
        assertEquals("(" + GG + CI + ")V", carrier.desc, "the injected method takes what the lambda is handed");
        boolean pose = false;
        for (MethodNode m : node.methods) {
            for (var insn : m.instructions) if (insn instanceof MethodInsnNode c && c.name.equals("pose") && c.owner.endsWith("Gui1192")) pose = true;
        }
        assertTrue(pose, "the graphics object is turned back into its pose stack for the old handler");
    }
}
