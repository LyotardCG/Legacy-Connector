package legacyconnector.v1_6_4.net.minecraft.src;

import org.kylebeep.legacyconnector.core.swap.SwapSlot;
import org.kylebeep.legacyconnector.v1_6_4.bridge.PlayerHooks;

/**
 * An add-on's object for one player ({@link PlayerAPI}): {@code beforeX}, {@code X} (instead of the game's) and {@code afterX} for a player method X. The methods here are
 * what an override's {@code super.X(...)} reaches: the override registered before it, or the game's own code.
 */
public abstract class PlayerBase {
    /** Not final here: a base of a one-world mod goes on with the player of the next world (PlayerHooks). */
    protected legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP player;

    public PlayerBase(PlayerAPI playerAPI) {
        this.player = playerAPI.player;
    }

    public void onUpdate() {
        PlayerHooks.next(this, player, SwapSlot.TICK);
    }

    public void onLivingUpdate() {
        PlayerHooks.next(this, player, SwapSlot.LIVING_UPDATE);
    }

    public void updateRidden() {
        PlayerHooks.next(this, player, SwapSlot.RIDE);
    }

    public void moveEntity(double x, double y, double z) {
        PlayerHooks.next(this, player, SwapSlot.MOVE, x, y, z);
    }

    public void moveEntityWithHeading(float strafe, float forward) {
        PlayerHooks.next(this, player, SwapSlot.TRAVEL, strafe, forward);
    }

    public boolean attackEntityFrom(legacyconnector.v1_7_10.net.minecraft.util.DamageSource source, int amount) {
        return (Boolean) PlayerHooks.next(this, player, SwapSlot.HURT, source, amount);
    }

    public boolean isSneaking() {
        return (Boolean) PlayerHooks.next(this, player, SwapSlot.SNEAKING);
    }

    public boolean isSprinting() {
        return (Boolean) PlayerHooks.next(this, player, SwapSlot.SPRINTING);
    }

    public boolean isEntityInsideOpaqueBlock() {
        return (Boolean) PlayerHooks.next(this, player, SwapSlot.IN_WALL);
    }

    public float getEyeHeight() {
        return (Float) PlayerHooks.next(this, player, SwapSlot.EYE_HEIGHT);
    }

    public void jump() {
        PlayerHooks.next(this, player, SwapSlot.JUMP);
    }

    public boolean isOnLadder() {
        return (Boolean) PlayerHooks.next(this, player, SwapSlot.LADDER);
    }

    public void addExhaustion(float amount) {
        PlayerHooks.next(this, player, SwapSlot.EXHAUSTION, amount);
    }

    public boolean canTriggerWalking() {
        return (Boolean) PlayerHooks.next(this, player, SwapSlot.WALKING);
    }

    public void updateEntityActionState() {
        PlayerHooks.next(this, player, SwapSlot.ACTION_STATE);
    }

    public boolean pushOutOfBlocks(double x, double y, double z) {
        return (Boolean) PlayerHooks.next(this, player, SwapSlot.PUSH_OUT, x, y, z);
    }

    public int getBrightnessForRender(float partialTicks) {
        return (Integer) PlayerHooks.next(this, player, SwapSlot.BRIGHTNESS, partialTicks);
    }

    public int getEntityBrightnessForRender(float partialTicks) {
        return (Integer) PlayerHooks.next(this, player, SwapSlot.BRIGHTNESS, partialTicks);
    }

    public float getCurrentPlayerStrVsBlock(legacyconnector.v1_7_10.net.minecraft.block.Block block) {
        return PlayerHooks.nextSpeed(this, player, block);
    }

    /** For the layer. */
    public final void mcc$setPlayer(legacyconnector.v1_7_10.net.minecraft.client.entity.EntityPlayerSP player) {
        this.player = player;
    }

    // no place in this Minecraft version for an override of these; the player's own answers for the add-on's super calls

    public float getBrightness(float partialTicks) {
        return player.getBrightness(partialTicks);
    }

    public float getEntityBrightness(float partialTicks) {
        return player.getBrightness(partialTicks);
    }

    public boolean isInsideOfMaterial(legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        return player.isInsideOfMaterial(material);
    }

    public legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer.EnumStatus sleepInBedAt(int x, int y, int z) {
        return player.sleepInBedAt(x, y, z);
    }

    // the game saves its own part by itself

    public void writeEntityToNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {}

    public void readEntityFromNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {}
}
