package legacyconnector.v1_6_4.net.minecraft.src;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer;
import org.kylebeep.legacyconnector.v1_6_4.bridge.RenderPlayerHooks;

/**
 * The player renderer half of the 1.3 to 1.4.7 player hook API: add-ons register a {@link RenderPlayerBase} class under an id. How its
 * callbacks take part in the modern game's drawing of players: {@link RenderPlayerHooks}.
 */
public final class RenderPlayerAPI {
    final RenderPlayer renderPlayer;

    /** For the layer: the API object of the legacy player renderer, which the bases are constructed with. */
    public RenderPlayerAPI(RenderPlayer renderPlayer) {
        this.renderPlayer = renderPlayer;
    }

    public static void register(String id, Class<?> baseClass) {
        RenderPlayerHooks.register(id, baseClass);
    }
}
