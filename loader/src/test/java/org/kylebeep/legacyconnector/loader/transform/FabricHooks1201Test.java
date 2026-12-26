package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.CallShape1201;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.TargetRemap;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/** Hooks of the 1.20.1 HUD, model draws and entity data, as Fabric mods write them. */
class FabricHooks1201Test {
    private static final String GUI = "net/minecraft/client/gui/Gui";
    private static final String GRAPHICS = "Lnet/minecraft/client/gui/GuiGraphics;";
    private static final String TRACKER = "Lnet/minecraft/client/DeltaTracker;";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String POSE = "Lcom/mojang/blaze3d/vertex/PoseStack;";
    private static final String CONSUMER = "Lcom/mojang/blaze3d/vertex/VertexConsumer;";
    private static final String MODEL = "net/minecraft/client/model/EntityModel";
    private static final String OLD_DRAW = "(" + POSE + CONSUMER + "IIFFFF)V";
    private static final String BUILDER = "Lnet/minecraft/network/syncher/SynchedEntityData$Builder;";

    private static ClassNode mixin(String target) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "m/TestMixin";
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    private static AnnotationNode injector(MethodNode m, String type, String selector, String kind, String target) {
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", kind, "target", target));
        AnnotationNode a = new AnnotationNode(type);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", new ArrayList<Object>(List.of(at))));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        return a;
    }

