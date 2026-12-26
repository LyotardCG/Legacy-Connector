package org.kylebeep.legacyconnector.mixinplugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

/** The mixins that keep the entity fields 1.14 dropped are off without a 1.13.2 mod, and the methods they enter exist once in 1.21.1. */
class OldFields1132Test {
    private static long methods(String owner, String name, String desc) throws Exception {
        try (var in = OldFields1132Test.class.getClassLoader().getResourceAsStream(owner + ".class")) {
            assertNotNull(in, owner);
            ClassNode n = new ClassNode();
            new ClassReader(in).accept(n, ClassReader.SKIP_CODE);
            return n.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc)).count();
        }
    }

    @Test
    void theEnteredMethodsExist() throws Exception {
        assertEquals(1, methods("net/minecraft/world/entity/Entity", "fireImmune", "()Z"));
        assertEquals(1, methods("net/minecraft/world/entity/player/Player", "startSleepInBed", "(Lnet/minecraft/core/BlockPos;)Lcom/mojang/datafixers/util/Either;"));
        assertEquals(1, methods("net/minecraft/client/renderer/entity/player/PlayerRenderer", "getRenderOffset",
                "(Lnet/minecraft/client/player/AbstractClientPlayer;F)Lnet/minecraft/world/phys/Vec3;"));
    }

    @Test
    void theyApplyOnlyWithA1132Mod() {
        String key = LegacyMixinPlugin.SOURCES_PROPERTY, before = System.getProperty(key);
        try {
            for (String mixin : List.of("EntityFireImmunity1132Mixin", "PlayerOldFields1132Mixin", "PlayerSleepOffset1132Mixin", "EnderDragonParts1132Mixin")) {
                System.setProperty(key, "botania=1.14.4");
                assertTrue(LegacyMixinPlugin.sourceMissing(mixin));
                System.setProperty(key, "rats=1.13.2");
                assertFalse(LegacyMixinPlugin.sourceMissing(mixin));
            }
        } finally {
            if (before == null) System.clearProperty(key); else System.setProperty(key, before);
        }
    }
}
