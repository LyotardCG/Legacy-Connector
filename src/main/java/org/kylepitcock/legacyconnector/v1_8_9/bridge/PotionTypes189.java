package org.kylepitcock.legacyconnector.v1_8_9.bridge;

import legacyconnector.v1_12_2.net.minecraft.potion.Potion;

/** {@code Potion.potionTypes} of 1.8: the potions by numeric id, read once (a snapshot of the registry when a mod first reads the field). */
public final class PotionTypes189 {
    private PotionTypes189() {}

    public static final Potion[] potionTypes = snapshot();

    private static Potion[] snapshot() {
        Potion[] all = new Potion[256];
        for (int i = 0; i < all.length; i++) all[i] = Potion.getPotionById(i);
        return all;
    }
}
