package legacyconnector.v1_6_4.net.minecraft.src;

import java.util.Set;
import org.kylebeep.legacyconnector.v1_6_4.bridge.PlayerHooks;

/**
 * The player hook API of 1.0 to 1.4.7 (client): add-ons register a {@link PlayerBase} class under an id, and each player gets an object of it. The callbacks run through
 * {@link PlayerHooks}.
 */
public final class PlayerAPI {
    final legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP player;

    /** For the layer: the API object of one player, which the bases are constructed with. */
    public PlayerAPI(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP player) {
        this.player = player;
    }

    public static void register(String id, Class<?> baseClass) {
        PlayerHooks.register(PlayerHooks.Side.CLIENT, id, baseClass);
    }

    public static boolean unregister(String id) {
        return PlayerHooks.unregister(PlayerHooks.Side.CLIENT, id);
    }

    public static Set<String> getRegisteredIds() {
        return PlayerHooks.ids(PlayerHooks.Side.CLIENT);
    }
}
