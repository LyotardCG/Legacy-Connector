package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Mixins of Forge 1.16 render methods that 1.21.1 renamed, reshaped or dropped, as a Forge 1.16.5 mod writes them (Mojang 1.16.5 names after the jar's
 * SRG ids are renamed), run through the whole proof with the 1.16.5 chain: none is dropped.
 * <ul>
 *   <li>Forge 36's own {@code ParticleManager.renderParticles(..., ClippingHelper)} is 1.20.1's {@code ParticleEngine.render} (1.16.5 {@code mc-members.tsv}),
 *       then 1.21.1's (its M row);</li>
 *   <li>{@code InventoryScreen.renderEntityInInventory(x, y, scale, mouseX, mouseY, entity)} is 1.21.1's {@code renderEntityInInventoryFollowsMouse}
 *       (M row with {@code name=}, the old arguments rebuilt by helpers taking several new ones);</li>
 *   <li>{@code Item.getItemStackTileEntityRenderer()} is put back by the layer (E row);</li>
 *   <li>{@code GlStateManager._drawArrays}, which every buffer draw of 1.16 ended in, is 1.21.1's {@code _drawElements} (a removed method followed
 *       through an M row with {@code name=});</li>
 *   <li>{@code ItemRenderer.renderGuiItem(stack, x, y)} and {@code tryRenderGuiItem(entity, stack, x, y)} moved to {@code GuiGraphics} (C rows: the
 *       injectors go to a split-off copy, the mixin's other injectors stay on the item renderer);</li>
 *   <li>{@code ClientWorld.onEntityRemoved} is {@code ClientLevel$EntityCallbacks.onTrackingEnd} (C row, the whole mixin moves);</li>
 *   <li>{@code BlockModel.bake(bakery, owner, sprites, state, location, guiLight)} is 1.21.1's {@code bake(baker, owner, sprites, state, guiLight)};</li>
 *   <li>a point at the trident model's 1.16 {@code renderToBuffer} names 1.21.1's white default overload (A row);</li>
 *   <li>shadows of 1.16 fields 1.21.1 changed that the mixin only reads ({@code BoatRenderer.model}, {@code ModelPart.children}) go to the read helper.</li>
 * </ul>
 */
class Mixin1165RenderTargetsTest implements Opcodes {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String ENTITY = "Lnet/minecraft/world/entity/LivingEntity;";
    private static final String PARTICLES_1165 = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;"
            + "Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V";

    private static ClassNode mixin(String name, String target) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    private static MethodNode handler(ClassNode n, int access, String name, String desc, String selector, String at, String atTarget) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        m.instructions.add(new InsnNode(RETURN));
        int locals = (access & ACC_STATIC) != 0 ? 0 : 1;
        for (Type t : Type.getArgumentTypes(desc)) locals += t.getSize();
        m.maxLocals = locals;
        m.maxStack = 1;
        AnnotationNode a = new AnnotationNode(INJECT);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector))));
        AnnotationNode point = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        point.values = new ArrayList<>(List.of("value", at));
        if (atTarget != null) {
            point.values.add("target");
            point.values.add(atTarget);
        }
        a.values.add("at");
        a.values.add(new ArrayList<Object>(List.of(point)));
        if (selector.startsWith("getItemStack")) {
            a.values.add("cancellable");
            a.values.add(Boolean.TRUE);
        }
        m.invisibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        return m;
    }

    private static Mixin1201.Stats run(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.16.5"), st);
        return st;
    }

    @SuppressWarnings("unchecked")
    private static String selector(MethodNode m) {
        for (AnnotationNode a : m.invisibleAnnotations) {
            if (!a.desc.equals(INJECT)) continue;
            return (String) ((List<Object>) a.values.get(a.values.indexOf("method") + 1)).get(0);
        }
        return null;
    }

    private static MethodNode find(ClassNode n, String name) {
        for (MethodNode m : n.methods) if (m.name.equals(name)) return m;
        return null;
    }

    private static long calls(MethodNode m, String name) {
        long c = 0;
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode mi && mi.name.equals(name)) c++;
        return c;
    }

    @Test
    void forgesRenderParticlesIsTheRenderOf121() {
        ClassNode n = mixin("m/ParticlesMixin", "net/minecraft/client/particle/ParticleEngine");
        String desc = PARTICLES_1165.substring(0, PARTICLES_1165.length() - 2) + CI + ")V";
        handler(n, ACC_PRIVATE, "onRender", desc, "renderParticles" + PARTICLES_1165, "INVOKE", "Ljava/util/Map;keySet()Ljava/util/Set;");
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, "the inject stays");
        assertEquals(0, st.repair.atDropped, "the point stays");
        MethodNode w = find(n, "onRender$mcc1201");
        assertNotNull(w, "a 1.21.1-shaped wrapper");
        assertEquals("render(Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;"
                + "Ljava/util/function/Predicate;)V", selector(w));
    }

    /** Both handlers of the old method follow it to the same new one, whether they read the old arguments or not (begin and end stay paired). */
    @Test
    void renderEntityInInventoryIsFollowsMouseWithTheOldArguments() {
        ClassNode n = mixin("m/InventoryMixin", "net/minecraft/client/gui/screens/inventory/InventoryScreen");
        String old = "(IIIFF" + ENTITY + CI + ")V";
        handler(n, ACC_PRIVATE | ACC_STATIC, "pre", old, "renderEntityInInventory", "HEAD", null);
        handler(n, ACC_PRIVATE | ACC_STATIC, "post", old, "renderEntityInInventory", "RETURN", null);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, "both injects stay");
        for (String h : new String[] {"pre", "post"}) {
            MethodNode w = find(n, h + "$mcc1201");
            assertNotNull(w, h + ": a 1.21.1-shaped wrapper");
            assertEquals("(Lnet/minecraft/client/gui/GuiGraphics;IIIIIFFF" + ENTITY + CI + ")V", w.desc);
            assertEquals("renderEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphics;IIIIIFFF" + ENTITY + ")V", selector(w));
            assertEquals(1, calls(w, "centre"));
            assertEquals(1, calls(w, "feet"));
            assertEquals(2, calls(w, "towards"));
            for (AbstractInsnNode i : w.instructions)
                if (i instanceof MethodInsnNode mi && mi.name.equals("feet")) assertEquals("(IIIF" + ENTITY + ")I", mi.desc);
        }
    }

    /** Forge's variant with the angles (1.19.2 name and arguments, 1.20.1 name with the graphics first): begin and end follow it, the angles stay the angles. */
    @Test
    void renderEntityInInventoryByAngleKeepsTheOldArguments() {
        String graphics = "Lnet/minecraft/client/gui/GuiGraphics;", raw = "(IIIFF" + ENTITY, angle = "(" + graphics + "IIIFF" + ENTITY;
        for (String[] c : new String[][] {{"renderEntityInInventoryRaw", raw}, {"renderEntityInInventoryFollowsAngle", angle}}) {
            ClassNode n = mixin("m/InventoryMixin", "net/minecraft/client/gui/screens/inventory/InventoryScreen");
            handler(n, ACC_PRIVATE | ACC_STATIC, "pre", c[1] + CI + ")V", c[0] + c[1] + ")V", "HEAD", null);
            handler(n, ACC_PRIVATE | ACC_STATIC, "post", c[1] + CI + ")V", c[0] + c[1] + ")V", "TAIL", null);
            Mixin1201.Stats st = run(n);
            assertEquals(0, st.repair.dropped, c[0] + ": both injects stay");
            for (String h : new String[] {"pre", "post"}) {
                MethodNode w = find(n, h + "$mcc1201");
                assertNotNull(w, c[0] + " " + h + ": a 1.21.1-shaped wrapper");
                assertEquals("renderEntityInInventoryFollowsAngle(" + graphics + "IIIIIFFF" + ENTITY + ")V", selector(w));
                assertEquals(1, calls(w, "centre"));
                assertEquals(1, calls(w, "feet"));
                assertEquals(0, calls(w, "towards"));
                List<Integer> floats = new ArrayList<>();
                for (AbstractInsnNode i : w.instructions)
                    if (i instanceof org.objectweb.asm.tree.VarInsnNode v && v.getOpcode() == FLOAD) floats.add(v.var);
                assertEquals(List.of(6, 7, 8), floats, "the y offset for the feet, then both angles");
            }
        }
    }

    @Test
    void itemGetItemStackTileEntityRendererIsPutBack() {
        ClassNode n = mixin("m/ItemMixin", "net/minecraft/world/item/Item");
        handler(n, ACC_PUBLIC, "renderer", "(" + CIR + ")V", "getItemStackTileEntityRenderer", "HEAD", null);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, "the inject stays");
    }

    @Test
    void drawArraysIsDrawElements() {
        ClassNode n = mixin("m/GlMixin", "com/mojang/blaze3d/platform/GlStateManager");
        handler(n, ACC_PRIVATE | ACC_STATIC, "afterDraw", "(III" + CI + ")V", "_drawArrays", "RETURN", null);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, "the inject stays");
        MethodNode w = find(n, "afterDraw$mcc1201");
        assertNotNull(w, "a 1.21.1-shaped wrapper");
        assertEquals("(IIIJ" + CI + ")V", w.desc);
        assertEquals("_drawElements(IIIJ)V", selector(w));
        assertEquals(1, calls(w, "zeroInt"));
    }

    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String GRAPHICS = "net/minecraft/client/gui/GuiGraphics";

    @SuppressWarnings("unchecked")
    private static List<String> targetsOf(ClassNode n) {
        List<String> out = new ArrayList<>();
        for (AnnotationNode a : n.invisibleAnnotations) {
            if (!a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) continue;
            for (Object o : (List<Object>) a.values.get(a.values.indexOf("value") + 1)) out.add(((Type) o).getInternalName());
        }
        return out;
    }

    /** The GUI item hooks move to GuiGraphics in a copy; the render hook stays on the item renderer. */
    @Test
    void guiItemHooksMoveToGuiGraphics() {
        ClassNode n = mixin("m/ItemRendererMixin", "net/minecraft/client/renderer/entity/ItemRenderer");
        MethodNode pre = handler(n, ACC_PRIVATE, "guiPre", "(" + STACK + "II" + CI + ")V", "renderGuiItem(" + STACK + "II)V", "HEAD", null);
        // javac's debug table types "this" as the mixin class; the copy must name itself there (Mixin checks it against the new target's hierarchy)
        org.objectweb.asm.tree.LabelNode start = new org.objectweb.asm.tree.LabelNode(), end = new org.objectweb.asm.tree.LabelNode();
        pre.instructions.insert(start);
        pre.instructions.add(end);
        pre.localVariables = new ArrayList<>(List.of(new org.objectweb.asm.tree.LocalVariableNode("this", "Lm/ItemRendererMixin;", null, start, end, 0)));
        // a class constant and a cast of the mixin's own type (Foo.class, (Foo) (Object) this) name the copy too
        org.objectweb.asm.tree.InsnList own = new org.objectweb.asm.tree.InsnList();
        own.add(new org.objectweb.asm.tree.LdcInsnNode(org.objectweb.asm.Type.getObjectType("m/ItemRendererMixin")));
        own.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.POP));
        own.add(new org.objectweb.asm.tree.VarInsnNode(org.objectweb.asm.Opcodes.ALOAD, 0));
        own.add(new org.objectweb.asm.tree.TypeInsnNode(org.objectweb.asm.Opcodes.CHECKCAST, "m/ItemRendererMixin"));
        own.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.POP));
        pre.instructions.insert(start, own);
        handler(n, ACC_PRIVATE, "guiPost", "(" + STACK + "II" + CI + ")V", "renderGuiItem(" + STACK + "II)V", "RETURN", null);
        handler(n, ACC_PRIVATE, "tryPre", "(" + ENTITY + STACK + "II" + CI + ")V", "tryRenderGuiItem", "HEAD", null);
        handler(n, ACC_PRIVATE, "tryPost", "(" + ENTITY + STACK + "II" + CI + ")V", "tryRenderGuiItem", "RETURN", null);
        handler(n, ACC_PRIVATE, "stays", "(" + STACK + "Lnet/minecraft/world/level/Level;" + ENTITY + "I" + CIR + ")V", "getModel", "RETURN", null);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, "no inject dropped");
        assertTrue(st.dropped.isEmpty(), "nothing left out: " + st.dropped);
        assertEquals(1, st.addedNodes.size(), "one split-off copy");
        ClassNode copy = st.addedNodes.get(0);
        assertEquals(List.of(GRAPHICS), targetsOf(copy));
        assertEquals("renderFakeItem(" + STACK + "II)V", selector(find(copy, "guiPre")));
        assertEquals("L" + copy.name + ";", find(copy, "guiPre").localVariables.get(0).desc, "the copy's debug table names the copy");
        boolean ldc = false, cast = false;
        for (org.objectweb.asm.tree.AbstractInsnNode in : find(copy, "guiPre").instructions) {
            if (in instanceof org.objectweb.asm.tree.LdcInsnNode l && l.cst instanceof org.objectweb.asm.Type t) {
                assertEquals(copy.name, t.getInternalName(), "the class constant names the copy");
                ldc = true;
            }
            if (in instanceof org.objectweb.asm.tree.TypeInsnNode ti && ti.getOpcode() == org.objectweb.asm.Opcodes.CHECKCAST) {
                assertEquals(copy.name, ti.desc, "the cast names the copy");
                cast = true;
            }
        }
        assertTrue(ldc && cast, "the copy kept the class constant and the cast");
        assertEquals("renderFakeItem(" + STACK + "II)V", selector(find(copy, "guiPost")));
        for (String h : new String[] {"tryPre", "tryPost"}) {
            MethodNode w = find(copy, h + "$mcc1201");
            assertNotNull(w, h + ": a wrapper for GuiGraphics.renderItem");
            assertEquals("renderItem(" + ENTITY + "Lnet/minecraft/world/level/Level;" + STACK + "IIII)V", selector(w));
        }
        assertNotNull(find(n, "stays"), "the render hook stays");
        assertEquals(List.of("net/minecraft/client/renderer/entity/ItemRenderer"), targetsOf(n));
    }

    @Test
    void onEntityRemovedIsOnTrackingEnd() {
        ClassNode n = mixin("m/RemovalMixin", "net/minecraft/client/multiplayer/ClientLevel");
        handler(n, ACC_PRIVATE, "removed", "(Lnet/minecraft/world/entity/Entity;" + CI + ")V", "onEntityRemoved", "HEAD", null);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, "the inject stays");
        assertTrue(st.dropped.isEmpty(), "nothing left out: " + st.dropped);
        assertEquals(List.of("net/minecraft/client/multiplayer/ClientLevel$EntityCallbacks"), targetsOf(n));
        assertEquals("onTrackingEnd(Lnet/minecraft/world/entity/Entity;)V", selector(find(n, "removed")));
    }

    @Test
    void blockModelBakeTakesTheBakersBakery() {
        ClassNode n = mixin("m/BlockModelMixin", "net/minecraft/client/renderer/block/model/BlockModel");
        String old = "(Lnet/minecraft/client/resources/model/ModelBakery;Lnet/minecraft/client/renderer/block/model/BlockModel;Ljava/util/function/Function;"
                + "Lnet/minecraft/client/resources/model/ModelState;Lnet/minecraft/resources/ResourceLocation;Z)Lnet/minecraft/client/resources/model/BakedModel;";
        handler(n, ACC_PRIVATE, "baked", old.substring(0, old.indexOf(')')) + CIR + ")V", "bake" + old, "RETURN", null);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, "the inject stays");
        MethodNode w = find(n, "baked$mcc1201");
        assertNotNull(w, "a 1.21.1-shaped wrapper");
        assertEquals("bake(Lnet/minecraft/client/resources/model/ModelBaker;Lnet/minecraft/client/renderer/block/model/BlockModel;Ljava/util/function/Function;"
                + "Lnet/minecraft/client/resources/model/ModelState;Z)Lnet/minecraft/client/resources/model/BakedModel;", selector(w));
        assertEquals(1, calls(w, "bakeryOf"));
        assertEquals(1, calls(w, "modelNameOf"));
    }

    @Test
    void tridentDrawPointIsTheWhiteOverload() {
        ClassNode n = mixin("m/TridentMixin", "net/minecraft/client/renderer/entity/ThrownTridentRenderer");
        String render = "(Lnet/minecraft/world/entity/projectile/ThrownTrident;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";
        handler(n, ACC_PUBLIC, "pre", render.substring(0, render.length() - 2) + CI + ")V", "render" + render, "INVOKE",
                "Lnet/minecraft/client/model/TridentModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V");
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, "the inject stays");
        assertEquals(0, st.repair.atDropped, "the point stays");
        assertTrue(n.methods.stream().anyMatch(m -> atTargets(m).contains(
                "Lnet/minecraft/client/model/TridentModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V")),
                "the point names 1.21.1's renderToBuffer(pose, buffer, light, overlay)");
    }

    @SuppressWarnings("unchecked")
    private static List<String> atTargets(MethodNode m) {
        List<String> out = new ArrayList<>();
        if (m.invisibleAnnotations == null) return out;
        for (AnnotationNode a : m.invisibleAnnotations) {
            if (a.values == null || !a.values.contains("at")) continue;
            for (Object o : (List<Object>) a.values.get(a.values.indexOf("at") + 1)) {
                AnnotationNode at = (AnnotationNode) o;
                int i = at.values.indexOf("target");
                if (i >= 0) out.add((String) at.values.get(i + 1));
            }
        }
        return out;
    }

    private static FieldNode shadowField(ClassNode n, String name, String desc) {
        FieldNode f = new FieldNode(ACC_PRIVATE, name, desc, null, null);
        f.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.fields.add(f);
        return f;
    }

    /** A plain method reading the shadow: it reads through the helper instead of answering a default. */
    private static MethodNode reader(ClassNode n, String field, String desc) {
        MethodNode m = new MethodNode(ACC_PUBLIC, "read", "()Ljava/lang/Object;", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new FieldInsnNode(GETFIELD, n.name, field, desc));
        m.instructions.add(new InsnNode(ARETURN));
        m.maxLocals = 1;
        m.maxStack = 1;
        n.methods.add(m);
        return m;
    }

    @Test
    void readOnlyShadowsOfChangedFieldsGoToTheReadHelper() {
        String[][] cases = {
                {"net/minecraft/client/renderer/entity/BoatRenderer", "model", "Lnet/minecraft/client/model/BoatModel;", "model"},
                {"net/minecraft/client/model/geom/ModelPart", "children", "Lit/unimi/dsi/fastutil/objects/ObjectList;", "children"}};
        for (String[] c : cases) {
            ClassNode n = mixin("m/Shadow" + c[1], c[0]);
            shadowField(n, c[1], c[2]);
            MethodNode r = reader(n, c[1], c[2]);
            Mixin1201.Stats st = run(n);
            assertTrue(st.dropped.isEmpty(), c[0] + ": nothing left out: " + st.dropped);
            assertEquals(1, calls(r, c[3]), c[0] + ": the read goes through the helper");
            assertTrue(n.fields.stream().noneMatch(f -> f.name.equals(c[1])), c[0] + ": the shadow is gone");
            String summary = st.droppedSummary();
            assertTrue(summary.startsWith("0 mixin injection(s) dropped; 0 member(s) neutralised; 1 shadow(s) rerouted through helpers\n"), summary);
            assertTrue(summary.contains("\nrerouted ") && !summary.contains("\nneutralised "), "a rerouted shadow is no neutralised member: " + summary);
        }
    }
}
