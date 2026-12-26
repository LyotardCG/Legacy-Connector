package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnumEnchantmentType;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;

/** What a 1.12.2 mod with a registry of its own has. */
public final class OwnRegistry1122 {
    private OwnRegistry1122() {}

    public static class Spell extends IForgeRegistryEntry.Impl<Spell> {}

    public static class Quiet extends IForgeRegistryEntry.Impl<Quiet> {}

    public static class Ench extends Enchantment {
        public Ench() {
            super(Rarity.COMMON, EnumEnchantmentType.ALL, new EntityEquipmentSlot[0]);
        }
    }
}
