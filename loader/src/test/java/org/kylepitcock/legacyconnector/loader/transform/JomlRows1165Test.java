package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

/** The 1.19.2 stage's JOML call rows reach 1.16.5 and 1.18.2 jars (the jar is renamed to org/joml names first). */
class JomlRows1165Test {
    @Test
    void jomlRowsAreInEveryChain() {
        for (String source : new String[] {"1.16.5", "1.17.1", "1.18.2", "1.19.2"}) {
            Mc1201Tables t = Mc1201Tables.forSource(source);
            assertNotNull(t.calls.get("org/joml/Vector3f.rotationDegrees(F)Lorg/joml/Quaternionf;"), source);
            assertNotNull(t.calls.get("org/joml/Vector3f.setX(F)V"), source);
        }
    }

    /** Another jar of the set bundling JOML must not make the game's JOML a peer class: its rows would stop matching for the jars that call it. */
    @Test
    void peerCopyOfProvidedLibraryStaysInTheRuleChain() {
        var peer = new org.kylepitcock.legacyconnector.loader.shim.ClassInfo("org/joml/Vector3f", "java/lang/Object", java.util.List.of(), 1);
        var h = new Mc1201Hierarchy().peers(java.util.Map.of("org/joml/Vector3f", peer));
        org.junit.jupiter.api.Assertions.assertTrue(h.minecraftAncestors("org/joml/Vector3f").contains("org/joml/Vector3f"));
    }

    @Test
    void droppedMembersHaveRows() {
        Mc1201Tables t = Mc1201Tables.forSource("1.16.5");
        assertNotNull(t.calls.get("net/minecraft/world/level/block/EntityBlock.newBlockEntity(Lnet/minecraft/world/level/BlockGetter;)Lnet/minecraft/world/level/block/entity/BlockEntity;"));
        assertNotNull(t.calls.get("net/minecraft/world/level/chunk/LevelChunk.removeEntity(Lnet/minecraft/world/entity/Entity;)V"));
        assertNotNull(t.calls.get("net/minecraft/util/Mth.intFloorDiv(II)I"));
    }
}
