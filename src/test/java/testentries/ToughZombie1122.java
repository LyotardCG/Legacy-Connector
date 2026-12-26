package testentries;

import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's mob (outside the layer's packages, whose classes do not count as overriding) with an armour rule of its own. */
public class ToughZombie1122 extends EntityZombie {
    public ToughZombie1122() {
        super((World) null);
    }

    @Override
    public float applyArmorCalculations(DamageSource source, float amount) {
        throw new AssertionError("asked a second time");
    }
}
