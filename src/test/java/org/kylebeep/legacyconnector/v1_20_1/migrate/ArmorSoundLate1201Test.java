package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.crafting.Ingredient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** An armour material whose own sound is registered after the items (Forge up to 1.18.2) is asked for it when the piece is worn, not when it is made. */
class ArmorSoundLate1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final class Material implements LegacyArmorMaterial {
        SoundEvent sound;

        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            return 1;
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return 2;
        }

        @Override
        public int getEnchantmentValue() {
            return 3;
        }

        @Override
        public SoundEvent getEquipSound() {
            if (sound == null) throw new NullPointerException("not registered yet");
            return sound;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.EMPTY;
        }

        @Override
        public String getName() {
            return "test:late";
        }

        @Override
        public float getToughness() {
            return 0;
        }
    }

    @Test
    void theSoundIsAskedForWhenItIsUsed() {
        Material one = new Material(), two = new Material();
        var holder = ArmorCompat.holder(one);
        var other = ArmorCompat.holder(two);
        assertSame(one, ArmorCompat.material(holder));
        assertSame(two, ArmorCompat.material(other));
        one.sound = SoundEvents.ANVIL_LAND;
        assertSame(SoundEvents.ANVIL_LAND, holder.value().equipSound().value());
        assertEquals(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.ANVIL_LAND).unwrapKey(), holder.value().equipSound().unwrapKey());
    }

}
