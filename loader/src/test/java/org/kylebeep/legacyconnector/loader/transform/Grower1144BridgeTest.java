package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 1.14's two sapling growers are marked for {@code Trees1144}, under the stand-in classes a mod's growers extend by then. */
class Grower1144BridgeTest {
    private static boolean marked(String owner, String method, String marker) {
        String helpers = "org/kylebeep/legacyconnector/v1_14_4/migrate/";
        return Mc1201Tables.load(ForwardStage.Z0_1144).bridges.stream().anyMatch(b -> b.owner().equals("org/kylebeep/legacyconnector/v1_20_1/migrate/" + owner)
                && b.oldName().equals(method) && b.oldDesc().equals("(Ljava/util/Random;)L" + helpers + "TreeFeature1144;")
                && b.ret().equals("mark:" + helpers + "Trees1144$" + marker));
    }

    @Test
    void growersAreMarked() {
        assertTrue(marked("LegacyTreeGrower", "getFeature", "Grower"));
        assertTrue(marked("LegacyMegaTreeGrower", "getMegaFeature", "MegaGrower"));
    }
}
