package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** 1.19 gave getOnPos() another depth and kept the old one as getOnPosLegacy(): the mods before it mean the old one, the later ones the new. */
class OnPosRows1182Test {
    private static final String ENTITY = "net/minecraft/world/entity/Entity.", ON = ENTITY + "getOnPos()Lnet/minecraft/core/BlockPos;";
    private static final String STATE = ENTITY + "getBlockStateOn()Lnet/minecraft/world/level/block/state/BlockState;";

    @Test
    void upTo1182() {
        for (String v : new String[] {"1.15.2", "1.16.5", "1.17.1", "1.18.2"}) {
            Mc1201Tables t = Mc1201Tables.forSource(v);
            assertEquals("getOnPosLegacy", t.members.get(ON), v);
            assertEquals("blockStateOn", t.calls.get(STATE).helperName(), v);
        }
    }

    @Test
    void since119() {
        for (String v : new String[] {"1.19.2", "1.20.1"}) {
            assertNull(Mc1201Tables.forSource(v).members.get(ON), v);
            assertNull(Mc1201Tables.forSource(v).calls.get(STATE), v);
        }
    }
}
