package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;
import legacyconnector.v1_12_2.net.minecraftforge.common.IRarity;

/** Mod classes (outside the layer's packages) with hooks of their own, for ModHooks1122Test. */
public final class OwnHooks {
    private OwnHooks() {}

    /** Fire and lava leave it alone. */
    public static class FireProof extends legacyconnector.v1_12_2.net.minecraft.entity.Entity {
        public int fire;
        public int lava;
        public int hits;

        public FireProof(net.minecraft.world.entity.Entity modern) {
            super(modern);
        }

        @Override
        public void dealFireDamage(int amount) {
            fire += amount;
        }

        @Override
        public void setOnFireFromLava() {
            lava++;
        }

        @Override
        public boolean attackEntityFrom(legacyconnector.v1_12_2.net.minecraft.util.DamageSource source, float amount) {
            hits++;
            return true;
        }
    }

    /** A rarity of its own colour. */
    public static class RareItem extends legacyconnector.v1_12_2.net.minecraft.item.Item {
        @Override
        public IRarity getForgeRarity(ItemStack stack) {
            return new IRarity() {
                @Override
                public TextFormatting getColor() {
                    return TextFormatting.GOLD;
                }

                @Override
                public String getName() {
                    return "test";
                }
            };
        }
    }

    /** Lands without a sound when the fall is small. */
    public static class SoftMob extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie {
        public SoftMob(legacyconnector.v1_12_2.net.minecraft.world.World world) {
            super(world);
        }

        public int despawnChecks;

        @Override
        public void despawnEntity() {
            despawnChecks++;
        }

        @Override
        public legacyconnector.v1_12_2.net.minecraft.util.SoundEvent getFallSound(int height) {
            return height > 4 ? legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_GENERIC_EXPLODE : null;
        }
    }

    /** Decides about mobs, lightning and snow. */
    public static class DryProvider extends legacyconnector.v1_12_2.net.minecraft.world.WorldProvider {
        @Override
        public void setSpawnPoint(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos) {}

        @Override
        public legacyconnector.v1_12_2.net.minecraft.world.DimensionType getDimensionType() {
            return legacyconnector.v1_12_2.net.minecraft.world.DimensionType.OVERWORLD;
        }

        public String asked = "";

        @Override
        public void setAllowedSpawnTypes(boolean hostile, boolean peaceful) {
            asked += hostile + "," + peaceful + ";";
        }

        @Override
        public boolean canDoLightning(legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk chunk) {
            return false;
        }

        @Override
        public boolean canDoRainSnowIce(legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk chunk) {
            return false;
        }
    }
}
