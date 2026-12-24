package org.kylepitcock.legacyconnector.v1_18_2.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Forge took any string as a biome dictionary type name; its common tag path keeps only the characters a tag path can hold. */
class BiomeDictionaryTypeName1182Test {
    @Test
    void anyTypeNameGivesAValidTagPath() {
        assertEquals("is_hot", BiomeDictionary1182.Type.tagPath("HOT"));
        // a name built from an object's default toString() (Mythic Botany's Alfheim types)
        assertEquals("is_mythicbotany.mythicbotany_177aef9d_alfheim", BiomeDictionary1182.Type.tagPath("MYTHICBOTANY.MYTHICBOTANY@177AEF9D_ALFHEIM"));
        assertEquals("is_two_words", BiomeDictionary1182.Type.tagPath("TWO WORDS"));
    }
}
