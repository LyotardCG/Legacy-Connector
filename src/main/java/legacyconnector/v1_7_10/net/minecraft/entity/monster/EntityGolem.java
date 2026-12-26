package legacyconnector.v1_7_10.net.minecraft.entity.monster;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.IAnimals;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Base of golems (iron golem, snow golem, mods' constructs). */
public abstract class EntityGolem extends EntityCreature implements IAnimals {
    /** View of a modern vanilla mob (mods test and cast vanilla mobs against this class). */
    protected EntityGolem(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    public EntityGolem(World world) {
        super(world);
    }

    @Override
    public int getTalkInterval() {
        return 120;
    }

    /** 1.7.10: a golem never despawns. */
    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected String getLivingSound() {
        return "none";
    }

    @Override
    protected String getHurtSound() {
        return "none";
    }

    @Override
    protected String getDeathSound() {
        return "none";
    }
}
