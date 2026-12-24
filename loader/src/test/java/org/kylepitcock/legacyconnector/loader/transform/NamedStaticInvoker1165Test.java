package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A static {@code @Invoker} without a value named as its target ({@code static ConfiguredFeature register(String, ConfiguredFeature)}: Mixin targets the method
 * of that very name) of a 1.16 method 1.21.1 lacks calls the call table's helper, like a plain call of the method (loss row 48: a 1.16 mod's invokers of
 * {@code Features.register} and {@code StructureFeatures.register} failed the mod's start).
 */
class NamedStaticInvoker1165Test {
    private static MethodNode invoker(String name, String desc) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, name, desc, null, null);
        m.visitInsn(ACONST_NULL);
        m.visitInsn(ATHROW);
        m.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Invoker;")));
        return m;
    }

    private static MethodInsnNode call(MethodNode m) {
        MethodInsnNode call = null;
        for (var in : m.instructions) if (in instanceof MethodInsnNode c) call = c;
        return call;
    }

    @Test
    void featuresRegisterInvokerCallsTheFeatureHelper() {
        String cf = "Lnet/minecraft/world/level/levelgen/feature/ConfiguredFeature;";
        MethodNode m = invoker("register", "(Ljava/lang/String;" + cf + ")" + cf);
        assertTrue(Mixin1201.standInRemovedStaticMember(m, "net/minecraft/data/worldgen/Features", "m/ConfiguredFeaturesAccessor", new Mixin1201.Stats(),
                Mc1201Tables.forSource("1.16.5")));
        assertEquals("org/kylepitcock/legacyconnector/v1_17_1/world/Features1171", call(m).owner);
        assertEquals("register", call(m).name);
        assertTrue(m.invisibleAnnotations.isEmpty(), "the invoker annotation is gone");
    }

    @Test
    void structureFeaturesRegisterInvokerCallsTheStructureHelper() {
        String cs = "Lorg/kylepitcock/legacyconnector/v1_17_1/world/structure/ConfiguredStructureFeature1171;";
        MethodNode m = invoker("register", "(Ljava/lang/String;" + cs + ")" + cs);
        assertTrue(Mixin1201.standInRemovedStaticMember(m, "net/minecraft/data/worldgen/StructureFeatures", "m/ConfiguredStructureFeaturesAccessor",
                new Mixin1201.Stats(), Mc1201Tables.forSource("1.16.5")));
        assertEquals("org/kylepitcock/legacyconnector/v1_16_5/world/StructureFeatures1165", call(m).owner);
        assertEquals("register", call(m).name);
    }

    /** Loss row 112: a constructor invoker of 1.16's private {@code MultiNoiseBiomeSource(seed, points, four noises)} builds the layer's 1.16 source. */
    @Test
    void multiNoiseConstructorInvokerBuildsThe116Source() {
        String np = "Lnet/minecraft/world/level/levelgen/synth/NormalNoise$NoiseParameters;";
        String src = "Lnet/minecraft/world/level/biome/MultiNoiseBiomeSource;";
        MethodNode m = invoker("create", "(JLjava/util/List;" + np + np + np + np + ")" + src);
        m.invisibleAnnotations.get(0).values = new ArrayList<>(List.of("value", "<init>"));
        assertTrue(Mixin1201.standInRemovedStaticMember(m, "net/minecraft/world/level/biome/MultiNoiseBiomeSource", "m/MultiNoiseBiomeSourceAccessor",
                new Mixin1201.Stats(), Mc1201Tables.forSource("1.16.5")));
        assertEquals("org/kylepitcock/legacyconnector/v1_16_5/world/MultiNoiseBiomeSource1165", call(m).owner);
        assertEquals("create", call(m).name);
        assertEquals("(JLjava/util/List;" + np + np + np + np + ")" + src, call(m).desc);
    }

    /**
     * A static invoker of 1.16's static {@code HttpTexture.processLegacySkin}, an instance method in 1.21.1 (Mixin refused it: "Accessor method is
     * static"; a minimap's player-skin icons were lost): it calls the client helper that runs 1.21.1's method on a texture of its own.
     */
    @Test
    void staticInvokerOfAMethodThatIsNoLongerStaticCallsTheHelper() {
        String img = "Lcom/mojang/blaze3d/platform/NativeImage;";
        MethodNode m = invoker("voxelmap$processLegacySkin", "(" + img + ")" + img);
        m.invisibleAnnotations.get(0).values = new ArrayList<>(List.of("value", "processLegacySkin"));
        assertTrue(Mixin1201.standInRemovedStaticMember(m, "net/minecraft/client/renderer/texture/HttpTexture", "m/AccessorHttpTexture", new Mixin1201.Stats(),
                Mc1201Tables.forSource("1.16.5")));
        assertEquals("org/kylepitcock/legacyconnector/v1_20_1/migrate/ClientCompat", call(m).owner);
        assertEquals("processLegacySkin", call(m).name);
        assertEquals("(" + img + ")" + img, call(m).desc);
        assertTrue(m.invisibleAnnotations.isEmpty(), "the invoker annotation is gone");
    }
}
