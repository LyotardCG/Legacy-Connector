package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Mixin targets of 1.16.5 to 1.20.1 mods that 1.21.1 dropped or reshaped and that have a place with the same meaning: the injection goes there. */
class RemovedHooks1165Test implements Opcodes {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";

    private static ClassNode mixin(String target) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "m/HookMixin";
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    private static MethodNode hook(ClassNode n, String desc, String annotation, String selector, String at, String target) {
        MethodNode m = new MethodNode(ACC_PRIVATE, "hook", desc, null, null);
        Type ret = Type.getReturnType(desc);
        if (ret.getSort() == Type.VOID) {
            m.instructions.add(new InsnNode(RETURN));
        } else {
            m.instructions.add(new InsnNode(ret.getSort() == Type.INT || ret.getSort() == Type.BOOLEAN ? ICONST_0 : ACONST_NULL));
            m.instructions.add(new InsnNode(ret.getOpcode(IRETURN)));
        }
        m.maxStack = 1;
        m.maxLocals = 8;
        AnnotationNode a = new AnnotationNode(annotation);
        AnnotationNode point = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        point.values = new ArrayList<>(target == null ? List.of("value", at) : List.of("value", at, "target", target));
        boolean many = annotation.equals(INJECT);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", many ? new ArrayList<Object>(List.of(point)) : point));
        if (many) a.values.addAll(List.of("cancellable", true));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        return m;
    }

    private static Mixin1201.Stats run(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        return st;
    }

    /** The handler that carries the injector after the translation. */
    private static MethodNode carrier(ClassNode n) {
        for (MethodNode m : n.methods) if (m.visibleAnnotations != null && !m.visibleAnnotations.isEmpty()) return m;
        return null;
    }

