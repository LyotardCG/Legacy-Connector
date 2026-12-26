package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A 1.12.2 mod's mob that went through a portal. */
public final class Portals1122 {
    private Portals1122() {}

    public static class Walker extends Monsters1122.Zombie {
        public Walker(World world) {
            super(world);
        }

        public Walker facing(EnumFacing direction) {
            teleportDirection = direction;
            return this;
        }
    }
}
