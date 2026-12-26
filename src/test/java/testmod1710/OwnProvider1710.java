package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;

/** A mod's world provider for a world it builds itself. */
public class OwnProvider1710 extends WorldProvider {
    @Override
    public String getDimensionName() {
        return "Ship";
    }
}
