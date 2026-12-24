package org.kylepitcock.legacyconnector.loader.transform;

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

/**
 * Loss row 103: a 1.16 mixin of a class the layer stands in for ({@code HillsLayer}, the layer's {@code RegionHillsLayer}; abnormals_core 3.3.1's
 * {@code HillsLayerMixin}) reaches stage D with its target already moved to the stand-in by the class table. The stand-in's {@code applyPixel} takes the
 * layer's 1.16 {@code Context} and {@code Area}, and calls {@code Context.nextRandom}: the selector and the point name them, or Mixin finds no target.
 * A mixin of a 1.21.1 class keeps a stand-in's old name in its selectors (no 1.21.1 method takes the stand-in).
 */
class StandInTargetSelectors1165Test implements Opcodes {
    private static final String LAYER = "org/kylepitcock/legacyconnector/v1_16_5/newbiome/";
    private static final String OLD = "net/minecraft/world/level/newbiome/";
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";

    private static ClassNode mixin(String target, String selector, String atTarget) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "test/HillsLayerMixin";
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        String desc = "(L" + LAYER + "context/Context;L" + LAYER + "area/Area;L" + LAYER + "area/Area;II"
                + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;III)V";
        MethodNode m = new MethodNode(ACC_PRIVATE, "transformVariants", desc, null, null);
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 10;
        AnnotationNode inject = new AnnotationNode(INJECT);
        AnnotationNode point = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        point.values = new ArrayList<>(List.of("value", "INVOKE_ASSIGN", "target", atTarget));
        inject.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", new ArrayList<Object>(List.of(point)),
                "cancellable", true));
        m.visibleAnnotations = new ArrayList<>(List.of(inject));
        n.methods.add(m);
        return n;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> values(ClassNode n, String key) {
        AnnotationNode a = n.methods.get(0).visibleAnnotations.get(0);
        return (List<Object>) a.values.get(a.values.indexOf(key) + 1);
    }

    private static String atTarget(ClassNode n) {
        AnnotationNode point = (AnnotationNode) values(n, "at").get(0);
        return (String) point.values.get(point.values.indexOf("target") + 1);
    }

    private static ClassNode translated(ClassNode n) {
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.16.5"), new Mixin1201.Stats());
        return n;
    }

    @Test
    void aMixinOfAStandInNamesTheStandInsTypes() {
        ClassNode n = translated(mixin(LAYER + "layer/RegionHillsLayer",
                "applyPixel(L" + OLD + "context/Context;L" + OLD + "area/Area;L" + OLD + "area/Area;II)I", "L" + OLD + "context/Context;nextRandom(I)I"));
        assertEquals(List.of(LAYER + "layer/RegionHillsLayer"), Mixin1201.targetsOf(n));
        assertEquals(List.of("applyPixel(L" + LAYER + "context/Context;L" + LAYER + "area/Area;L" + LAYER + "area/Area;II)I"), values(n, "method"));
        assertEquals("L" + LAYER + "context/Context;nextRandom(I)I", atTarget(n));
    }

    @Test
    void aMixinOfAGameClassKeepsAStandInsOldName() {
        // a 1.21.1 class's method that a mod selects with a type the layer stands in for: no 1.21.1 method takes the stand-in
        ClassNode n = translated(mixin("net/minecraft/world/level/biome/Biome", "getTemperature(L" + OLD + "context/Context;)F",
                "Lnet/minecraft/world/level/biome/Biome;getBaseTemperature()F"));
        assertEquals(List.of("getTemperature(L" + OLD + "context/Context;)F"), values(n, "method"));
    }
}
