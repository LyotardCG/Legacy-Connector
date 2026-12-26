package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Stage 3 (client) of the 1.19.2 forward stage: the rows of {@code forward/1.19.2} (GUI drawing with a PoseStack, GuiComponent, widgets, buttons, item
 * rendering in screens) applied with the real C+D chain to synthetic 1.19.2 classes, already renamed as the remapper leaves them (mc-classes.tsv).
 * Each test checks how the arguments of one bridge or rewritten call are mapped.
 */
class Client1192RowsTest implements Opcodes {
    private static final String MIG = "org/kylebeep/legacyconnector/v1_19_2/migrate/";
    private static final String GUI = MIG + "Gui1192";
    private static final String P = "Lcom/mojang/blaze3d/vertex/PoseStack;";
    private static final String G = "Lnet/minecraft/client/gui/GuiGraphics;";
    private static final String SCREEN = "net/minecraft/client/gui/screens/Screen";
    private static final String ACS = "net/minecraft/client/gui/screens/inventory/AbstractContainerScreen";
    private static final String BUTTON = "net/minecraft/client/gui/components/Button";
    private static final String COMP = "Lnet/minecraft/network/chat/Component;";
    private static final String ONPRESS = "Lnet/minecraft/client/gui/components/Button$OnPress;";

    private static final Mc1201Tables CHAIN = Mc1201Tables.loadChain(ForwardStage.chainFrom("1.19.2"));

