package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;

/** A mod's mob that changes how it moves through water and that beats its wings; made without its constructor. */
public class HookMob extends EntityCreature {
    public HookMob() {
        super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
    }

    @Override
    public float getWaterSlowDown() {
        return 0.96F;
    }

    @Override
    public SoundEvent getSwimSound() {
        return null;
    }

    @Override
    public boolean makeFlySound() {
        return true;
    }

    @Override
    public float playFlySound(float distance) {
        return distance + 3.0F;
    }
}
