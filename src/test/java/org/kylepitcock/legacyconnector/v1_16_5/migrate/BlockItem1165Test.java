package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/** 1.16's {@code new MerchantOffer(tag)} read through BlockItem1165 (a trade subclass's super call): the parts and 1.16's defaults. */
class BlockItem1165Test {
    @Test
    void offerTagPartsAndDefaults() {
        CompoundTag empty = new CompoundTag();
        assertEquals(0, BlockItem1165.offerTagUses(empty));
        assertEquals(4, BlockItem1165.offerTagMaxUses(empty), "1.16 read a missing maxUses as 4");
        assertTrue(BlockItem1165.offerTagRewardExp(empty), "1.16 rewarded experience unless the tag said no");
        assertEquals(1, BlockItem1165.offerTagXp(empty));
        assertEquals(0.0F, BlockItem1165.offerTagPriceMultiplier(empty));

        CompoundTag tag = new CompoundTag();
        tag.putInt("uses", 3);
        tag.putInt("maxUses", 12);
        tag.putBoolean("rewardExp", false);
        tag.putInt("xp", 7);
        tag.putFloat("priceMultiplier", 0.05F);
        tag.putInt("specialPrice", -2);
        tag.putInt("demand", 5);
        assertEquals(3, BlockItem1165.offerTagUses(tag));
        assertEquals(12, BlockItem1165.offerTagMaxUses(tag));
        assertFalse(BlockItem1165.offerTagRewardExp(tag));
        assertEquals(7, BlockItem1165.offerTagXp(tag));
        assertEquals(0.05F, BlockItem1165.offerTagPriceMultiplier(tag));
        assertEquals(-2, BlockItem1165.offerTagSpecialPrice(tag));
        assertEquals(5, BlockItem1165.offerTagDemand(tag));
    }
}
