package org.kylebeep.legacyconnector.mixinplugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.Forge1201Runtime;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

/** Which mods' ladders are climbable by their class, and that the game's classes still have the shape the two mixins need. */
class OldLadders1152Test {
    private static ClassNode read(String name) throws Exception {
        try (var in = OldLadders1152Test.class.getClassLoader().getResourceAsStream(name + ".class")) {
            ClassNode n = new ClassNode();
            new ClassReader(in).accept(n, ClassReader.SKIP_CODE);
            return n;
        }
    }

    @Test
    void theGameStillAsksTheBlockAndHasNoAnswerOfTheLaddersOwn() throws Exception {
        for (String block : new String[] {"LadderBlock", "VineBlock", "ScaffoldingBlock"})
            assertFalse(read("net/minecraft/world/level/block/" + block).methods.stream().anyMatch(m -> m.name.equals("isLadder")), block);
        String desc = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;"
                + "Lnet/minecraft/world/entity/LivingEntity;)Z";
        assertTrue(read("net/neoforged/neoforge/common/extensions/IBlockExtension").methods.stream().anyMatch(m -> m.name.equals("isLadder") && m.desc.equals(desc)));
        assertEquals(1, read("net/minecraft/world/entity/Entity").methods.stream()
                .filter(m -> m.name.equals("isStateClimbable") && m.desc.equals("(Lnet/minecraft/world/level/block/state/BlockState;)Z")).count());
    }

    @Test
    void onlyVersionsBefore1165() {
        for (String old : new String[] {"1.13.2", "1.14.4", "1.15.2"}) assertTrue(Forge1201Runtime.before1165(old), old);
        for (String tagged : new String[] {"1.16.5", "1.17.1", "1.18.2", "1.19.2", "1.20.1"}) assertFalse(Forge1201Runtime.before1165(tagged), tagged);
        String key = LegacyMixinPlugin.SOURCES_PROPERTY, before = System.getProperty(key);
        try {
            System.setProperty(key, "a=1.16.5,b=1.20.1");
            assertTrue(LegacyMixinPlugin.sourceMissing("OldLadderBlocks1152Mixin"));
            assertTrue(LegacyMixinPlugin.sourceMissing("EntityLadderSteps1144Mixin"));
            System.setProperty(key, "a=1.15.2");
            assertFalse(LegacyMixinPlugin.sourceMissing("OldLadderBlocks1152Mixin"));
            assertTrue(LegacyMixinPlugin.sourceMissing("EntityLadderSteps1144Mixin"));
            System.setProperty(key, "a=1.14.4");
            assertFalse(LegacyMixinPlugin.sourceMissing("EntityLadderSteps1144Mixin"));
        } finally {
            if (before == null) System.clearProperty(key); else System.setProperty(key, before);
        }
    }
}
