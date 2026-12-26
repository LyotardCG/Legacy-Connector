package legacyconnector.v1_7_10.net.minecraft.entity.player;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.client.entity.EntityOtherPlayerMP;
import org.junit.jupiter.api.Test;

/** Forge 1.7.10's eyeHeight field starts from a default that differs by the side the player is on. */
class EyeHeightDefault1710Test {
    private static <T extends EntityPlayer> T bare(Class<T> type) throws Exception {
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        T player = type.cast(((sun.misc.Unsafe) f.get(null)).allocateInstance(type));
        player.mcc$eyeHeightOverride = Float.NaN;
        return player;
    }

    @Test
    void fieldStartsFromTheSidesDefault() throws Exception {
        assertEquals(1.62F, EntityPlayer.mcc$get$eyeHeight(bare(EntityPlayerMP.class)));
        assertEquals(1.82F, EntityPlayer.mcc$get$eyeHeight(bare(EntityOtherPlayerMP.class)));
    }

    @Test
    void readThenWriteChangesByWhatTheModAdded() throws Exception {
        EntityPlayerMP p = bare(EntityPlayerMP.class);
        EntityPlayer.mcc$set$eyeHeight(p, EntityPlayer.mcc$get$eyeHeight(p) - 1.0F);
        assertEquals(-1.0F, p.mcc$eyeHeightOverride - p.getDefaultEyeHeight(), 1.0E-5F);
    }
}
