package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class LegacyCompletionsTest {
    private static final List<String> SUBS = List.of("getphase", "setphase", "addpoints");

    private static List<String> fit(List<String> answer, String typed) {
        return LegacyCompletions.fitting(answer, typed.split(" ", -1), () -> SUBS, "Steve");
    }

    @Test
    void offersOnlyWhatFitsTheTypedWord() {
        assertEquals(SUBS, fit(SUBS, ""));
        assertEquals(List.of("setphase"), fit(SUBS, "SET"));
        assertEquals(List.of(), fit(SUBS, "setphase 10 ")); // the subcommands again
        assertEquals(List.of(), fit(SUBS, "setphase s"));
        assertEquals(List.of("true"), fit(List.of("true", "false"), "setphase t"));
        assertEquals(List.of("minecraft:stone"), fit(List.of("minecraft:stone", "minecraft:dirt"), "give sto"));
        var players = List.of("Alex", "Steve");
        assertEquals(players, LegacyCompletions.fitting(players, new String[] {"Steve", ""}, () -> players, "Steve"));
        assertEquals(List.of(), LegacyCompletions.fitting(null, new String[] {""}, () -> null, "Steve"));
    }
}
