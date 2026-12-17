package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ModsTomlTest {
    private static final String TOML = """
            modLoader = "javafml" #mandatory
            # modId = "commentedout"
            [[mods]] #mandatory
            modId = "citadel" # the id
            displayName='Citadel'
            description = '''
            [[mods]]
            modId = "inside_a_description"
            '''
            [[mods]]\t
              "modId"   =   'second'
            [[dependencies.citadel]]   # trailing
            modId="neoforge"
            type = "required"
            versionRange = [
              "[4,)",
              "[[x]]"
            ]
            [[dependencies.citadel]]
            modId = "jade" # optional one
            type = "optional"
            [[dependencies.second]]
            modId = "forgeish"
            mandatory = true
            """;

    @Test
    void modsAreFoundDespiteCommentsQuotesAndSpacing() {
        assertEquals(List.of("citadel", "second"), ModsToml.modIds(TOML));
    }

    @Test
    void dependenciesKnowMandatoryAndRequired() {
        assertEquals(Map.of("neoforge", true, "jade", false, "forgeish", true), ModsToml.dependencies(TOML));
        assertEquals(List.of("neoforge", "jade", "forgeish"), ModsToml.dependencyIds(TOML));
    }

    @Test
    void allIdsSkipCommentedOutKeysAndStringBodies() {
        assertEquals(List.of("citadel", "second", "neoforge", "jade", "forgeish"), ModsToml.allModIds(TOML));
    }
}
