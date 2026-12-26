package legacyconnector.v1_12_2.net.minecraft.entity.monster;

import static org.kylebeep.legacyconnector.v1_12_2.entity.Sounds1122.legacy;

import legacyconnector.v1_12_2.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataParameter;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataSerializers;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.storage.loot.LootTableList;
import legacyconnector.v1_12_2.net.minecraftforge.common.ForgeHooks;
import net.minecraft.sounds.SoundEvents;

/** 1.12.2 magma cube: a fire-immune slime of the Nether. */
public class EntityMagmaCube extends EntitySlime {
    public EntityMagmaCube(World world) {
        super(world);
        setSize(0.51000005F, 0.51000005F);
    }

    protected EntityMagmaCube(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    protected net.minecraft.world.entity.monster.MagmaCube mcc$self() {
        return mcc$entity instanceof net.minecraft.world.entity.monster.MagmaCube m ? m : null;
    }

    @Override
    public boolean mcc$answers(String method) {
        return method.equals("handleJumpLava") || super.mcc$answers(method);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.20000000298023224D);
    }

    /** The light, the ground and the biome do not matter to it. */
    @Override
    public boolean getCanSpawnHere() {
        return !mcc$peaceful();
    }

    @Override
    public void setSlimeSize(int size, boolean resetHealth) {
        super.setSlimeSize(size, resetHealth);
        if (mcc$self() != null) return; // the game's cube set its armor itself
        var armor = getEntityAttribute(SharedMonsterAttributes.ARMOR);
        if (armor != null) armor.setBaseValue(size * 3);
    }

    /** It glows. */
    @Override
    public int getBrightnessForRender() {
        return 15728880;
    }

    @Override
    public float getBrightness() {
        return 1.0F;
    }

    @Override
    protected EnumParticleTypes getParticleType() {
        return EnumParticleTypes.FLAME;
    }

    @Override
    public boolean isBurning() {
        return false;
    }

    /** Magma cubes wait four times as long as slimes between two jumps. */
    @Override
    protected int getJumpDelay() {
        return super.getJumpDelay() * 4;
    }

    /** The body settles slower than a slime's. */
    @Override
    protected void alterSquishAmount() {
        mcc$set$squishAmount(this, mcc$get$squishAmount(this) * 0.9F);
    }

    /** Higher the bigger it is. */
    @Override
    protected void jump() {
        mcc$set$motionY(this, 0.42F + getSlimeSize() * 0.1F);
        mcc$set$isAirBorne(this, true);
        ForgeHooks.onLivingJump(this);
    }

    @Override
    protected void handleJumpLava() {
        mcc$set$motionY(this, 0.22F + getSlimeSize() * 0.05F);
        mcc$set$isAirBorne(this, true);
    }

    @Override
    public void fall(float distance, float damageMultiplier) {
    }

    /** The smallest hurts too. */
    @Override
    protected boolean canDamagePlayer() {
        return true;
    }

    @Override
    protected SoundEvent getJumpSound() {
        return legacy(SoundEvents.MAGMA_CUBE_JUMP);
    }

    @Override
    protected SoundEvent getSquishSound() {
        return legacy(isSmallSlime() ? SoundEvents.MAGMA_CUBE_SQUISH_SMALL : SoundEvents.MAGMA_CUBE_SQUISH);
    }

    @Override
    public boolean isImmuneToFire() {
        return true;
    }

    @Override
    protected EntitySlime createInstance() {
        return new EntityMagmaCube(mcc$get$world(this));
    }

    @Override
    protected int getAttackStrength() {
        return super.getAttackStrength() + 2;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return legacy(isSmallSlime() ? SoundEvents.MAGMA_CUBE_HURT_SMALL : SoundEvents.MAGMA_CUBE_HURT);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return legacy(isSmallSlime() ? SoundEvents.MAGMA_CUBE_DEATH_SMALL : SoundEvents.MAGMA_CUBE_DEATH);
    }

    @Override
    protected ResourceLocation getLootTable() {
        return isSmallSlime() ? LootTableList.EMPTY : LootTableList.ENTITIES_MAGMA_CUBE;
    }
}
