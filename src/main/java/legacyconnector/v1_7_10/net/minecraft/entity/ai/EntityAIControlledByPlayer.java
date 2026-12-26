package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockSlab;
import legacyconnector.v1_7_10.net.minecraft.block.BlockStairs;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.PlayerCapabilities;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathFinder;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathPoint;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/**
 * A mount the rider steers (pigs with a carrot on a stick, mods' rideable mobs): it turns towards where the player looks and walks
 * with a speed that builds up to {@code maxSpeed}; {@link #boostSpeed} gives a short burst.
 */
public class EntityAIControlledByPlayer extends EntityAIBase {
    private final EntityLiving thisEntity;
    private final float maxSpeed;
    private float currentSpeed;
    private boolean speedBoosted;
    private int speedBoostTime;
    private int maxSpeedBoostTime;

    public EntityAIControlledByPlayer(EntityLiving entity, float maxSpeed) {
        this.thisEntity = entity;
        this.maxSpeed = maxSpeed;
        setMutexBits(7);
    }

    @Override
    public void startExecuting() {
        currentSpeed = 0.0F;
    }

    @Override
    public void resetTask() {
        speedBoosted = false;
        currentSpeed = 0.0F;
    }

    @Override
    public boolean shouldExecute() {
        return thisEntity.isEntityAlive() && Entity.mcc$get$riddenByEntity(thisEntity) instanceof EntityPlayer && (speedBoosted || thisEntity.canBeSteered());
    }

    @Override
    public void updateTask() {
        if (!(Entity.mcc$get$riddenByEntity(thisEntity) instanceof EntityPlayer player)) return;
        float turn = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(Entity.mcc$get$rotationYaw(player) - Entity.mcc$get$rotationYaw(thisEntity)) * 0.5F, -5.0F, 5.0F);
        Entity.mcc$set$rotationYaw(thisEntity, MathHelper.wrapAngleTo180_float(Entity.mcc$get$rotationYaw(thisEntity) + turn));
        if (currentSpeed < maxSpeed) currentSpeed += (maxSpeed - currentSpeed) * 0.01F;
        if (currentSpeed > maxSpeed) currentSpeed = maxSpeed;
        float speed = currentSpeed;
        if (speedBoosted) {
            if (speedBoostTime++ > maxSpeedBoostTime) speedBoosted = false;
            speed += speed * 1.15F * MathHelper.sin((float) speedBoostTime / (float) maxSpeedBoostTime * (float) Math.PI);
        }
        jumpUpAStep(player, speed);
        wearTheStick(player);
        thisEntity.moveEntityWithHeading(0.0F, speed);
    }

    /** Jumps when the block it is about to enter is a step up with room above both, unless it stands on stairs or a slab. */
    private void jumpUpAStep(EntityPlayer player, float speed) {
        World world = Entity.mcc$get$worldObj(thisEntity);
        int x = MathHelper.floor_double(Entity.mcc$get$posX(thisEntity)), y = MathHelper.floor_double(Entity.mcc$get$posY(thisEntity)),
                z = MathHelper.floor_double(Entity.mcc$get$posZ(thisEntity));
        float slip = Entity.mcc$get$onGround(thisEntity) ? world.getBlock(x, y - 1, z).slipperiness * 0.91F : 0.91F;
        float reach = speed * (thisEntity.getAIMoveSpeed() * (0.16277136F / (slip * slip * slip)) / Math.max(speed, 1.0F));
        float yaw = Entity.mcc$get$rotationYaw(thisEntity) * (float) Math.PI / 180.0F, half = Entity.mcc$get$width(thisEntity) / 2.0F;
        float dx = -(reach * MathHelper.sin(yaw)), dz = reach * MathHelper.cos(yaw);
        if (MathHelper.abs(dx) > MathHelper.abs(dz)) {
            dx += dx < 0.0F ? -half : dx > 0.0F ? half : 0.0F;
            dz = 0.0F;
        } else {
            dx = 0.0F;
            dz += dz < 0.0F ? -half : dz > 0.0F ? half : 0.0F;
        }
        int nx = MathHelper.floor_double(Entity.mcc$get$posX(thisEntity) + dx), nz = MathHelper.floor_double(Entity.mcc$get$posZ(thisEntity) + dz);
        if (nx == x && nz == z) return;
        Block at = world.getBlock(x, y, z);
        if (isStairOrSlab(at) || at.getMaterial() == Material.air && isStairOrSlab(world.getBlock(x, y - 1, z))) return;
        int wide = MathHelper.floor_float(Entity.mcc$get$width(thisEntity) + 1.0F);
        PathPoint size = new PathPoint(wide, MathHelper.floor_float(Entity.mcc$get$height(thisEntity) + Entity.mcc$get$height(player) + 1.0F), wide);
        if (PathFinder.canEntityStandAt(thisEntity, nx, y, nz, size, false, false, true) == 0
                && PathFinder.canEntityStandAt(thisEntity, x, y + 1, z, size, false, false, true) == 1
                && PathFinder.canEntityStandAt(thisEntity, nx, y + 1, nz, size, false, false, true) == 1) {
            thisEntity.getJumpHelper().setJumping();
        }
    }

    private static boolean isStairOrSlab(Block block) {
        return block.getRenderType() == 10 || block instanceof BlockStairs || block instanceof BlockSlab;
    }

    /** At half speed and more the carrot on a stick wears out now and then, and leaves the rod. */
    private void wearTheStick(EntityPlayer player) {
        if (PlayerCapabilities.mcc$get$isCreativeMode(player.capabilities) || currentSpeed < maxSpeed * 0.5F || thisEntity.getRNG().nextFloat() >= 0.006F || speedBoosted) return;
        ItemStack held = player.getHeldItem();
        if (held == null || held.getItem() != Items.carrot_on_a_stick) return;
        held.damageItem(1, player);
        if (ItemStack.mcc$get$stackSize(held) != 0) return;
        ItemStack rod = new ItemStack(Items.fishing_rod);
        rod.setTagCompound(ItemStack.mcc$get$stackTagCompound(held));
        player.inventory.setInventorySlotContents(InventoryPlayer.mcc$get$currentItem(player.inventory), rod);
    }

    public boolean isControlledByPlayer() {
        return !isSpeedBoosted() && currentSpeed > maxSpeed * 0.3F;
    }

    public boolean isSpeedBoosted() {
        return speedBoosted;
    }

    /** Starts a speed burst of 140 to 980 ticks. */
    public void boostSpeed() {
        speedBoosted = true;
        speedBoostTime = 0;
        maxSpeedBoostTime = thisEntity.getRNG().nextInt(841) + 140;
    }
}
