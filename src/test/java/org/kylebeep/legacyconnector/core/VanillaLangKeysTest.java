package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Old vanilla language keys: a renamed one reads the modern key, a dropped one has a text, others are left alone. */
class VanillaLangKeysTest {
    private static String text(String key) {
        return VanillaLangKeys.text(key, k -> true, k -> "<" + k + ">");
    }

    @Test
    void oldKeysHaveText() {
        assertTrue(VanillaLangKeys.size() > 1900);
        assertEquals("<enchantment.minecraft.efficiency>", text("enchantment.digging"));
        assertEquals("<enchantment.minecraft.sharpness>", text("enchantment.damage.all"));
        assertEquals("<item.minecraft.potion.effect.swiftness>", text("potion.moveSpeed.postfix"));
        assertEquals("<block.minecraft.bed.not_safe>", text("tile.bed.notSafe"));
        assertEquals("Not a number: %s", text("commands.generic.num.invalid"));
        assertEquals("<pack.openFolder>", text("resourcePack.openFolder"));
        assertEquals("<pack.incompatible.confirm.old>", text("resourcePack.incompatible.confirm.old"));
        assertNull(text("enchantment.somemod.thing"));
        assertNull(VanillaLangKeys.text("enchantment.digging", k -> false, k -> k), "a language without the modern key has no text to give");
    }
}
