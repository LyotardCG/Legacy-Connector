package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;

/** Mounts of a mod, for DismountInWaterTest; made without their constructors. */
public final class WaterMounts1710 {
    /** Says nothing about water. */
    public static class Pony extends legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature {
        public Pony() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }
    }

    /** Stays with its rider. */
    public static class SeaPony extends Pony {
        @Override
        public boolean shouldDismountInWater(Entity rider) {
            return false;
        }
    }

    private WaterMounts1710() {}
}
