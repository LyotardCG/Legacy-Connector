package legacyconnector.v1_6_4.net.minecraft.src;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer;
import org.kylebeep.legacyconnector.v1_6_4.bridge.RenderPlayerHooks;

/** An add-on's object for the player renderer ({@link RenderPlayerAPI}). */
public abstract class RenderPlayerBase {
    protected final RenderPlayer renderPlayer;

    public RenderPlayerBase(RenderPlayerAPI renderPlayerAPI) {
        this.renderPlayer = renderPlayerAPI.renderPlayer;
    }

    public void beforeRenderSpecials(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, float partialTicks) {}

    /** The override registered before this one; the game's own layers (held item, cape) unless the modern renderer has drawn them. */
    public void renderSpecials(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, float partialTicks) {
        RenderPlayerHooks.nextSpecials(renderPlayer, this, player, partialTicks);
    }

    public void afterRenderSpecials(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, float partialTicks) {}

    /** Called when every add-on's object is about to be made for the renderer, and once all are. */
    public void beforeLocalConstructing() {}

    public void afterLocalConstructing() {}

    /** Draws the player; without an override the add-on registered before, at last the renderer itself. So do the four below. */
    public void renderPlayer(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, double x, double y, double z, float yaw, float partialTicks) {
        RenderPlayerHooks.nextPlayer(renderPlayer, this, player, x, y, z, yaw, partialTicks);
    }

    /** Turns the model: body yaw, lying in a bed, falling over. */
    public void rotatePlayer(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, float age, float bodyYaw, float partialTicks) {
        RenderPlayerHooks.nextRotate(renderPlayer, this, player, age, bodyYaw, partialTicks);
    }

    /** Moves the model to the player's place. */
    public void renderPlayerSleep(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, double x, double y, double z) {
        RenderPlayerHooks.nextPlace(renderPlayer, this, player, x, y, z);
    }

    /** Draws the name over the player. */
    public void renderName(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, double x, double y, double z) {
        RenderPlayerHooks.nextName(renderPlayer, this, player, x, y, z);
    }

    /** Draws the bare arm of first person. */
    public void drawFirstPersonHand(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player) {
        RenderPlayerHooks.nextHand(renderPlayer, this, player);
    }
}
