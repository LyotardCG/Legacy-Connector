package org.kylepitcock.legacyconnector.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.lang.reflect.Field;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_16_5.world.Structures1165;
import org.kylepitcock.legacyconnector.v1_17_1.world.structure.ConfiguredStructureFeature1171;
import org.kylepitcock.legacyconnector.v1_17_1.world.structure.StructureFeature1171;
import org.kylepitcock.legacyconnector.v1_17_1.world.structure.StructureStartFactory1171;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Loss row 54: a structure whose 1.16 feature a mod put in the superflat structure map is allowed in a flat world's biomes; the hook's target (the
 * one biome predicate local of {@code ChunkGenerator.tryGenerateStructure}) is where the mixin expects it.
 */
class ChunkGeneratorFlatStructures1165MixinTest {
    private static Object savedDist;

    @BeforeAll
    static void bootstrap() throws Exception {
        Field dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        savedDist = dist.get(null);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterAll
    static void restore() throws Exception {
        Field dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, savedDist);
        Structures1165.FLAT_STRUCTURES.clear();
    }

    @Test
    void aStructureOfARecordedFeatureIsAllowedInFlatWorlds() {
        StructureFeature1171<NoneFeatureConfiguration> feature = new StructureFeature1171<>(NoneFeatureConfiguration.CODEC) {
            @Override
            public StructureStartFactory1171<NoneFeatureConfiguration> getStartFactory() {
                return null;
            }
        };
        StructureFeature1171<NoneFeatureConfiguration> other = new StructureFeature1171<>(NoneFeatureConfiguration.CODEC) {
            @Override
            public StructureStartFactory1171<NoneFeatureConfiguration> getStartFactory() {
                return null;
            }
        };
        ConfiguredStructureFeature1171<NoneFeatureConfiguration> configured = new ConfiguredStructureFeature1171<>(feature, NoneFeatureConfiguration.INSTANCE);
        ConfiguredStructureFeature1171<NoneFeatureConfiguration> copy = new ConfiguredStructureFeature1171<>(feature, NoneFeatureConfiguration.INSTANCE);
        ConfiguredStructureFeature1171<NoneFeatureConfiguration> unrelated = new ConfiguredStructureFeature1171<>(other, NoneFeatureConfiguration.INSTANCE);
        assertFalse(Structures1165.flatAllows(configured), "nothing recorded");
        Structures1165.flatStructureFeatures().put(feature, configured);
        try {
            assertTrue(Structures1165.flatAllows(configured));
            assertTrue(Structures1165.flatAllows(copy), "the registry's copy of the same feature");
            assertFalse(Structures1165.flatAllows(unrelated));
        } finally {
            Structures1165.FLAT_STRUCTURES.clear();
        }
    }

    @Test
    void tryGenerateStructureStoresOneBiomePredicate() throws Exception {
        ClassNode node = new ClassNode();
        try (InputStream in = net.minecraft.world.level.chunk.ChunkGenerator.class.getResourceAsStream("ChunkGenerator.class")) {
            new ClassReader(in).accept(node, 0);
        }
        MethodNode m = node.methods.stream().filter(x -> x.name.equals("tryGenerateStructure")).findFirst().orElseThrow();
        assertTrue(m.desc.startsWith("(Lnet/minecraft/world/level/levelgen/structure/StructureSet$StructureSelectionEntry;"), m.desc);
        int predicates = 0;
        for (var local : m.localVariables) if (local.desc.equals("Ljava/util/function/Predicate;")) predicates++;
        assertEquals(1, predicates);
        boolean stored = false;
        for (AbstractInsnNode insn : m.instructions) if (insn instanceof VarInsnNode v && v.getOpcode() == Opcodes.ASTORE && insn.getPrevious() != null
                && insn.getPrevious().getOpcode() == Opcodes.INVOKEDYNAMIC) stored = true;
        assertTrue(stored);
    }
}
