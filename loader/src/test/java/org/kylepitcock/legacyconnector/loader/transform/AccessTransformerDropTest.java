package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** An access transformer line for a member 1.21.1 no longer has is dropped; lines for members it still has stay. */
class AccessTransformerDropTest {
    @Test
    void membersOf121Stay() {
        assertNull(Forge1201Transformer.removedMember("public net.minecraft.world.level.block.ButtonBlock type"));
        assertNull(Forge1201Transformer.removedMember("public-f net.minecraft.advancements.critereon.ItemPredicate"));
        assertNull(Forge1201Transformer.removedMember("public net.minecraft.world.level.block.Blocks leaves(Lnet/minecraft/world/level/block/SoundType;)Lnet/minecraft/world/level/block/Block; # comment"));
    }

    @Test
    void removedMemberIsReported() {
        assertEquals("net.minecraft.server.level.WorldGenRegion.writeRadiusCutoff",
                Forge1201Transformer.removedMember("public net.minecraft.server.level.WorldGenRegion writeRadiusCutoff #writeRadiusCutoff"));
    }

    @Test
    void unknownClassesAndWildcardsStay() {
        assertNull(Forge1201Transformer.removedMember("public com.example.Other missing"));
        assertNull(Forge1201Transformer.removedMember("public net.minecraft.server.level.WorldGenRegion *"));
    }
    /** NeoForge's coremod turns these fields into getter calls and refuses a class whose field is not private: an access transformer may not open them. */
    @Test
    void fieldsNeoForgeReplacesWithGettersAreReported() {
        assertEquals("net/minecraft/world/level/biome/Biome.climateSettings",
                Forge1201Transformer.getterRedirectedField("public-f net.minecraft.world.level.biome.Biome climateSettings # climateSettings"));
        assertEquals("net/minecraft/world/level/block/FlowerPotBlock.potted", Forge1201Transformer.getterRedirectedField("public net.minecraft.world.level.block.FlowerPotBlock potted"));
        assertNull(Forge1201Transformer.getterRedirectedField("public net.minecraft.world.level.biome.Biome generationSettings"));
        assertNull(Forge1201Transformer.getterRedirectedField("public net.minecraft.world.level.biome.Biome"));
    }

    /** The lines generated for private members a jar's code uses (a direct write to Biome.climateSettings) leave those fields private too. */
    @Test
    void generatedLinesDoNotOpenGetterFields() {
        java.util.Set<String> lines = new java.util.TreeSet<>(java.util.List.of(
                "public net.minecraft.world.level.biome.BiomeGenerationSettings carvers",
                "public-f net.minecraft.world.level.biome.Biome climateSettings",
                "public-f net.minecraft.world.level.biome.Biome specialEffects"));
        assertEquals(java.util.List.of("net/minecraft/world/level/biome/Biome.climateSettings", "net/minecraft/world/level/biome/Biome.specialEffects"),
                Forge1201Transformer.dropGetterRedirected(lines));
        assertEquals(java.util.Set.of("public net.minecraft.world.level.biome.BiomeGenerationSettings carvers"), lines);
    }
}
