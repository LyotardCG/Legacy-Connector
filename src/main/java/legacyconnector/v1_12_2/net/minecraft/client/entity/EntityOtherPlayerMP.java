package legacyconnector.v1_12_2.net.minecraft.client.entity;

/** Another player as the client sees it. */
public class EntityOtherPlayerMP extends AbstractClientPlayer {
    public EntityOtherPlayerMP(net.minecraft.world.entity.player.Player modern) {
        super(modern);
    }

    /** A player a mod makes on the client (a fake player drawn in a screen or the world). */
    public EntityOtherPlayerMP(legacyconnector.v1_12_2.net.minecraft.world.World world, com.mojang.authlib.GameProfile profile) {
        super(world, profile);
    }

    /** Phantom fields: where the server put the player, which it moves to over {@code otherPlayerMPPosRotationIncrements} ticks (the modern player's own). */
    @Deprecated
    private int otherPlayerMPPosRotationIncrements;
    @Deprecated
    private double otherPlayerMPX;
    @Deprecated
    private double otherPlayerMPY;
    @Deprecated
    private double otherPlayerMPZ;
    @Deprecated
    private double otherPlayerMPYaw;
    @Deprecated
    private double otherPlayerMPPitch;

    public static int mcc$get$otherPlayerMPPosRotationIncrements(EntityOtherPlayerMP p) {
        return mcc$get$newPosRotationIncrements(p);
    }

    public static void mcc$set$otherPlayerMPPosRotationIncrements(EntityOtherPlayerMP p, int v) {
        mcc$set$newPosRotationIncrements(p, v);
    }

    public static double mcc$get$otherPlayerMPX(EntityOtherPlayerMP p) {
        return mcc$lerpTarget(p, 0);
    }

    public static void mcc$set$otherPlayerMPX(EntityOtherPlayerMP p, double v) {
        mcc$lerpTarget(p, 0, v);
    }

    public static double mcc$get$otherPlayerMPY(EntityOtherPlayerMP p) {
        return mcc$lerpTarget(p, 1);
    }

    public static void mcc$set$otherPlayerMPY(EntityOtherPlayerMP p, double v) {
        mcc$lerpTarget(p, 1, v);
    }

    public static double mcc$get$otherPlayerMPZ(EntityOtherPlayerMP p) {
        return mcc$lerpTarget(p, 2);
    }

    public static void mcc$set$otherPlayerMPZ(EntityOtherPlayerMP p, double v) {
        mcc$lerpTarget(p, 2, v);
    }

    public static double mcc$get$otherPlayerMPYaw(EntityOtherPlayerMP p) {
        return mcc$lerpTarget(p, 3);
    }

    public static void mcc$set$otherPlayerMPYaw(EntityOtherPlayerMP p, double v) {
        mcc$lerpTarget(p, 3, v);
    }

    public static double mcc$get$otherPlayerMPPitch(EntityOtherPlayerMP p) {
        return mcc$lerpTarget(p, 4);
    }

    public static void mcc$set$otherPlayerMPPitch(EntityOtherPlayerMP p, double v) {
        mcc$lerpTarget(p, 4, v);
    }
}
