package legacyconnector.v1_12_2.net.minecraft.entity.monster;

import static org.kylebeep.legacyconnector.v1_12_2.entity.Sounds1122.legacy;

import legacyconnector.v1_12_2.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataParameter;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataSerializers;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.sounds.SoundEvents;

/** 1.12.2 endermite: short-lived unless a player spawned it. */
public class EntityEndermite extends EntityMob {
    public EntityEndermite(World world) {
        super(world);
        setSize(0.4F, 0.3F);
        experienceValue = 3;
    }

    protected EntityEndermite(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    protected net.minecraft.world.entity.monster.Endermite mcc$self() {
        return mcc$entity instanceof net.minecraft.world.entity.monster.Endermite m ? m : null;
    }

    private int lifetime;
    private boolean playerSpawned;

    @Override
    protected void initEntityAI() {
        tasks.addTask(1, new legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAISwimming(this));
        tasks.addTask(2, new legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIAttackMelee(this, 1.0D, false));
        tasks.addTask(3, new legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIWanderAvoidWater(this, 1.0D));
        tasks.addTask(7, new legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        tasks.addTask(8, new legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAILookIdle(this));
        targetTasks.addTask(1, new legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIHurtByTarget(this, true));
        targetTasks.addTask(2, new legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAINearestAttackableTarget<>(this, EntityPlayer.class, true));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(8.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.25D);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(2.0D);
    }

    public boolean isSpawnedByPlayer() {
        return playerSpawned;
    }

    /** 1.12: a player-thrown pearl's endermite (endermen hunt it); kept for mods' checks. */
    public void setSpawnedByPlayer(boolean spawnedByPlayer) {
        this.playerSpawned = spawnedByPlayer;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (mcc$hosted() && mcc$get$world(this).isRemote) {
            float width = mcc$get$width(this), height = mcc$get$height(this);
            for (int i = 0; i < 2; ++i) {
                mcc$get$world(this).spawnParticle(legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes.PORTAL, mcc$get$posX(this) + (rand.nextDouble() - 0.5D) * width,
                        mcc$get$posY(this) + rand.nextDouble() * height, mcc$get$posZ(this) + (rand.nextDouble() - 0.5D) * width,
                        (rand.nextDouble() - 0.5D) * 2.0D, -rand.nextDouble(), (rand.nextDouble() - 0.5D) * 2.0D);
            }
        }
        if (mcc$hosted() && mcc$entity != null && !mcc$entity.level().isClientSide() && !isNoDespawnRequired() && ++lifetime >= 2400) setDead();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("Lifetime", lifetime);
        tag.setBoolean("PlayerSpawned", playerSpawned);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        lifetime = tag.getInteger("Lifetime");
        playerSpawned = tag.getBoolean("PlayerSpawned");
    }

    @Override
    public float getEyeHeight() {
        return 0.1F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return legacy(SoundEvents.ENDERMITE_AMBIENT);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return legacy(SoundEvents.ENDERMITE_HURT);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return legacy(SoundEvents.ENDERMITE_DEATH);
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureAttribute getCreatureAttribute() {
        return legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureAttribute.ARTHROPOD;
    }

    @Override
    protected ResourceLocation getLootTable() {
        return new ResourceLocation("minecraft", "entities/endermite");
    }

    @Override
    public void onUpdate() {
        if (mcc$hosted()) mcc$set$renderYawOffset(this, mcc$get$rotationYaw(this));
        super.onUpdate();
    }

    @Override
    public void setRenderYawOffset(float offset) {
        if (mcc$hosted()) mcc$set$rotationYaw(this, offset);
        super.setRenderYawOffset(offset);
    }

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }

    @Override
    protected void playStepSound(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, legacyconnector.v1_12_2.net.minecraft.block.Block block) {
        playSound(legacy(SoundEvents.ENDERMITE_STEP), 0.15F, 1.0F);
    }

    @Override
    protected boolean isValidLightLevel() {
        return true;
    }

    /** Never right beside a player. */
    @Override
    public boolean getCanSpawnHere() {
        return super.getCanSpawnHere() && (mcc$entity == null || mcc$get$world(this).getClosestPlayerToEntity(this, 5.0D) == null);
    }
}
