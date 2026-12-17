package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class StandInsTest {
    @Test
    void onlyModsTablesDeclareIds() {
        String toml = """
                modLoader = "javafml"
                [[mods]]
                modId = "casters_gauntlet"
                version = "1.3.0"
                [[dependencies.casters_gauntlet]]
                modId = "thaumaturge"
                type = "required"
                [[ mods ]]
                    modId="second"
                """;
        assertEquals(List.of("casters_gauntlet", "second"), StandIns.declaredModIds(toml));
    }

    @Test
    void aCommentMayFollowTheTableHeader() {
        String toml = """
                [[mods]] #mandatory
                modId="placebo"
                [[dependencies.placebo]] # required
                    modId="minecraft"
                """;
        assertEquals(List.of("placebo"), StandIns.declaredModIds(toml));
        assertEquals(List.of("minecraft"), StandIns.dependencyIds(toml));
    }

    @Test
    void dependencyTablesNameTheModsCalledFor() {
        String toml = """
                [[mods]]
                modId = "casters_gauntlet"
                [[dependencies.casters_gauntlet]]
                modId = "thaumaturge"
                type = "required"
                [[ dependencies.casters_gauntlet ]]
                    modId="neoforge"
                [[mods]]
                modId = "second"
                """;
        assertEquals(List.of("thaumaturge", "neoforge"), StandIns.dependencyIds(toml));
    }

    @Test
    void tableHeadersWithATrailingCommentCount() {
        // the template mods.toml (Citadel 2.7.1 ships it as is): "[[mods]] #mandatory"
        String toml = "[[mods]] #mandatory\nmodId = \"citadel\" #mandatory\n[[dependencies.citadel]] #optional\nmodId = \"neoforge\"\n";
        assertEquals(List.of("citadel"), StandIns.declaredModIds(toml));
        assertEquals(List.of("neoforge"), StandIns.dependencyIds(toml));
    }
}
