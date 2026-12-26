package legacyconnector.v1_6_4.facade.net.minecraft.client.entity;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;

/**
 * Facade of the 1.7.10 shim's {@code EntityPlayerSP} for 1.0 to 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated.
 *
 * <p>The members the client player class had once the player hook API of those versions replaced it, which its add-ons call on the player itself: accessors of
 * protected fields and {@code super...} calls, the player's own behaviour without the hooks. The hooks themselves ({@code PlayerBase}
 * callbacks) run through {@code PlayerHooks}.
 */
public final class EntityPlayerSP {
    private EntityPlayerSP() {}

    /** The add-on's object registered under the id for this player, or null. */
    public static legacyconnector.v1_6_4.net.minecraft.src.PlayerBase getPlayerBase(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self, String id) {
        return (legacyconnector.v1_6_4.net.minecraft.src.PlayerBase) org.kylebeep.legacyconnector.v1_6_4.bridge.PlayerHooks.base(
                org.kylebeep.legacyconnector.v1_6_4.bridge.PlayerHooks.Side.CLIENT, self, id);
    }

    public static legacyconnector.v1_7_10.net.minecraft.client.Minecraft getMcField(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self) {
        return legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft();
    }

    public static Random getRandField(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self) {
        return self.rand;
    }

    public static boolean getSleepingField(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self) {
        return self.isPlayerSleeping();
    }

    /** What a cobweb leaves on an entity for its next move: the slowdown 1.7.10's {@code isInWeb} stood for. */
    private static final net.minecraft.world.phys.Vec3 WEB = new net.minecraft.world.phys.Vec3(0.25, 0.05F, 0.25);

    /**
     * Whether the player's next move is slowed by a cobweb (1.4.7 set the flag when the box touched one and cleared it with the next move). Other blocks slow
     * through the same modern value (sweet berries, powder snow): those are no web.
     */
    public static boolean getIsInWebField(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self) {
        var player = self.mcc$entity;
        if (player == null || player.stuckSpeedMultiplier.lengthSqr() <= 1.0E-7) return false;
        return player.stuckSpeedMultiplier.equals(WEB) || player.level().getBlockStates(player.getBoundingBox()).anyMatch(s -> s.is(net.minecraft.world.level.block.Blocks.COBWEB));
    }

    /** {@code isInWeb = value}: false lets the next move ignore the web the player stands in, true slows it as a web does. */
    public static void setIsInWebField(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self, boolean inWeb) {
        var player = self.mcc$entity;
        if (player == null) return;
        if (!inWeb) player.stuckSpeedMultiplier = net.minecraft.world.phys.Vec3.ZERO;
        else if (player.stuckSpeedMultiplier.lengthSqr() <= 1.0E-7) player.stuckSpeedMultiplier = WEB;
    }

    public static boolean getIsJumpingField(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self) {
        return EntityLivingBase.mcc$get$isJumping(self);
    }

    public static void setIsJumpingField(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self, boolean jumping) {
        EntityLivingBase.mcc$set$isJumping(self, jumping);
    }

    public static void setMoveForwardField(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self, float forward) {
        EntityLivingBase.mcc$set$moveForward(self, forward);
    }

    public static void setMoveStrafingField(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self, float strafing) {
        EntityLivingBase.mcc$set$moveStrafing(self, strafing);
    }

    public static void superMoveEntity(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self, double x, double y, double z) {
        self.moveEntity(x, y, z);
    }

    public static legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer.EnumStatus superSleepInBedAt(
            legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self, int x, int y, int z) {
        return self.sleepInBedAt(x, y, z);
    }

    public static float superGetEntityBrightness(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self, float partialTicks) {
        return self.getBrightness(partialTicks);
    }

    public static int superGetEntityBrightnessForRender(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self, float partialTicks) {
        return self.getBrightnessForRender(partialTicks);
    }

    public static boolean superIsInsideOfMaterial(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self,
            legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        return self.isInsideOfMaterial(material);
    }

    public static void superUpdateEntityActionState(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP self) {
        self.updateEntityActionState();
    }
}
