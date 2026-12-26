package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityArmorStand;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityMob;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityPigZombie;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityCow;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Mobs near a bed and a coat rack, as mods write them. */
public final class WatchfulMobs1122 {
    private WatchfulMobs1122() {}

    public static class Brute extends EntityMob {
        public Brute(World world) { super(world); }
    }

    public static class Sleepy extends EntityMob {
        public Sleepy(World world) { super(world); }
        @Override public boolean isPreventingPlayerRest(EntityPlayer player) { return false; }
    }

    public static class Pigman extends EntityPigZombie {
        public boolean angry;
        public Pigman(World world) { super(world); }
        @Override public boolean isAngry() { return angry; }
    }

    public static class Herd extends EntityCow {
        public Herd(World world) { super(world); }
    }

    public static class Rack extends EntityArmorStand {
        public Rack(World world) { super(world); }
    }

    public static class SplashRack extends EntityArmorStand {
        public SplashRack(World world) { super(world); }
        @Override public boolean canBeHitWithPotion() { return true; }
    }

    /** A world of a mod's own, behind which no level of the game stands: one chunk exists. */
    public static class OwnWorld extends World {
        protected OwnWorld() { super((net.minecraft.world.level.LevelAccessor) null); }
        @Override public boolean isChunkLoaded(int x, int z, boolean allowEmpty) { return x == 1 && z == -1; }
    }
}
