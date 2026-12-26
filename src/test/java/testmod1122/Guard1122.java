package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's mob that sets its own gear drop chances. */
public class Guard1122 extends EntityCreature {
    public Guard1122() {
        super((World) null);
        inventoryArmorDropChances[3] = 0.0F;
    }

    public float[] chances() {
        return inventoryHandsDropChances;
    }

    public float[] worn() {
        return inventoryArmorDropChances;
    }
}
