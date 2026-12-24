package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A 1.19.2 {@code @Inject} with a name-only selector into a GUI method that drew with a {@code PoseStack} ({@code AbstractWidget.renderButton(PoseStack,
 * int, int, float)}, 1.21.1 {@code renderWidget(GuiGraphics, int, int, float)}): the handler captures the PoseStack, so no 1.21.1 overload took its
 * parameters and the injection was dropped. It now targets the GuiGraphics overload and gets the graphics object's pose stack, as a handler whose selector
 * carried the full old descriptor already did.
 */
class GraphicsNameOnly1201Test {
    private static final String HOST = "net/minecraft/client/gui/components/AbstractWidget";
    private static final String PS = "Lcom/mojang/blaze3d/vertex/PoseStack;";
    private static final String GG = "Lnet/minecraft/client/gui/GuiGraphics;";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String NEW_TARGET = "(" + GG + "IIF)V";

    private static HostIndex index(List<String> overloads) {
        return new HostIndex() {
            public boolean hasClass(String owner) { return HOST.equals(owner); }
            public Lookup methods(String owner, String name) {
                if (!HOST.equals(owner)) return null;
                return "renderWidget".equals(name) ? new Lookup(overloads, overloads, true) : new Lookup(List.of(), List.of(), true);
            }
            public Boolean isStatic(String owner, String name, String desc) { return HOST.equals(owner) ? Boolean.FALSE : null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
    }

    private static MethodNode handler() {
        return handler("(" + PS + "IIF" + CI + ")V");
    }

    private static MethodNode handler(String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "drawPreview", desc, null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "TAIL"));
        AnnotationNode a = new AnnotationNode(INJECT);
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("renderWidget")), "at", new ArrayList<>(List.of(at))));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        // the handler draws with the pose stack it captured
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxLocals = 6;
        m.maxStack = 1;
        return m;
    }

    private static ClassNode mixin(MethodNode handler) {
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/AbstractWidgetMixin";
        node.access = Opcodes.ACC_PUBLIC;
        node.methods.add(handler);
        return node;
    }

    @SuppressWarnings("unchecked")
    private static String selector(MethodNode h) {
        List<Object> v = h.visibleAnnotations.get(0).values;
        return (String) ((List<Object>) v.get(v.indexOf("method") + 1)).get(0);
    }

    private static MethodNode injector(ClassNode node) {
        for (MethodNode m : node.methods) {
            if (m.visibleAnnotations == null) continue;
            for (AnnotationNode a : m.visibleAnnotations) if (INJECT.equals(a.desc)) return m;
        }
        return null;
    }

    @Test
    void aNameOnlyPoseStackHandlerTargetsTheGraphicsOverload() {
        ClassNode node = mixin(handler());
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(node, List.of(HOST), index(List.of(NEW_TARGET)), java.util.Map.of(), counts), counts.notes.toString());
        MethodNode inj = injector(node);
        assertEquals("renderWidget" + NEW_TARGET, selector(inj), counts.notes.toString());
        assertEquals("(" + GG + "IIF" + CI + ")V", inj.desc, "the injecting handler takes what 1.21.1 passes");
        boolean pose = false;
        for (AbstractInsnNode i = inj.instructions.getFirst(); i != null; i = i.getNext()) {
            if (i instanceof MethodInsnNode mi && (mi.owner + "." + mi.name).equals("org/kylepitcock/legacyconnector/v1_19_2/migrate/Gui1192.pose")) pose = true;
        }
        assertTrue(pose, "the old handler gets the graphics object's pose stack");
    }

    @Test
    void anotherChangeIsNotThisRule() {
        // the float became an int as well: not only PoseStack -> GuiGraphics, so the injection is not moved
        ClassNode node = mixin(handler());
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(node, List.of(HOST), index(List.of("(" + GG + "III)V")), java.util.Map.of(), counts);
        assertNull(injector(node), "dropped, as before");
        assertTrue(counts.notes.stream().anyMatch(n -> n.contains("no overload of renderWidget takes the handler's parameters")), counts.notes.toString());
    }

    @Test
    void aPoseStackHandlerFollowsAGraphicsMethodThatAlsoGainedParameters() {
        // ChatComponent.render(PoseStack, int tickCount) -> render(GuiGraphics, int tickCount, int mouseX, int mouseY, boolean focused)
        ClassNode node = mixin(handler("(" + PS + "I" + CI + ")V"));
        String target = "(" + GG + "IIIZ)V";
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(node, List.of(HOST), index(List.of(target)), java.util.Map.of(), counts), counts.notes.toString());
        MethodNode inj = injector(node);
        assertEquals("renderWidget" + target, selector(inj), counts.notes.toString());
        assertEquals("(" + GG + "IIIZ" + CI + ")V", inj.desc);
    }

    @Test
    void alignment() {
        org.objectweb.asm.Type ps = org.objectweb.asm.Type.getType(PS), i = org.objectweb.asm.Type.INT_TYPE;
        assertEquals(List.of("org/kylepitcock/legacyconnector/v1_19_2/migrate/Gui1192.pose@0", "1"),
                InjectionRepair.graphicsAlignment(List.of(ps, i), org.objectweb.asm.Type.getArgumentTypes("(" + GG + "IIIZ)V")));
        // no PoseStack swapped: not this rule (plain added parameters have their own)
        assertNull(InjectionRepair.graphicsAlignment(List.of(i), org.objectweb.asm.Type.getArgumentTypes("(II)V")));
        // more than three added parameters: no
        assertNull(InjectionRepair.graphicsAlignment(List.of(ps), org.objectweb.asm.Type.getArgumentTypes("(" + GG + "IIII)V")));
    }
}
