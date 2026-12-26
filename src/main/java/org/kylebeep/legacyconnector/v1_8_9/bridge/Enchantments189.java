package org.kylebeep.legacyconnector.v1_8_9.bridge;

import legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment;

/** {@code Enchantment.enchantmentsBookList} of 1.8: the enchantments books are listed for, a snapshot of the registry when a mod first reads the field. */
public final class Enchantments189 {
    private Enchantments189() {}

    public static final Enchantment[] enchantmentsBookList = snapshot();

    private static Enchantment[] snapshot() {
        java.util.List<Enchantment> all = new java.util.ArrayList<>();
        for (int i = 0; i < 256; i++) {
            Enchantment e = Enchantment.getEnchantmentByID(i);
            if (e != null) all.add(e);
        }
        return all.toArray(new Enchantment[0]);
    }
}
