package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** Which key names a stack: 1.7.10 translated {@code getUnlocalizedNameInefficiently(stack) + ".name"}. */
class ShownNames1710Test {
    @Test
    void theModsPrefixCountsAlsoWhenTheBareKeyIsOneOfTheGames() {
        assertEquals("tile.mod:flower2.name", ShownNames1710.choose("tile.flower2", "tile.mod:flower2", "tile.flower2", Set.of("tile.mod:flower2.name", "tile.flower2.name")::contains));
        assertEquals("tile.mod:late.name", ShownNames1710.choose("tile.late", "tile.mod:late", "tile.late", k -> false), "named from code later on");
    }

    @Test
    void theGamesOwnMethodGivesThePlainKey() {
        assertEquals("tile.a.name", ShownNames1710.choose("tile.a", "tile.a", "tile.a", k -> false));
        // a lang table that also holds the key without .name
        assertEquals("entity.mod.fish.name", ShownNames1710.choose("entity.mod.fish", "Fish", "Fish", k -> false));
        assertEquals("tile.a.name", ShownNames1710.choose("tile.a", null, "tile.a", k -> false));
    }

    @Test
    void aPrefixedKeyWithoutTextLeavesThePlainOne() {
        assertEquals("tile.a.name", ShownNames1710.choose("tile.a", "tile.mod:a", "tile.a", Set.of("tile.a.name")::contains));
    }
}