    private static Object value(AnnotationNode a, String key) {
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) out.add(c.name);
        return out;
    }

    @Test
    void theSpectatorMenusScrollTakesWholeSteps() {
        for (String selector : List.of("onMouseScrolled(D)V", "onMouseScrolled")) {
            ClassNode n = mixin("net/minecraft/client/gui/components/spectator/SpectatorGui");
            hook(n, "(D" + CI + ")V", INJECT, selector, "HEAD", null);
            run(n);
            MethodNode w = carrier(n);
            assertEquals("(I" + CI + ")V", w.desc);
            assertEquals(List.of("onMouseScrolled(I)V"), value(w.visibleAnnotations.get(0), "method"));
            assertEquals(List.of("intToDouble", "hook"), calls(w));
        }
    }

    @Test
    void theFluidPushOfOneTagIsTheOneOfEveryFluidType() {
        String flow = "Lnet/minecraft/world/level/material/FluidState;getFlow(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/Vec3;";
        for (String tag : List.of("Lorg/kylebeep/legacyconnector/v1_17_1/migrate/Tag1171;", "Lnet/minecraft/tags/TagKey;")) {
            ClassNode n = mixin("net/minecraft/world/entity/Entity");
            MethodNode m = hook(n, "(Lnet/minecraft/world/level/material/FluidState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/Vec3;",
                    "Lorg/spongepowered/asm/mixin/injection/Redirect;", "updateFluidHeightAndDoFluidPushing(" + tag + "D)Z", "INVOKE", flow);
            run(n);
            AnnotationNode a = m.visibleAnnotations.get(0);
            assertEquals(List.of("updateFluidHeightAndDoFluidPushing()V"), value(a, "method"));
            assertEquals(flow, value((AnnotationNode) value(a, "at"), "target"));
        }
    }

    @Test
    void aDiscPutIntoTheJukeboxIsItsItemBeingSet() {
        String stack = "Lnet/minecraft/world/item/ItemStack;";
        ClassNode n = mixin("net/minecraft/world/level/block/entity/JukeboxBlockEntity");
        hook(n, "(" + stack + CI + ")V", INJECT, "setRecordWithoutPlaying(" + stack + ")V", "HEAD", null);
        run(n);
        assertEquals(List.of("setTheItem(" + stack + ")V"), value(carrier(n).visibleAnnotations.get(0), "method"));
    }

    @Test
    void methodsTheLayerPutsBackKeepTheirHooks() {
        ClassNode n = mixin("net/minecraft/world/item/ItemStack");
        MethodNode m = hook(n, "(Lnet/minecraft/nbt/CompoundTag;" + CI + ")V", INJECT, "setTag(Lnet/minecraft/nbt/CompoundTag;)V", "TAIL", null);
        run(n);
        assertEquals(List.of("setTag(Lnet/minecraft/nbt/CompoundTag;)V"), value(m.visibleAnnotations.get(0), "method"));
        n = mixin("net/minecraft/server/level/ServerChunkCache");
        m = hook(n, "(Lnet/minecraft/core/BlockPos;" + CIR + ")V", INJECT, "isTickingChunk(Lnet/minecraft/core/BlockPos;)Z", "TAIL", null);
        run(n);
        assertEquals(List.of("isTickingChunk(Lnet/minecraft/core/BlockPos;)Z"), value(m.visibleAnnotations.get(0), "method"));
    }

    /** Texture, model, cape and elytra getters are all getSkin() now: each hook changes its part of the value, whatever the others answered. */
    @Test
    void theSkinGettersHooksChangeTheirPartOfTheSkin() {
        String skin = "Lnet/minecraft/client/resources/PlayerSkin;";
        String player = "net/minecraft/client/player/AbstractClientPlayer";
        String info = "net/minecraft/client/multiplayer/PlayerInfo";
        record Case(String owner, String getter, String at, String read, String back) {}
        for (Case c : List.of(new Case(player, "getSkinTextureLocation", "HEAD", null, "skinWithTexture"),
                new Case(player, "getModelName", "HEAD", null, "skinWithModelName"),
                new Case(info, "getSkinLocation", "RETURN", "textureOfSkin", "skinWithTexture"),
                new Case(info, "getModelName", "RETURN", "modelNameOfSkin", "skinWithModelName"),
                new Case(info, "getElytraLocation", "RETURN", "elytraOfSkin", "skinWithElytra"),
                new Case(info, "getCapeLocation", "TAIL", "capeOfSkin", "skinWithCape"))) {
            ClassNode n = mixin(c.owner());
            hook(n, "(" + CIR + ")V", INJECT, c.getter(), c.at(), null);
            run(n);
            MethodNode w = carrier(n);
            AnnotationNode a = w.visibleAnnotations.get(0);
            assertEquals("Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;", a.desc, c.toString());
            assertEquals("(" + skin + ")" + skin, w.desc);
            assertEquals(List.of("getSkin()" + skin), value(a, "method"));
            assertEquals("RETURN", value((AnnotationNode) ((List<?>) value(a, "at")).get(0), "value"));
            assertEquals(null, value(a, "cancellable"));
            List<String> expected = new ArrayList<>();
            if (c.read() != null) expected.add(c.read());
            expected.addAll(List.of("<init>", "hook", "getReturnValue", c.back(), "answered"));
            assertEquals(expected, calls(w));
        }
    }

    @Test
    void settingAnEntityOnFireGoesThroughItsTicks() {
        ClassNode n = mixin("net/minecraft/world/entity/Entity");
        hook(n, "(I" + CI + ")V", INJECT, "setSecondsOnFire(I)V", "HEAD", null);
        run(n);
        MethodNode w = carrier(n);
        assertEquals(List.of("igniteForTicks(I)V"), value(w.visibleAnnotations.get(0), "method"));
        assertEquals(List.of("secondsOfTicks", "hook"), calls(w));
        // the ticks it sets are the same argument of the same call
        n = mixin("net/minecraft/world/entity/Entity");
        MethodNode m = hook(n, "(I)I", "Lorg/spongepowered/asm/mixin/injection/ModifyArg;", "setSecondsOnFire(I)V", "INVOKE",
                "Lnet/minecraft/world/entity/Entity;setRemainingFireTicks(I)V");
        run(n);
        assertEquals(List.of("igniteForTicks(I)V"), value(m.visibleAnnotations.get(0), "method"));
        // replaced seconds go back as ticks
        n = mixin("net/minecraft/world/entity/Entity");
        hook(n, "(I)I", "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;", "setSecondsOnFire(I)V", "HEAD", null);
        run(n);
        assertEquals(List.of("secondsOfTicks", "hook", "withSecondsOnFire"), calls(carrier(n)));
    }

    @Test
    void theChunkCompileLoopIsTheSectionsOne() {
        for (String selector : List.of("compileChunks", "compileChunks(Lnet/minecraft/client/Camera;)V")) {
            ClassNode n = mixin("net/minecraft/client/renderer/LevelRenderer");
            MethodNode m = hook(n, "(Lnet/minecraft/client/Camera;" + CI + ")V", INJECT, selector, "HEAD", null);
            run(n);
            assertEquals(List.of(selector.replace("compileChunks", "compileSections")), value(m.visibleAnnotations.get(0), "method"));
        }
    }

    /** Fields 1.16.5 mods read (a mixin's shadow of one takes the same row). */
    @Test
    void theMapPacketsIconArrayAndTheRendererMapAreReadThroughTheLayer() {
        var calls = Mc1201Tables.load(ForwardStage.A1_1165).calls;
        assertEquals("decorations", calls.get("net/minecraft/network/protocol/game/ClientboundMapItemDataPacket"
                + ".$get$decorations()[Lnet/minecraft/world/level/saveddata/maps/MapDecoration;").helperName());
        assertEquals("renderers", calls.get("net/minecraft/client/renderer/entity/EntityRenderDispatcher.$get$renderers()Ljava/util/Map;").helperName());
    }
}
