package org.kylebeep.legacyconnector.v1_7_10.client;

import net.minecraft.world.phys.Vec3;

/**
 * Where 1.7.10 had an entity whose modern render event carries a pose, relative to the camera. The game moves the pose by the renderer's own offset
 * ({@code EntityRenderer.getRenderOffset}) before the event: a crouching player stands 2/16 lower, a teleporting shulker between two places. Without
 * that offset a crouching player was taken for a player in a GUI, and a mod's own player renderer was skipped: the player got the plain skin back.
 */
public final class LegacyRenderPlace {
    /** 1.7.10 let the client's own player sink while it sneaks: {@code EntityPlayerSP.onLivingUpdate} sets ySize to 0.2, {@code Entity.moveEntity} takes 0.4 of it. */
    public static final double OWN_PLAYER_SNEAK = 0.2F * 0.4F;
    /** What {@code RenderPlayer.doRender} takes off another sneaking player, before {@code RendererLivingEntity.doRender} posts the RenderLivingEvents. */
    public static final double OTHER_PLAYER_SNEAK = 0.125;
    private static final double NEAR = 0.05;

    private LegacyRenderPlace() {}

    /**
     * {@code {x, y, z, 1, drawn}}: a player's place without the offset and {@code sink} lower, another entity's as it is drawn; {@code drawn} is how far from y the
     * game itself draws. {@code {0, 0, 0, 0}} when the pose is neither at the entity nor at its offset place (the inventory's player, a model preview).
     *
     * @param pose the pose's translation
     * @param entity the entity's interpolated position relative to the camera
     */
    public static double[] find(Vec3 pose, Vec3 entity, Vec3 offset, boolean player, double sink) {
        Vec3 unmoved = pose.subtract(offset);
        if (near(unmoved, entity)) {
            if (!player) return at(pose, 0);
            return at(unmoved, sink, pose.y - unmoved.y);
        }
        return near(pose, entity) ? player ? at(pose, sink, 0) : at(pose, 0) : new double[4];
    }

    /** The place {@code lower} further down; one that is not in the world stays. */
    public static double[] lowered(double[] at, double lower) {
        return at[3] == 0 ? at : new double[] {at[0], at[1] - lower, at[2], 1, at[4] + lower};
    }

    private static double[] at(Vec3 place, double drawn) {
        return new double[] {place.x, place.y, place.z, 1, drawn};
    }

    private static double[] at(Vec3 place, double sink, double moved) {
        return new double[] {place.x, place.y - sink, place.z, 1, moved + sink};
    }

    private static boolean near(Vec3 a, Vec3 b) {
        return Math.abs(a.x - b.x) < NEAR && Math.abs(a.y - b.y) < NEAR && Math.abs(a.z - b.z) < NEAR;
    }
}
