package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** A crouching player's pose is 2/16 lower; it was taken for a GUI draw, and a mod's own player renderer was not asked. */
class LegacyRenderPlaceTest {
    private static final Vec3 PLAYER = new Vec3(3, -1.62, 4);
    private static final Vec3 CROUCH = new Vec3(0, -0.125, 0);

    private static void place(double y, double drawn, double[] at) {
        assertEquals(1, at[3]);
        assertEquals(3, at[0], 1.0E-6);
        assertEquals(y, at[1], 1.0E-6);
        assertEquals(4, at[2], 1.0E-6);
        assertEquals(drawn, at[4], 1.0E-6);
    }

    @Test
    void aStandingPlayer() {
        place(-1.62, 0, LegacyRenderPlace.find(PLAYER, PLAYER, Vec3.ZERO, true, 0));
    }

    /** The legacy renderer takes the 2/16 off another player itself, so its place is the one without them. */
    @Test
    void aCrouchingPlayer() {
        place(-1.62, -0.125, LegacyRenderPlace.find(PLAYER.add(CROUCH), PLAYER, CROUCH, true, 0));
    }

    @Test
    void theClientsOwnCrouchingPlayer() {
        place(-1.70, -0.045, LegacyRenderPlace.find(PLAYER.add(CROUCH), PLAYER, CROUCH, true, LegacyRenderPlace.OWN_PLAYER_SNEAK));
    }

    /** RenderLivingEvents come after RenderPlayer lowered another player: where the game draws it. */
    @Test
    void theLivingEventsOfACrouchingPlayer() {
        double[] at = LegacyRenderPlace.find(PLAYER.add(CROUCH), PLAYER, CROUCH, true, 0);
        place(-1.745, 0, LegacyRenderPlace.lowered(at, LegacyRenderPlace.OTHER_PLAYER_SNEAK));
        assertEquals(0, LegacyRenderPlace.lowered(new double[4], LegacyRenderPlace.OTHER_PLAYER_SNEAK)[1]);
    }

    /** Another mod draws a crouching player without the renderer's offset. */
    @Test
    void aCrouchingPlayerDrawnAtItsPlace() {
        place(-1.62, 0, LegacyRenderPlace.find(PLAYER, PLAYER, CROUCH, true, 0));
    }

    @Test
    void anotherEntityStaysWhereItIsDrawn() {
        Vec3 offset = new Vec3(0, -0.5, 0);
        place(-2.12, 0, LegacyRenderPlace.find(PLAYER.add(offset), PLAYER, offset, false, 0));
    }

    @Test
    void theInventorysPlayerIsNoWorldDraw() {
        assertEquals(0, LegacyRenderPlace.find(new Vec3(50, 70, 50), PLAYER, CROUCH, true, LegacyRenderPlace.OWN_PLAYER_SNEAK)[3]);
    }
}
