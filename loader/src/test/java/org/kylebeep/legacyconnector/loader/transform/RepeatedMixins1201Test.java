package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** A mixin config a mods.toml lists twice is kept once; brackets in values and comments are no table headers. */
class RepeatedMixins1201Test {
    @Test
    void theWholeSecondBlockGoes() {
        String first = "[[mixins]]\nconfig=\"a.json\"\n", other = "[[mixins]]\nconfig=\"b.json\"\nrequiredMods=[\"x\"]\n", mods = "[[mods]]\nmodId=\"m\"\n";
        assertEquals(first + mods, Forge1201Transformer.withoutRepeatedMixins(first + "[[mixins]]\nconfig=\"a.json\"\nrequiredMods=[\"x\"]\n# see [the docs]\n#[features.a]\n" + mods));
        assertEquals(first + other + mods, Forge1201Transformer.withoutRepeatedMixins(first + other + mods));
    }
}
