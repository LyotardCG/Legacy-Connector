package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;

/** Mod entities (outside the layer's packages) with their own {@code removePassenger}, for RemovePassenger1122Test. */
public final class Mounts1122 {
    private Mounts1122() {}

    /** Does something when a rider leaves and lets the default take it off. */
    public static class Kite extends Entity {
        public int removed;

        public Kite(net.minecraft.world.entity.Entity modern) {
            super(modern);
        }

        @Override
        public double getYOffset() {
            return -1.0D;
        }

        @Override
        public void removePassenger(Entity passenger) {
            super.removePassenger(passenger);
            removed++;
        }
    }

    /** Forgets the default. */
    public static class Sticky extends Entity {
        public Sticky(net.minecraft.world.entity.Entity modern) {
            super(modern);
        }

        @Override
        public void removePassenger(Entity passenger) {
        }
    }
}
