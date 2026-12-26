package legacyconnector.v1_6_4.net.minecraft.src;

import java.util.Set;
import org.kylebeep.legacyconnector.v1_6_4.bridge.PlayerHooks;

/**
 * The player hook API of 1.0 to 1.4.7 (server; the server builds before 1.3 name it PlayerAPI too): add-ons register a {@link ServerPlayerBase} class under an id, and each player gets an object of it. The callbacks run through
 * {@link PlayerHooks}.
 */
public final class ServerPlayerAPI {
    final legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP player;

    /** For the layer: the API object of one player, which the bases are constructed with. */
    public ServerPlayerAPI(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP player) {
        this.player = player;
    }

    public static void register(String id, Class<?> baseClass) {
        PlayerHooks.register(PlayerHooks.Side.SERVER, id, baseClass);
    }

    public static boolean unregister(String id) {
        return PlayerHooks.unregister(PlayerHooks.Side.SERVER, id);
    }

    public static Set<String> getRegisteredIds() {
        return PlayerHooks.ids(PlayerHooks.Side.SERVER);
    }
}