    private static MethodNode handler(ClassNode n, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "hook", desc, null, null);
        Type r = Type.getReturnType(desc);
        if (r.getSort() != Type.VOID) m.instructions.add(new InsnNode(r.getSort() >= Type.ARRAY ? Opcodes.ACONST_NULL : Opcodes.ICONST_1));
        m.instructions.add(new InsnNode(r.getOpcode(Opcodes.IRETURN)));
        m.maxStack = 1;
        m.maxLocals = 20;
        n.methods.add(m);
        return m;
    }

    private static Mixin1201.Stats run(ClassNode n, String source) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        st.source = source;
        st.repair.source = source;
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        return st;
    }

    private static MethodNode verified(ClassNode n, String name) throws Exception {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        n.accept(w);
        ClassNode read = new ClassNode();
        new ClassReader(w.toByteArray()).accept(read, 0);
        MethodNode found = null;
        for (MethodNode m : read.methods) {
            new Analyzer<>(new BasicVerifier()).analyze(read.name, m);
            if (m.name.equals(name)) found = m;
        }
        return found;
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (var in : m.instructions) if (in instanceof MethodInsnNode mi) out.add(mi.name);
        return out;
    }

    /** The pumpkin overlay's helmet test is in the camera overlay layer; the hook gets its partial tick there. */
    @Test
    void aHookInTheHudBodyMovesToTheLayerThatMakesTheCall() throws Exception {
        String armor = "Lnet/minecraft/world/entity/player/Inventory;getArmor(I)Lnet/minecraft/world/item/ItemStack;";
        ClassNode n = mixin(GUI);
        AnnotationNode a = injector(handler(n, "(" + GRAPHICS + "F" + CI + ")V"), INJECT, "render(" + GRAPHICS + "F)V", "INVOKE", armor);
        Mixin1201.Stats st = run(n, "fabric-1.20.1");
        assertEquals(List.of("renderCameraOverlays(" + GRAPHICS + TRACKER + ")V"), a.values.get(1));
        assertEquals(0, st.repair.dropped);
        MethodNode wrapper = verified(n, "hook$mcc1201");
        assertNotNull(wrapper);
        assertEquals("(" + GRAPHICS + TRACKER + CI + ")V", wrapper.desc);
    }

    /** A condition of the experience bar takes the call's operands alone: it names the layer's method as 1.21.1 declares it. */
    @Test
    void aConditionInTheHudBodyMovesWithItsCall() {
        ClassNode n = mixin(GUI);
        AnnotationNode a = injector(handler(n, "(L" + GUI + ";" + GRAPHICS + "I)Z"), "Lcom/llamalad7/mixinextras/injector/v2/WrapWithCondition;",
                "render(" + GRAPHICS + "F)V", "INVOKE", "L" + GUI + ";renderExperienceBar(" + GRAPHICS + "I)V");
        Mixin1201.Stats st = run(n, "fabric-1.20.1");
        assertEquals(List.of("maybeRenderExperienceBar(" + GRAPHICS + TRACKER + ")V"), a.values.get(1));
        assertEquals(0, st.repair.dropped);
    }

    /** Forge 1.20.1 ran ForgeGui.render: the same hook of a Forge jar never ran and does not start to. */
    @Test
    void aForgeJarsHookOfTheHudBodyStaysOff() {
        String armor = "Lnet/minecraft/world/entity/player/Inventory;getArmor(I)Lnet/minecraft/world/item/ItemStack;";
        ClassNode n = mixin(GUI);
        AnnotationNode a = injector(handler(n, "(" + GRAPHICS + "F" + CI + ")V"), INJECT, "render(" + GRAPHICS + "F)V", "INVOKE", armor);
        run(n, "1.20.1");
        assertFalse(a.values.get(1).toString().contains("renderCameraOverlays"));
    }

    @Test
    void theHeartHookGetsTheTextureRowOfHardcore() throws Exception {
        String heart = "Lnet/minecraft/client/gui/Gui$HeartType;";
        ClassNode n = mixin(GUI);
        AnnotationNode a = injector(handler(n, "(" + GRAPHICS + heart + "IIIZZ" + CI + ")V"), INJECT, "renderHeart(" + GRAPHICS + heart + "IIIZZ)V", "HEAD", "x");
        run(n, "fabric-1.20.1");
        assertEquals(List.of("renderHeart(" + GRAPHICS + heart + "IIZZZ)V"), a.values.get(1));
        assertEquals(List.of("heartRow", "hook"), calls(verified(n, "hook$mcc1201")));
    }

    /** A @ModifyArgs of a model's draw that also takes the renderer's own arguments: the colours it sets reach the packed colour. */
    @Test
    void modifiedColourArgumentsGoBackIntoThePackedColour() throws Exception {
        String args = "Lorg/spongepowered/asm/mixin/injection/invoke/arg/Args;";
        ClassNode n = mixin("net/minecraft/client/renderer/entity/LivingEntityRenderer");
        MethodNode h = handler(n, "(" + args + "Lnet/minecraft/world/entity/LivingEntity;FF)V");
        AnnotationNode a = injector(h, "Lorg/spongepowered/asm/mixin/injection/ModifyArgs;", "render", "INVOKE", "L" + MODEL + ";renderToBuffer" + OLD_DRAW);
        assertTrue(CallShape1201.wrap(n, h, a, MODEL, OLD_DRAW, TargetRemap.callShape(MODEL, "renderToBuffer", OLD_DRAW)));
        MethodNode w = verified(n, "hook$mcc1201args");
        assertEquals(h.desc, w.desc);
        List<String> made = calls(w);
        for (String c : List.of("colorRed", "colorAlpha", "withRed", "withGreen", "withBlue", "withAlpha", "set")) assertTrue(made.contains(c), c);
        assertTrue(made.indexOf("hook") < made.indexOf("withRed"));
    }

    @Test
    void aConditionOfAModelDrawMayTakeTheRenderersArguments() throws Exception {
        ClassNode n = mixin("net/minecraft/client/renderer/entity/LivingEntityRenderer");
        MethodNode h = handler(n, "(L" + MODEL + ";" + POSE + CONSUMER + "IIFFFFLnet/minecraft/world/entity/LivingEntity;FF)Z");
        AnnotationNode a = injector(h, "Lcom/llamalad7/mixinextras/injector/v2/WrapWithCondition;", "render", "INVOKE", "L" + MODEL + ";renderToBuffer" + OLD_DRAW);
        assertTrue(CallShape1201.wrap(n, h, a, MODEL, OLD_DRAW, TargetRemap.callShape(MODEL, "renderToBuffer", OLD_DRAW)));
        assertEquals("(L" + MODEL + ";" + POSE + CONSUMER + "IIILnet/minecraft/world/entity/LivingEntity;FF)Z", verified(n, "hook$mcc1201call").desc);
    }

    @Test
    void aWrappedSkinTextureAnswersASkin() throws Exception {
        String player = "net/minecraft/client/player/AbstractClientPlayer", texture = "Lnet/minecraft/resources/ResourceLocation;";
        ClassNode n = mixin("net/minecraft/client/renderer/entity/player/PlayerRenderer");
        MethodNode h = handler(n, "(L" + player + ";Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;)" + texture);
        AnnotationNode a = injector(h, "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;", "renderHand", "INVOKE", "L" + player + ";getSkinTextureLocation()" + texture);
        assertTrue(CallShape1201.wrap(n, h, a, player, "()" + texture, TargetRemap.callShape(player, "getSkinTextureLocation", "()" + texture)));
        MethodNode w = verified(n, "hook$mcc1201call");
        assertEquals("Lnet/minecraft/client/resources/PlayerSkin;", Type.getReturnType(w.desc).getDescriptor());
        assertEquals(List.of("skinTexture", "hook", "skinWith"), calls(w));
    }

    /** An overwritten defineSynchedData whose 1.21.1 shape the class already has: it runs after the wolf's own, which defines the variant as well. */
    @Test
    void anOverwrittenDefineSynchedDataRunsAfterTheTargets() throws Exception {
        String wolf = "net/minecraft/world/entity/animal/Wolf", tamable = "net/minecraft/world/entity/TamableAnimal", data = "net/minecraft/network/syncher/SynchedEntityData";
        ClassNode n = mixin(wolf);
        n.superName = tamable;
        MethodNode old = new MethodNode(Opcodes.ACC_PUBLIC, "defineSynchedData", "()V", null, null);
        old.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Overwrite;")));
        old.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        old.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, tamable, "defineSynchedData", "()V", false));
        for (int i = 0; i < 3; i++) old.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        old.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, data, "define", "(Lnet/minecraft/network/syncher/EntityDataAccessor;Ljava/lang/Object;)V", false));
        old.instructions.add(new InsnNode(Opcodes.RETURN));
        old.maxStack = 3;
        old.maxLocals = 1;
        MethodNode bridge = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_SYNTHETIC, "defineSynchedData", "(" + BUILDER + ")V", null, null);
        bridge.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        bridge.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, n.name, "defineSynchedData", "()V", false));
        bridge.instructions.add(new InsnNode(Opcodes.RETURN));
        bridge.maxStack = 1;
        bridge.maxLocals = 2;
        n.methods.add(old);
        n.methods.add(bridge);
        Mixin1201.Stats st = run(n, "fabric-1.20.1");
        assertEquals(0, st.repair.dropped);
        assertTrue(n.methods.stream().noneMatch(m -> m.name.equals("defineSynchedData")), "nothing takes the place of the target's method");
        MethodNode after = verified(n, "defineSynchedData$mcc1201after");
        assertEquals("(" + BUILDER + CI + ")V", after.desc);
        assertEquals(List.of(old.name), calls(after));
        assertEquals(List.of("defineOver"), calls(old));
    }
}
