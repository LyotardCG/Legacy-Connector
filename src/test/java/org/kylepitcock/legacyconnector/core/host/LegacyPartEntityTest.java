package org.kylepitcock.legacyconnector.core.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The ids of multi-part hit boxes: an attack names a part by id, so both sides must work out the same one and no other entity may have it. */
class LegacyPartEntityTest {
    /** Client-only entities count down from here (EntityBridge, WorldClient1122); every other entity has a positive id. */
    private static final int CLIENT_ONLY_FROM = -1_000_000;

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void partsOfNeighbouringHostsDoNotShareIds() {
        Set<Integer> seen = new HashSet<>();
        for (int host = 0; host < 100; host++) {
            for (int i = 0; i < LegacyPartEntity.MAX_PARTS; i++) assertTrue(seen.add(LegacyPartEntity.partId(host, i)));
        }
        assertEquals(100 * LegacyPartEntity.MAX_PARTS, seen.size());
    }

    @Test
    void idsStayClearOfOtherEntities() {
        for (int host : new int[] {0, 1, (1 << 24) - 1, 1 << 24, Integer.MAX_VALUE, -1, Integer.MIN_VALUE}) {
            assertTrue(LegacyPartEntity.partId(host, 0) < CLIENT_ONLY_FROM * 100);
            assertTrue(LegacyPartEntity.partId(host, LegacyPartEntity.MAX_PARTS - 1) < CLIENT_ONLY_FROM * 100);
        }
    }
}
