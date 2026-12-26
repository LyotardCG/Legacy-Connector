package legacyconnector.v1_6_4.facade.net.minecraft.entity.player;

import legacyconnector.v1_6_4.net.minecraft.src.ServerPlayerBase;
import org.kylebeep.legacyconnector.v1_6_4.bridge.PlayerHooks;

/** Facade of the 1.7.10 shim's {@code EntityPlayerMP} for 1.0 to 1.6.4 mods: what the player hook API added to the class. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class EntityPlayerMP {
    private EntityPlayerMP() {}

    /** The add-on's object registered under the id for this player, or null. */
    public static ServerPlayerBase getServerPlayerBase(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP self, String id) {
        return (ServerPlayerBase) PlayerHooks.base(PlayerHooks.Side.SERVER, self, id);
    }

    /** The name of the server builds before 1.3. */
    public static ServerPlayerBase getPlayerBase(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP self, String id) {
        return getServerPlayerBase(self, id);
    }
}
