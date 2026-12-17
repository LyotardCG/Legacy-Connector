package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class UsageCompletion1710Test {
    private static final String P = "\u0000player";

    @Test
    void grammarLines() {
        assertEquals(List.of(List.of("research"), List.of("list", P), List.of("all", "reset")),
                UsageCompletion1710.parse("research <list|player> <all|reset|<research>>"));
        assertEquals(List.of(List.of("warp"), List.of(P), List.of("add", "set"), List.of(), List.of("PERM", "TEMP")),
                UsageCompletion1710.parse("warp <player> <add|set> <amount> <PERM|TEMP>"));
        assertEquals(List.of(List.of("help")), UsageCompletion1710.parse("help to get help"));
        assertEquals(List.of(), UsageCompletion1710.parse("or /tc instead of /thaumcraft."));
        assertEquals(List.of(List.of(), List.of()), UsageCompletion1710.parse("<action> [<player> [<params>]]"));
    }
}
