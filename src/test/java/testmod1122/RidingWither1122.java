package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityWither;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's wither that says itself that it may ride. */
public class RidingWither1122 extends EntityWither {
    public RidingWither1122(World world) {
        super(world);
    }

    @Override
    public boolean canBeRidden(Entity vehicle) {
        return true;
    }
}
