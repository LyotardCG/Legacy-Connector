package org.kylebeep.legacyconnector.v1_8_9.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** 1.8's documented potion damage values. */
class PotionMeta189Test {
    @Test void damageValuesAreTheNamedPotions() {
        assertEquals("regeneration", PotionMeta189.type(8193));
        assertEquals("strong_regeneration", PotionMeta189.type(8225));
        assertEquals("long_regeneration", PotionMeta189.type(8257));
        assertEquals("fire_resistance", PotionMeta189.type(8227));
        assertEquals("long_fire_resistance", PotionMeta189.type(8259));
        assertEquals("strong_healing", PotionMeta189.type(8229));
        assertEquals("healing", PotionMeta189.type(8261));
        assertEquals("swiftness", PotionMeta189.type(16386));
        assertEquals("mundane", PotionMeta189.type(8192));
        assertEquals("long_swiftness", PotionMeta189.type(4162)); // without bit 13: MrCrayfish's PotionBuilder
        assertEquals("awkward", PotionMeta189.type(16));
        assertEquals("thick", PotionMeta189.type(32));
    }
}
