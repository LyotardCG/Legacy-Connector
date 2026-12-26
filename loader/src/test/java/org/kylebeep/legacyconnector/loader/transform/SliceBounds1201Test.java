package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The bounds of a mixin's slice follow the calls 1.21.1 re-signed; one that matches nothing would leave the slice empty without a word. */
class SliceBounds1201Test implements Opcodes {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String CLEAR = "Lcom/mojang/blaze3d/systems/RenderSystem;clear(IZ)V";
    private static final String RENDER_OLD = "Lnet/minecraft/client/renderer/GameRenderer;render(FJZ)V";
    private static final String RENDER_NEW = "Lnet/minecraft/client/renderer/GameRenderer;render(Lnet/minecraft/client/DeltaTracker;Z)V";

    private static AnnotationNode at(String target) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        a.values = new ArrayList<>(List.of("value", "INVOKE", "target", target));
        return a;
    }

    private static ClassNode mixin(String point, AnnotationNode slice) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "example/mixin/MinecraftMixin";
        n.superName = "java/lang/Object";
        AnnotationNode mixin = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mixin.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType("net/minecraft/client/Minecraft")))));
        n.invisibleAnnotations = new ArrayList<>(List.of(mixin));
        MethodNode m = new MethodNode(ACC_PRIVATE, "beginFrame", "(ZLorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", null, null);
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 3;
        AnnotationNode inject = new AnnotationNode(INJECT);
        inject.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("runTick(Z)V")), "at", new ArrayList<Object>(List.of(at(point)))));
        if (slice != null) inject.values.addAll(List.of("slice", new ArrayList<Object>(List.of(slice))));
        m.visibleAnnotations = new ArrayList<>(List.of(inject));
        n.methods.add(m);
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), new Mixin1201.Stats());
        return n;
    }

    private static AnnotationNode inject(ClassNode n) {
        for (MethodNode m : n.methods) if (m.visibleAnnotations != null) for (AnnotationNode a : m.visibleAnnotations) if (a.desc.equals(INJECT)) return a;
        throw new AssertionError("the injection was dropped");
    }

    private static Object value(AnnotationNode a, String key) {
        for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    private static Object target(Object at) {
        return value((AnnotationNode) at, "target");
    }

    @Test
    void aBoundFollowsItsCall() {
        AnnotationNode slice = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Slice;");
        slice.values = new ArrayList<>(List.of("from", at(CLEAR), "to", at(RENDER_OLD)));
        AnnotationNode inject = inject(mixin("Lcom/mojang/blaze3d/pipeline/RenderTarget;bindWrite(Z)V", slice));
        AnnotationNode after = (AnnotationNode) ((List<?>) value(inject, "slice")).get(0);
        assertEquals(CLEAR, target(value(after, "from")));
        assertEquals(RENDER_NEW, target(value(after, "to")));
    }

    @Test
    void anInjectStandsBesideTheResignedCall() {
        AnnotationNode inject = inject(mixin(RENDER_OLD, null));
        assertEquals(RENDER_NEW, target(((List<?>) value(inject, "at")).get(0)));
    }
}
