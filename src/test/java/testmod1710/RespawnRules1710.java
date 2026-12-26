package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;

/** A dimension's own say about respawning in it. */
public class RespawnRules1710 extends WorldProvider {
    private final boolean here;
    private final int instead;

    public RespawnRules1710(boolean here, int instead) {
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
    public String getDimensionName() {
        return "rules";
    }
}
