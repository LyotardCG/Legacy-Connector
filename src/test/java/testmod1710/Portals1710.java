package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.world.Teleporter;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.WorldServer;

/** What a 1.7.10 mod makes of the game's teleporter and portal. */
public final class Portals1710 {
    private Portals1710() {}

    /** A 1.2.5 mod's teleporter, which has the old hooks only. */
    public static class Old extends Teleporter {
        public int asked;

        public Old(WorldServer world) {
            super(world);
        }

        @Override
        public boolean mcc125$findNetherPortal(World world, Entity entity) {
            asked++;
            return true;
        }
    }

    public static class Walker extends Animals1710.Cow {
        public Walker(World world) {
            super(world);
        }

        public Walker facing(int direction) {
            teleportDirection = direction;
            return this;
        }
    }
}
