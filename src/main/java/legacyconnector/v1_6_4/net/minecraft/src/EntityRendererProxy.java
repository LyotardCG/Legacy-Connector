package legacyconnector.v1_6_4.net.minecraft.src;

import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.EntityRenderer;

/**
 * ModLoader's {@code EntityRendererProxy} (1.2.5 to 1.5.2, default package in a reobfuscated jar): the renderer ModLoader put in the game's place, which mods
 * extend to draw their own rain or to move the camera around the frame. Read from the real classes ({@code javap -c}): the constructor hands the game to the
 * renderer's and keeps it, {@code updateCameraAndRender} calls the renderer's. ModLoader's own (1.2.5, 1.4.7, 1.5.2) also ran {@code ModLoader.onTick} after it;
 * FML's (1.4.7, 1.5.2) does not, and here the tick registry runs those hooks once per frame already, so a second call would run them twice.
 */
public class EntityRendererProxy extends EntityRenderer {
    public static final String fmlMarker = "This is an FML marker";
    private Minecraft game;

    public EntityRendererProxy(Minecraft game) {
        super(game);
        this.game = game;
    }

    @Override
    public void updateCameraAndRender(float partialTicks) {
        super.updateCameraAndRender(partialTicks);
    }
}
