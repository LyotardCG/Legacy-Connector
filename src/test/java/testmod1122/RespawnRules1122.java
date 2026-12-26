package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;

/** A dimension's own say about respawning in it. */
public class RespawnRules1122 extends WorldProvider {
    private final boolean here;
    private final int instead;

    public RespawnRules1122(boolean here, int instead) {
        this.here = here;
        this.instead = instead;
    }

    @Override
    public boolean canRespawnHere() {
        return here;
    }

    @Override
    public int getRespawnDimension(EntityPlayerMP player) {
        return instead;
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.world.DimensionType getDimensionType() {
        return legacyconnector.v1_12_2.net.minecraft.world.DimensionType.OVERWORLD;
    }
}
