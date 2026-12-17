package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Stage B rows for 1.18.2's point of interest types, professions and enum codecs. */
class Villagers1182RowsTest {
    @Test
    void theRowsAreInTheChain() {
        Mc1201Tables t = Mc1201Tables.forSource("1.18.2");
        assertTrue(t.calls.keySet().stream().anyMatch(k -> k.startsWith("net/minecraft/world/entity/npc/VillagerProfession.<init>(Ljava/lang/String;Lnet/minecraft/world/entity/ai/village/poi/PoiType;")), "profession constructor");
        assertTrue(t.calls.keySet().stream().anyMatch(k -> k.startsWith("net/minecraft/world/entity/ai/village/poi/PoiType.<init>(Ljava/lang/String;Ljava/util/Set;II)")), "point type constructor");
    }
}
