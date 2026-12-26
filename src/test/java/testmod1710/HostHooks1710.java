package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.util.DamageSource;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;

/** Mod classes (outside the layer's packages) that answer the hooks of HostHookForwards1710Test and WorldProviderAnswers1710Test themselves. */
public final class HostHooks1710 {
    private HostHooks1710() {}

    /** Says nothing itself. */
    public static class Plain extends EntityCreature {
        public Plain() {
            super((World) null);
        }
    }

    /** A burning ghost: flames, no lead, no pushing, dry in water, deep drops, and it forgives. */
    public static class Ghost extends Plain {
        public int waterAsked;
        public int pushes;
        public int attackers;

        @Override
        public boolean canRenderOnFire() {
            return true;
        }

        @Override
        public boolean canRiderInteract() {
            return true;
        }

        @Override
        public String getSplashSound() {
            return "random.explode";
        }

        @Override
        public boolean handleWaterMovement() {
            waterAsked++;
            return false;
        }

        @Override
        public int getMaxSafePointTries() {
            return 77;
        }

        @Override
        public boolean allowLeashing() {
            return false;
        }

        @Override
        public void collideWithNearbyEntities() {
            pushes++;
        }

        @Override
        public void setRevengeTarget(EntityLivingBase attacker) {
            attackers++;
        }
    }

    /** Lights itself, and lava is nothing to it. */
    public static class Ember extends Plain {
        public boolean shy;

        @Override
        public boolean getCanSpawnHere() {
            return !shy;
        }

        @Override
        public int getBrightnessForRender(float partial) {
            return (int) (partial * 100);
        }

        @Override
        public boolean handleLavaMovement() {
            return super.handleLavaMovement() && false;
        }
    }

    /** Says nothing of its light: the game's blaze glows. */
    public static class Torch extends legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityBlaze {
        public Torch() {
            super((World) null);
        }
    }

    /** Copies the game's method: writes the inWater field and answers what it held before. */
    public static class Pirate extends Plain {
        public boolean wet;
        public java.util.List<Boolean> asked;

        @Override
        public boolean handleWaterMovement() {
            boolean before = mcc$get$inWater(this);
            mcc$set$inWater(this, wet);
            asked = java.util.List.of(isInWater());
            return before;
        }
    }

    /** Jumps its own way. */
    public static class Leaper extends Plain {
        public int jumps;

        @Override
        public void jump() {
            jumps++;
        }
    }

    /** Answers true and leaves the field alone. */
    public static class SaysWet extends Plain {
        @Override
        public boolean handleWaterMovement() {
            return true;
        }
    }

    /** Counts who hurt it, and keeps it. */
    public static class Grudge extends Plain {
        public int attackers;

        @Override
        public void setRevengeTarget(EntityLivingBase attacker) {
            attackers++;
            super.setRevengeTarget(attacker);
        }
    }

    /** Hurts alike on every difficulty. */
    public static class Fair extends DamageSource {
        public Fair() {
            super("fair");
        }

        @Override
        public boolean isDifficultyScaled() {
            return false;
        }
    }

    /** Hurts more on hard, like a mob's hit. */
    public static class Unfair extends DamageSource {
        public Unfair() {
            super("unfair");
        }

        @Override
        public boolean isDifficultyScaled() {
            return true;
        }
    }

    /** Eternal day over one biome of its own. */
    public static class SunnyProvider extends legacyconnector.v1_7_10.net.minecraft.world.WorldProviderSurface {
        public BiomeGenBase biome;

        @Override
        public boolean isDaytime() {
            return true;
        }

        @Override
        public BiomeGenBase getBiomeGenForCoords(int x, int z) {
            return x < 0 ? null : biome;
        }
    }

    /** Answers from the chunk's biome array as vanilla's own body did, and from the chunk manager for a column without one. */
    public static class ChunkReadingProvider extends legacyconnector.v1_7_10.net.minecraft.world.WorldProviderSurface {
        public legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk chunk;

        @Override
        public BiomeGenBase getBiomeGenForCoords(int x, int z) {
            if (x < 0) return new legacyconnector.v1_7_10.net.minecraft.world.biome.WorldChunkManager.WorldView(worldObj).getBiomeGenAt(x, z);
            if (x > 15) return chunk.getBiomeGenForWorldCoords(x & 15, z & 15, null);
            return BiomeGenBase.getBiomeGenArray()[chunk.getBiomeArray()[z << 4 | x] & 255];
        }
    }

    /** A world whose own answer is always the desert. */
    public static class DesertWorld extends legacyconnector.v1_7_10.net.minecraft.world.World {
        public DesertWorld() {
            super((net.minecraft.world.level.LevelAccessor) null);
        }

        @Override
        public BiomeGenBase getBiomeGenForCoordsBody(int x, int z) {
            return BiomeGenBase.desert;
        }
    }

    /** Clouds above the mountains. */
    public static class HighClouds extends legacyconnector.v1_7_10.net.minecraft.world.WorldType {
        public HighClouds() {
            super("high");
        }

        @Override
        public float getCloudHeight() {
            return 200;
        }
    }
}