    private static ClassNode cls(String name, String sup) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = sup;
        return n;
    }

    private static MethodNode method(ClassNode n, int access, String name, String desc) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        m.maxLocals = 10;
        m.maxStack = 10;
        n.methods.add(m);
        return m;
    }

    private static MethodNode declared(ClassNode n, String name, String desc) {
        for (MethodNode m : n.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    private static List<MethodInsnNode> calls(MethodNode m) {
        List<MethodInsnNode> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) out.add(c);
        return out;
    }

    private static MethodInsnNode find(MethodNode m, String owner, String name) {
        for (MethodInsnNode c : calls(m)) if (c.owner.equals(owner) && c.name.equals(name)) return c;
        return null;
    }

    private static void apply(ClassNode... nodes) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        for (ClassNode n : nodes) h.add(n);
        for (ClassNode n : nodes) Mc1201Migration.apply(n, h, CHAIN);
    }

    /** {@code void render(PoseStack ps, int x, int y, float pt) { <body>; super.render(ps, x, y, pt); }} */
    private static MethodNode renderCallingSuper(ClassNode n, String superOwner) {
        MethodNode m = method(n, ACC_PUBLIC, "render", "(" + P + "IIF)V");
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new VarInsnNode(ILOAD, 2));
        m.instructions.add(new VarInsnNode(ILOAD, 3));
        m.instructions.add(new VarInsnNode(FLOAD, 4));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, superOwner, "render", "(" + P + "IIF)V", false));
        m.instructions.add(new InsnNode(RETURN));
        return m;
    }

    @Test
    void screenRenderGetsAGraphicsBridgeAndItsSuperCallDrawsThroughTheGraphicsOfThePose() {
        ClassNode screen = cls("test/MyScreen", SCREEN);
        MethodNode render = renderCallingSuper(screen, SCREEN);
        apply(screen);

        MethodNode bridge = declared(screen, "render", "(" + G + "IIF)V");
        assertNotNull(bridge, "render(GuiGraphics, ...) bridge");
        MethodInsnNode pose = find(bridge, GUI, "pose");
        assertNotNull(pose);
        assertEquals("(" + G + ")" + P, pose.desc);
        MethodInsnNode old = find(bridge, "test/MyScreen", "render");
        assertEquals("(" + P + "IIF)V", old.desc);

        // super.render(ps, ...) -> super.render(Gui1192.graphics(ps), ...)
        MethodInsnNode sup = find(render, SCREEN, "render");
        assertEquals(INVOKESPECIAL, sup.getOpcode());
        assertEquals("(" + G + "IIF)V", sup.desc);
        MethodInsnNode graphics = find(render, GUI, "graphics");
        assertNotNull(graphics);
        assertEquals("(" + P + ")" + G, graphics.desc);
    }

    @Test
    void containerScreenHooksAreBridgedWithThePoseAsFirstArgument() {
        ClassNode screen = cls("test/MyContainerScreen", ACS);
        for (String[] hook : new String[][] {{"renderBg", "FII"}, {"renderLabels", "II"}, {"renderTooltip", "II"}}) {
            MethodNode m = method(screen, ACC_PROTECTED, hook[0], "(" + P + hook[1] + ")V");
            m.instructions.add(new InsnNode(RETURN));
        }
        apply(screen);
        for (String[] hook : new String[][] {{"renderBg", "FII"}, {"renderLabels", "II"}, {"renderTooltip", "II"}}) {
            MethodNode bridge = declared(screen, hook[0], "(" + G + hook[1] + ")V");
            assertNotNull(bridge, hook[0]);
            List<MethodInsnNode> c = calls(bridge);
            assertEquals(GUI, c.get(0).owner);
            assertEquals("pose", c.get(0).name);
            assertEquals("(" + P + hook[1] + ")V", c.get(1).desc);
            // the remaining arguments are loaded in order after the pose: slots 2.. of the bridge
            int expectSlot = 2;
            boolean afterPose = false;
            for (AbstractInsnNode in : bridge.instructions) {
                if (in == c.get(0)) afterPose = true;
                else if (afterPose && in instanceof VarInsnNode v) {
                    assertEquals(expectSlot, v.var, hook[0]);
                    expectSlot++;
                }
            }
            assertEquals(2 + hook[1].length(), expectSlot, hook[0]);
        }
    }

    /**
     * 1.19.2 AbstractWidget.renderBg(PoseStack, Minecraft, II) is gone in 1.21.1. A super call to it is the empty hook. A virtual this.renderBg(...) in a
     * jar's own button (its subclasses override it to draw a slider's track and knob) cannot stay a plain call: the JVM resolves it in the button's own
     * class and supers, which no longer declare it, before any dispatch. It goes to a helper that calls the receiver's override (or nothing).
     */
    @Test
    void widgetRenderBgSuperCallIsTheEmptyHookAndVirtualCallsKeepDispatch() {
        String aw = "net/minecraft/client/gui/components/AbstractWidget";
        String desc = "(" + P + "Lnet/minecraft/client/Minecraft;II)V";
        ClassNode button = cls("test/JarButton", BUTTON);
        MethodNode render = method(button, ACC_PUBLIC, "drawAll", "(" + P + ")V");
        render.instructions.add(new VarInsnNode(ALOAD, 0));
        render.instructions.add(new VarInsnNode(ALOAD, 1));
        render.instructions.add(new InsnNode(ACONST_NULL));
        render.instructions.add(new InsnNode(ICONST_0));
        render.instructions.add(new InsnNode(ICONST_0));
        render.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, "test/JarButton", "renderBg", desc, false));
        render.instructions.add(new InsnNode(RETURN));
        ClassNode slider = cls("test/JarSlider", "test/JarButton");
        MethodNode override = method(slider, ACC_PROTECTED, "renderBg", desc);
        override.instructions.add(new VarInsnNode(ALOAD, 0));
        override.instructions.add(new VarInsnNode(ALOAD, 1));
        override.instructions.add(new VarInsnNode(ALOAD, 2));
        override.instructions.add(new VarInsnNode(ILOAD, 3));
        override.instructions.add(new VarInsnNode(ILOAD, 4));
        override.instructions.add(new MethodInsnNode(INVOKESPECIAL, aw, "renderBg", desc, false));
        override.instructions.add(new InsnNode(RETURN));
        apply(button, slider);
        MethodInsnNode virtual = null;
        for (MethodInsnNode c : calls(render)) if (c.name.equals("renderBg")) virtual = c;
        assertNotNull(virtual, "the virtual renderBg call goes to the dispatching helper");
        assertEquals(INVOKESTATIC, virtual.getOpcode());
        assertEquals("org/kylebeep/legacyconnector/v1_19_2/migrate/ClientGaps1192", virtual.owner);
        assertEquals("(Lnet/minecraft/client/gui/components/AbstractWidget;" + P + "Lnet/minecraft/client/Minecraft;II)V", virtual.desc);
        boolean superToHook = false;
        for (MethodInsnNode c : calls(override)) {
            assertFalse(c.getOpcode() == INVOKESPECIAL && c.name.equals("renderBg"), "the super call no longer reaches a removed method");
            if (c.getOpcode() == INVOKESTATIC && c.name.equals("renderBg")) superToHook = true;
        }
        assertTrue(superToHook, "the super call is the empty hook");
    }

    @Test
    void widgetRenderButtonIsCalledFromRenderWidgetAndItsSuperCallIsRenamed() {
        ClassNode w = cls("test/MyButton", BUTTON);
        MethodNode rb = method(w, ACC_PUBLIC, "renderButton", "(" + P + "IIF)V");
        rb.instructions.add(new VarInsnNode(ALOAD, 0));
        rb.instructions.add(new VarInsnNode(ALOAD, 1));
        rb.instructions.add(new VarInsnNode(ILOAD, 2));
        rb.instructions.add(new VarInsnNode(ILOAD, 3));
        rb.instructions.add(new VarInsnNode(FLOAD, 4));
        rb.instructions.add(new MethodInsnNode(INVOKESPECIAL, BUTTON, "renderButton", "(" + P + "IIF)V", false));
        rb.instructions.add(new InsnNode(RETURN));
        apply(w);

        MethodNode bridge = declared(w, "renderWidget", "(" + G + "IIF)V");
        assertNotNull(bridge);
        assertNotNull(find(bridge, GUI, "pose"));
        assertEquals("(" + P + "IIF)V", find(bridge, "test/MyButton", "renderButton").desc);
        // no render(GuiGraphics, ...): final in AbstractWidget
        assertNull(declared(w, "render", "(" + G + "IIF)V"));
        // super.renderButton(ps, ...) -> super.renderWidget(Gui1192.graphics(ps), ...)
        MethodInsnNode sup = find(rb, BUTTON, "renderWidget");
        assertNotNull(sup);
        assertEquals(INVOKESPECIAL, sup.getOpcode());
        assertEquals("(" + G + "IIF)V", sup.desc);
        assertNotNull(find(rb, GUI, "graphics"));
        // render(PoseStack, ...) stays answerable for other classes of the jar
        MethodNode render = declared(w, "render", "(" + P + "IIF)V");
        assertNotNull(render);
        assertEquals("renderButton", calls(render).get(calls(render).size() - 1).name);
    }

    @Test
    void widgetRenderOverrideBecomesItsRenderButtonHook() {
        ClassNode w = cls("test/MyWidget", "net/minecraft/client/gui/components/AbstractWidget");
        MethodNode render = renderCallingSuper(w, "net/minecraft/client/gui/components/AbstractWidget");
        apply(w);
        assertEquals("renderButton", render.name);
        assertNull(declared(w, "render", "(" + G + "IIF)V"), "no override of the final render(GuiGraphics, ...)");
        assertNotNull(declared(w, "renderWidget", "(" + G + "IIF)V"));
        // its super.render(ps, ...) went to AbstractWidget.renderButton, the default drawing; 1.21.1's renderWidget is abstract, so the helper draws it
        // (drawDefault, not renderWidget: that one looks for the class's own renderButton first, which is the caller)
        assertNull(find(render, "net/minecraft/client/gui/components/AbstractWidget", "renderWidget"));
        MethodInsnNode sup = find(render, "org/kylebeep/legacyconnector/v1_19_2/migrate/ClientGaps1192", "drawDefault");
        assertNotNull(sup);
        assertEquals("(Ljava/lang/Object;" + G + "IIF)V", sup.desc);
    }

    @Test
    void widgetDeclaringRenderAndRenderButtonKeepsBothBodies() {
        ClassNode w = cls("test/PairWidget", BUTTON);
        MethodNode render = renderCallingSuper(w, BUTTON);
        MethodNode hook = method(w, ACC_PUBLIC, "renderButton", "(" + P + "IIF)V");
        hook.instructions.add(new InsnNode(RETURN));
        apply(w);
        assertEquals("renderButton", render.name);
        assertTrue(hook.name.startsWith("mcc$legacy$renderWidget"));
        // the old render's super.render is now a call of the old renderButton body
        MethodInsnNode inner = find(render, "test/PairWidget", hook.name);
        assertNotNull(inner);
        assertEquals(INVOKEVIRTUAL, inner.getOpcode());
        assertNotNull(declared(w, "renderWidget", "(" + G + "IIF)V"));
    }

    @Test
    void guiComponentDrawingThroughASubclassGoesToTheHelpers() {
        ClassNode screen = cls("test/IconScreen", SCREEN);
        MethodNode m = method(screen, ACC_PUBLIC, "draw", "(" + P + ")V");
        // this.blit(ps, 1, 2, 3, 4, 5, 6) (instance: blit offset of this) and Screen.fill(ps, ...) through the subclass
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        for (int i = 0; i < 6; i++) m.instructions.add(new InsnNode(ICONST_0));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, "test/IconScreen", "blit", "(" + P + "IIIIII)V", false));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        for (int i = 0; i < 5; i++) m.instructions.add(new InsnNode(ICONST_0));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, "test/IconScreen", "fill", "(" + P + "IIIII)V", false));
        m.instructions.add(new FieldInsnNode(GETSTATIC, "test/IconScreen", "GUI_ICONS_LOCATION", "Lnet/minecraft/resources/ResourceLocation;"));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new InsnNode(RETURN));
        apply(screen);

        MethodInsnNode blit = find(m, GUI, "blit");
        assertNotNull(blit);
        assertEquals(INVOKESTATIC, blit.getOpcode());
        assertEquals("(Ljava/lang/Object;" + P + "IIIIII)V", blit.desc);
        MethodInsnNode fill = find(m, GUI, "fill");
        assertNotNull(fill);
        assertEquals("(" + P + "IIIII)V", fill.desc);
        MethodInsnNode icons = find(m, GUI, "guiIconsLocation");
        assertNotNull(icons);
        assertEquals("()Lnet/minecraft/resources/ResourceLocation;", icons.desc);
    }

    @Test
    void aDirectGuiComponentSubclassKeepsItsCallsOnTheStandIn() {
        ClassNode c = cls("test/Hud", MIG + "LegacyGuiComponent");
        MethodNode m = method(c, ACC_PUBLIC, "draw", "(" + P + ")V");
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        for (int i = 0; i < 6; i++) m.instructions.add(new InsnNode(ICONST_0));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, "test/Hud", "blit", "(" + P + "IIIIII)V", false));
        m.instructions.add(new InsnNode(RETURN));
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        assertFalse(h.reachesUnknown("test/Hud"), "the stand-in is a known class");
        Mc1201Migration.apply(c, h, CHAIN);
        assertNotNull(find(m, "test/Hud", "blit"));
    }

    @Test
    void newButtonIsAFactoryAndAButtonSubclassPassesTheDefaultNarration() {
        ClassNode user = cls("test/Buttons", "java/lang/Object");
        MethodNode m = method(user, ACC_STATIC, "make", "(" + COMP + ONPRESS + ")L" + BUTTON + ";");
        m.instructions.add(new TypeInsnNode(NEW, BUTTON));
        m.instructions.add(new InsnNode(DUP));
        for (int i = 0; i < 4; i++) m.instructions.add(new InsnNode(ICONST_0));
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, BUTTON, "<init>", "(IIII" + COMP + ONPRESS + ")V", false));
        m.instructions.add(new InsnNode(ARETURN));

        ClassNode sub = cls("test/MyPlainButton", BUTTON);
        MethodNode init = method(sub, ACC_PUBLIC, "<init>", "(" + COMP + ONPRESS + ")V");
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        for (int i = 0; i < 4; i++) init.instructions.add(new InsnNode(ICONST_0));
        init.instructions.add(new VarInsnNode(ALOAD, 1));
        init.instructions.add(new VarInsnNode(ALOAD, 2));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, BUTTON, "<init>", "(IIII" + COMP + ONPRESS + ")V", false));
        init.instructions.add(new InsnNode(RETURN));
        apply(user, sub);

        MethodInsnNode factory = find(m, MIG + "Gui1192Widgets", "button");
        assertNotNull(factory);
        assertEquals("(IIII" + COMP + ONPRESS + ")L" + BUTTON + ";", factory.desc);
        for (AbstractInsnNode in : m.instructions) assertFalse(in instanceof TypeInsnNode t && t.getOpcode() == NEW, "NEW removed");

        MethodInsnNode sup = find(init, BUTTON, "<init>");
        assertEquals("(IIII" + COMP + ONPRESS + "Lnet/minecraft/client/gui/components/Button$CreateNarration;)V", sup.desc);
        MethodInsnNode narration = find(init, MIG + "Gui1192Widgets", "narration");
        assertNotNull(narration);
        assertEquals("(" + COMP + ")Lnet/minecraft/client/gui/components/Button$CreateNarration;", narration.desc);
    }

    @Test
    void fontDrawAndItemRendererBlitOffsetGoToHelpersTakingTheReceiverFirst() {
        String font = "net/minecraft/client/gui/Font";
        String ir = "net/minecraft/client/renderer/entity/ItemRenderer";
        ClassNode c = cls("test/Overlay", "java/lang/Object");
        MethodNode m = method(c, ACC_PUBLIC, "draw", "(L" + font + ";" + P + "L" + ir + ";)V");
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new VarInsnNode(ALOAD, 2));
        m.instructions.add(new org.objectweb.asm.tree.LdcInsnNode("x"));
        m.instructions.add(new InsnNode(FCONST_0));
        m.instructions.add(new InsnNode(FCONST_0));
        m.instructions.add(new InsnNode(ICONST_0));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, font, "draw", "(" + P + "Ljava/lang/String;FFI)I", false));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new VarInsnNode(ALOAD, 3));
        m.instructions.add(new VarInsnNode(ALOAD, 3));
        m.instructions.add(new FieldInsnNode(GETFIELD, ir, "blitOffset", "F"));
        m.instructions.add(new FieldInsnNode(PUTFIELD, ir, "blitOffset", "F"));
        m.instructions.add(new InsnNode(RETURN));
        apply(c);
        MethodInsnNode draw = find(m, GUI, "draw");
        assertNotNull(draw);
        assertEquals("(L" + font + ";" + P + "Ljava/lang/String;FFI)I", draw.desc);
        assertEquals("(Ljava/lang/Object;)F", find(m, GUI, "getItemBlitOffset").desc);
        assertEquals("(Ljava/lang/Object;F)V", find(m, GUI, "setItemBlitOffset").desc);
        for (AbstractInsnNode in : m.instructions) assertFalse(in instanceof FieldInsnNode, "field access left");
    }

    @Test
    void tooltipComponentRenderImageGetsThePoseTheItemRendererAndAZeroOffset() {
        String itf = "net/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent";
        String oldDesc = "(Lnet/minecraft/client/gui/Font;II" + P + "Lnet/minecraft/client/renderer/entity/ItemRenderer;I)V";
        ClassNode c = cls("test/ClientIconTooltip", "java/lang/Object");
        c.interfaces.add(itf);
        method(c, ACC_PUBLIC, "renderImage", oldDesc).instructions.add(new InsnNode(RETURN));
        apply(c);
        MethodNode bridge = declared(c, "renderImage", "(Lnet/minecraft/client/gui/Font;II" + G + ")V");
        assertNotNull(bridge);
        List<String> names = new ArrayList<>();
        for (MethodInsnNode call : calls(bridge)) names.add(call.owner + "." + call.name);
        assertEquals(List.of(GUI + ".pose", MIG + "Render1192.itemRenderer", MIG + "Render1192.zero", "test/ClientIconTooltip.renderImage"), names);
    }

    @Test
    void forgeEventPoseStackComesFromTheEventGraphics() {
        String ev = "net/neoforged/neoforge/client/event/RenderGuiLayerEvent$Post";
        ClassNode c = cls("test/Handler", "java/lang/Object");
        MethodNode m = method(c, ACC_PUBLIC, "on", "(L" + ev + ";)V");
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, ev, "getPoseStack", "()" + P, false));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new InsnNode(RETURN));
        apply(c);
        MethodInsnNode pose = find(m, GUI, "guiLayerPose");
        assertNotNull(pose);
        assertEquals("(Lnet/neoforged/neoforge/client/event/RenderGuiLayerEvent;)" + P, pose.desc);
    }

    @Test
    void theOneNineteenChainHasTheClientClassRenames() {
        assertEquals(MIG + "LegacyGuiComponent", CHAIN.classes.get("net/minecraft/client/gui/GuiComponent"));
        assertEquals("net/minecraft/world/item/ItemDisplayContext", CHAIN.classes.get("net/minecraft/client/renderer/block/model/ItemTransforms$TransformType"));
        assertEquals("net/minecraft/client/gui/components/Renderable", CHAIN.classes.get("net/minecraft/client/gui/components/Widget"));
        // and the 1.20.1 chain does not
        assertNull(Mc1201Tables.loadChain(ForwardStage.chainFrom("1.20.1")).classes.get("net/minecraft/client/gui/GuiComponent"));
    }
}
