package org.kylebeep.legacyconnector.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class GeneratedPackOrderTest {
    private static List<String> order(String... packs) {
        return GeneratedPackOrder.aboveMods(List.of(packs), Function.identity());
    }

    /** The order in the log of #158. */
    @Test
    void aPackSavedAtTheBottomGoesAboveTheMods() {
        assertEquals(List.of("legacyconnector_mod_packs", "vanilla", "mod_resources", "mod/jei", "mod/old", "legacyconnector_legacy_assets", "legacyconnector_runtime_packs_1122"),
                order("legacyconnector_mod_packs", "legacyconnector_legacy_assets", "vanilla", "mod_resources", "mod/jei", "mod/old", "legacyconnector_runtime_packs_1122"));
    }

    @Test
    void thePlayersPacksStayAboveOrBelow() {
        assertEquals(List.of("vanilla", "file/low.zip", "mod_resources", "mod/old", "legacyconnector_legacy_assets", "file/high.zip"),
                order("vanilla", "legacyconnector_legacy_assets", "file/low.zip", "mod_resources", "mod/old", "file/high.zip"));
    }

    @Test
    void aRightOrderIsLeftAlone() {
        List<String> right = List.of("vanilla", "mod_resources", "mod/old", "file/a.zip", "legacyconnector_legacy_assets", "file/b.zip");
        assertSame(right, GeneratedPackOrder.aboveMods(right, Function.identity()));
        List<String> data = List.of("legacyconnector_legacy_data", "vanilla", "mod_data");
        assertSame(data, GeneratedPackOrder.aboveMods(data, Function.identity()));
    }

    /** 1.7.10 and 1.12.2: default packs (the mods' and those mods added), then the player's; a hook right before the load appended behind them. */
    @Test
    void packsModsAddLieBetweenTheModsAndThePlayers() {
        List<String> packs = List.of("legacyconnector_mod_packs", "vanilla", "mod_resources", "mod/old", "legacyconnector_forced_packs_1710", "file/player.zip",
                "legacyconnector_legacy_assets", "file/second.zip", "legacyconnector_runtime_packs_1710", "legacyconnector_runtime_packs_1122");
        List<String> ordered = GeneratedPackOrder.order(packs, Function.identity());
        assertEquals(List.of("legacyconnector_mod_packs", "vanilla", "mod_resources", "mod/old", "file/player.zip", "legacyconnector_legacy_assets",
                "legacyconnector_runtime_packs_1710", "legacyconnector_runtime_packs_1122", "file/second.zip", "legacyconnector_forced_packs_1710"), ordered);
        assertSame(ordered, GeneratedPackOrder.order(ordered, Function.identity()));
    }

    @Test
    void addedPacksSavedBelowTheModsGoAboveThem() {
        assertEquals(List.of("vanilla", "mod_resources", "legacyconnector_legacy_assets", "legacyconnector_runtime_packs_1710", "file/player.zip"),
                GeneratedPackOrder.order(List.of("legacyconnector_runtime_packs_1710", "vanilla", "legacyconnector_legacy_assets", "mod_resources", "file/player.zip"), Function.identity()));
    }

    @Test
    void aListWithoutThemIsLeftAlone() {
        List<String> data = List.of("vanilla", "mod_data", "legacyconnector_legacy_data", "file/world");
        assertSame(data, GeneratedPackOrder.order(data, Function.identity()));
    }
}
