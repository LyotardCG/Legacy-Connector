package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * TerraBlender 3.0's config keys were relative to the pushed section; 4.x's paths are dotted. A redirect handler of TerraBlenderConfig's addNumber gets the
 * leaf key (what it compares, e.g. {@code vanilla_overworld_region_weight}), and its own call of the old method goes back under the section.
 */
class TerraBlenderCompatTest {
    @Test
    void aHandlersKeyGoesBackUnderItsSectionOnce() {
        assertEquals("vanilla_overworld_region_weight", TerraBlenderCompat.sectionKey("general.vanilla_overworld_region_weight"));
        assertEquals("general.vanilla_overworld_region_weight", TerraBlenderCompat.path("vanilla_overworld_region_weight"));
        // the section is used once: a later key of a call no handler saw stays as it is
        assertEquals("other_key", TerraBlenderCompat.path("other_key"));
    }

    @Test
    void dottedAndSectionlessKeysStayAsTheyAre() {
        assertEquals("plain", TerraBlenderCompat.sectionKey("plain"));
        assertEquals("plain", TerraBlenderCompat.path("plain"));
        TerraBlenderCompat.sectionKey("end.edge_biome_size");
        assertEquals("general.x", TerraBlenderCompat.path("general.x"));
    }
}
