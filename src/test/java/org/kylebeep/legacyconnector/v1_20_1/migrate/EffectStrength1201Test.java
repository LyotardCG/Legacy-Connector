package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** Effect strengths outside 0 to 127, as 1.20.1 sent and saved them, and the places of 1.21.1 the layer's mixins change. */
class EffectStrength1201Test {
    @Test
    void theClientReadASignedByte() {
        assertEquals(-56, EffectStrength1201.sent(200, 200)); // a jump of 200 held the player down
        assertEquals(-42, EffectStrength1201.sent(-42, -42));
        assertEquals(-1, EffectStrength1201.sent(255, 255)); // a rise of 255 hovers
        assertEquals(16, EffectStrength1201.sent(10000, 10000));
        assertEquals(200, EffectStrength1201.sent(200, 0)); // not a legacy mod's
    }

    @Test
    void theSaveReadANegativeOneAsNone() {
        assertEquals(0, EffectStrength1201.saved(200, 200));
        assertEquals(0, EffectStrength1201.saved(-42, -42));
        assertEquals(16, EffectStrength1201.saved(10000, 10000));
        assertEquals(200, EffectStrength1201.saved(200, 0));
    }

    @Test
    void theOtherNumbersAreAlike() {
        assertTrue(EffectStrength1201.same(0) && EffectStrength1201.same(127));
        assertFalse(EffectStrength1201.same(128) || EffectStrength1201.same(-1));
        assertFalse(EffectStrength1201.old(200)); // no legacy mod calls here
    }

    private static int calls(String owner, String method, String desc, String called) throws IOException {
        ClassNode node = new ClassNode();
        try (var in = EffectStrength1201Test.class.getClassLoader().getResourceAsStream(owner + ".class")) {
            new ClassReader(in).accept(node, ClassReader.SKIP_DEBUG);
        }
        int found = 0;
        for (var m : node.methods) {
            if (!m.name.equals(method) || desc != null && !m.desc.equals(desc)) continue;
            for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c && (c.owner + "." + c.name).equals(called)) found++;
        }
        return found;
    }

    @Test
    void theHookedCallsAreThere() throws IOException {
        String effect = "net/minecraft/world/effect/MobEffectInstance", packet = "net/minecraft/network/protocol/game/ClientboundUpdateMobEffectPacket";
        assertEquals(1, calls(effect, "<init>", "(Lnet/minecraft/core/Holder;IIZZZL" + effect + ";)V", "net/minecraft/util/Mth.clamp"));
        assertEquals(1, calls(effect, "asDetails", null, effect + ".getAmplifier"));
        assertEquals(1, calls(packet, "<init>", "(IL" + effect + ";Z)V", effect + ".getAmplifier"));
        assertEquals(1, calls("net/minecraft/client/multiplayer/ClientPacketListener", "handleUpdateMobEffect", null, effect + ".<init>"));
    }
}
