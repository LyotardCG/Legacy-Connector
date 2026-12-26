package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** 1.20.1's SpellParticle.MobProvider and AmbientMobProvider, gone in 1.21.1, are the layer's stand-ins. */
class SpellParticleProviders1201Test {
    @Test
    void theRemovedProvidersHaveStandIns() throws Exception {
        String table;
        try (var in = ForwardStage.D_1201.open("mc-classes.tsv")) {
            table = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        for (String p : new String[] {"MobProvider", "AmbientMobProvider"}) {
            assertTrue(table.contains("net/minecraft/client/particle/SpellParticle$" + p
                    + "\torg/kylebeep/legacyconnector/v1_20_1/migrate/LegacySpellParticle$" + p), p);
        }
    }

    /** The ambient swirl fades in since 1.17: an older mod's type and provider are its own. */
    @Test
    void theAmbientSwirlOfOlderModsDoesNotFade() {
        String provider = "net/minecraft/client/particle/SpellParticle$AmbientMobProvider", ours = "org/kylebeep/legacyconnector/v1_20_1/migrate/";
        for (String version : new String[] {"1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.20.1"}) {
            boolean old = version.startsWith("1.14") || version.startsWith("1.15") || version.startsWith("1.16");
            var n = new org.objectweb.asm.tree.ClassNode();
            n.version = 61;
            n.name = "mod/Swirl";
            n.superName = "java/lang/Object";
            var m = new org.objectweb.asm.tree.MethodNode(9, "run", "()V", null, null);
            m.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(178, "net/minecraft/core/particles/ParticleTypes", "AMBIENT_ENTITY_EFFECT", "Lnet/minecraft/core/particles/SimpleParticleType;"));
            m.instructions.add(new org.objectweb.asm.tree.InsnNode(87));
            m.instructions.add(new org.objectweb.asm.tree.InsnNode(177));
            n.methods.add(m);
            Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource(version));
            java.util.List<String> seen = new java.util.ArrayList<>();
            for (var i : n.methods.get(0).instructions) {
                if (i instanceof org.objectweb.asm.tree.MethodInsnNode c) seen.add(c.owner + "." + c.name);
            }
            org.junit.jupiter.api.Assertions.assertEquals(java.util.List.of(ours + "EffectParticles1201.ambientEntityEffect" + (old ? "1165" : "")), seen, version);
            org.junit.jupiter.api.Assertions.assertEquals(ours + "LegacySpellParticle$AmbientMobProvider" + (old ? "1165" : ""), Mc1201Tables.forSource(version).classes.get(provider), version);
        }
    }
}
