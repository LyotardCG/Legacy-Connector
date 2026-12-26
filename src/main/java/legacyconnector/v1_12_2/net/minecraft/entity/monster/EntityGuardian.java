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

/** 1.12.2 guardian: an ocean monument mob with a laser beam (a view reads the modern beam target and animations). */
public class EntityGuardian extends EntityMob {
    public EntityGuardian(World world) {
        super(world);
        experienceValue = 10;
        setSize(0.85F, 0.85F);
        mcc$local_clientSideTailAnimation = rand.nextFloat();
        mcc$local_clientSideTailAnimationO = mcc$local_clientSideTailAnimation;
        if (!mcc$existingNativeView()) moveHelper = new GuardianMoveHelper(this);
    }

    /** It swims: no friction of the water and hardly any sinking, only while it neither goes anywhere nor hunts. */
    @Override
    public void travel(float strafe, float vertical, float forward) {
        if (!mcc$hosted() || !isServerWorld() || !isInWater()) {
            super.travel(strafe, vertical, forward);
            return;
        }
        moveRelative(strafe, vertical, forward, 0.1F);
        move(legacyconnector.v1_12_2.net.minecraft.entity.MoverType.SELF, mcc$get$motionX(this), mcc$get$motionY(this), mcc$get$motionZ(this));
        mcc$set$motionX(this, mcc$get$motionX(this) * 0.8999999761581421D);
        mcc$set$motionY(this, mcc$get$motionY(this) * 0.8999999761581421D);
        mcc$set$motionZ(this, mcc$get$motionZ(this) * 0.8999999761581421D);
        if (!isMoving() && getAttackTarget() == null) mcc$set$motionY(this, mcc$get$motionY(this) - 0.005D);
    }

    @Override
    protected legacyconnector.v1_12_2.net.minecraft.pathfinding.PathNavigate createNavigator(World world) {
        return new legacyconnector.v1_12_2.net.minecraft.pathfinding.PathNavigateSwimmer(this, world);
    }

    /** Swims along its path in all three directions, swaying a little, and looks where it goes. */
    static class GuardianMoveHelper extends legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityMoveHelper {
        private final EntityGuardian guardian;

        GuardianMoveHelper(EntityGuardian guardian) {
            super(guardian);
            this.guardian = guardian;
        }

        @Override
        public void onUpdateMoveHelper() {
            var g = guardian;
            if (action != Action.MOVE_TO || g.getNavigator().noPath()) {
                g.setAIMoveSpeed(0.0F);
                g.mcc$setMoving(false);
                return;
            }
            double dx = posX - mcc$get$posX(g), dy = posY - mcc$get$posY(g), dz = posZ - mcc$get$posZ(g);
            double distance = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            dy /= distance;
            float yaw = (float) (Math.atan2(dz, dx) * 57.2957763671875D) - 90.0F;
            mcc$set$rotationYaw(g, limitAngle(mcc$get$rotationYaw(g), yaw, 90.0F));
            mcc$set$renderYawOffset(g, mcc$get$rotationYaw(g));
            float wanted = (float) (speed * g.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue());
            g.setAIMoveSpeed(g.getAIMoveSpeed() + (wanted - g.getAIMoveSpeed()) * 0.125F);
            int time = mcc$get$ticksExisted(g) + g.getEntityId();
            double sway = Math.sin(time * 0.5D) * 0.05D;
            double cos = Math.cos(mcc$get$rotationYaw(g) * 0.017453292F), sin = Math.sin(mcc$get$rotationYaw(g) * 0.017453292F);
            mcc$set$motionX(g, mcc$get$motionX(g) + sway * cos);
            mcc$set$motionZ(g, mcc$get$motionZ(g) + sway * sin);
            sway = Math.sin(time * 0.75D) * 0.05D;
            mcc$set$motionY(g, mcc$get$motionY(g) + sway * (sin + cos) * 0.25D + g.getAIMoveSpeed() * dy * 0.1D);
            var look = g.getLookHelper();
            double toX = mcc$get$posX(g) + dx / distance * 2.0D, toY = g.getEyeHeight() + mcc$get$posY(g) + dy / distance, toZ = mcc$get$posZ(g) + dz / distance * 2.0D;
            double x = look.getLookPosX(), y = look.getLookPosY(), z = look.getLookPosZ();
            if (!look.getIsLooking()) {
                x = toX;
                y = toY;
                z = toZ;
            }
            look.setLookPosition(x + (toX - x) * 0.125D, y + (toY - y) * 0.125D, z + (toZ - z) * 0.125D, 10.0F, 40.0F);
            g.mcc$setMoving(true);
        }
    }

    private void mcc$setMoving(boolean moving) {
        if (moving != isMoving()) dataManager.set(MOVING, moving);
    }

    protected EntityGuardian(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    /** The random stroll goal a guardian registers (a mod's subclass nudges it with {@code makeUpdate()}); null on a view of a game guardian. */
    protected legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIWander wander;

    @Override
    protected void initEntityAI() {
        super.initEntityAI();
        this.wander = new legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIWander(this, 1.0D, 80);
        tasks.addTask(7, this.wander);
    }

    protected net.minecraft.world.entity.monster.Guardian mcc$self() {
        return mcc$entity instanceof net.minecraft.world.entity.monster.Guardian m ? m : null;
    }

    /** Phantom: the tail and spike animation of the game's guardian; a mod's own guardian animates in {@link #onLivingUpdate}. */
    @Deprecated
    public float clientSideTailAnimation;
    private float mcc$local_clientSideTailAnimation;
    @Deprecated
    public float clientSideTailAnimationO;
    private float mcc$local_clientSideTailAnimationO;
    @Deprecated
    public float clientSideTailAnimationSpeed;
    private float mcc$local_clientSideTailAnimationSpeed;
    @Deprecated
    public float clientSideSpikesAnimation;
    private float mcc$local_clientSideSpikesAnimation;
    @Deprecated
    public float clientSideSpikesAnimationO;
    private float mcc$local_clientSideSpikesAnimationO;
    @Deprecated
    public int clientSideAttackTime;
    private int mcc$local_clientSideAttackTime;

    public static float mcc$get$clientSideTailAnimation(EntityGuardian e) {
        var m = e.mcc$self();
        return m != null ? org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.GUARDIAN_CLIENT_SIDE_TAIL_ANIMATION.getFloat(m) : e.mcc$local_clientSideTailAnimation;
    }

    public static void mcc$set$clientSideTailAnimation(EntityGuardian e, float v) {
        var m = e.mcc$self();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.GUARDIAN_CLIENT_SIDE_TAIL_ANIMATION.set(m, v);
        else e.mcc$local_clientSideTailAnimation = v;
    }

    public static float mcc$get$clientSideTailAnimationO(EntityGuardian e) {
        var m = e.mcc$self();
        return m != null ? org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.GUARDIAN_CLIENT_SIDE_TAIL_ANIMATION_O.getFloat(m) : e.mcc$local_clientSideTailAnimationO;
    }

    public static void mcc$set$clientSideTailAnimationO(EntityGuardian e, float v) {
        var m = e.mcc$self();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.GUARDIAN_CLIENT_SIDE_TAIL_ANIMATION_O.set(m, v);
        else e.mcc$local_clientSideTailAnimationO = v;
    }

    public static float mcc$get$clientSideTailAnimationSpeed(EntityGuardian e) {
        var m = e.mcc$self();
        return m != null ? org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.GUARDIAN_CLIENT_SIDE_TAIL_ANIMATION_SPEED.getFloat(m) : e.mcc$local_clientSideTailAnimationSpeed;
    }

    public static void mcc$set$clientSideTailAnimationSpeed(EntityGuardian e, float v) {
        var m = e.mcc$self();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.GUARDIAN_CLIENT_SIDE_TAIL_ANIMATION_SPEED.set(m, v);
        else e.mcc$local_clientSideTailAnimationSpeed = v;
    }

    public static float mcc$get$clientSideSpikesAnimation(EntityGuardian e) {
        var m = e.mcc$self();
        return m != null ? org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.GUARDIAN_CLIENT_SIDE_SPIKES_ANIMATION.getFloat(m) : e.mcc$local_clientSideSpikesAnimation;
    }

    public static void mcc$set$clientSideSpikesAnimation(EntityGuardian e, float v) {
        var m = e.mcc$self();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.GUARDIAN_CLIENT_SIDE_SPIKES_ANIMATION.set(m, v);
        else e.mcc$local_clientSideSpikesAnimation = v;
    }

    public static float mcc$get$clientSideSpikesAnimationO(EntityGuardian e) {
        var m = e.mcc$self();
        return m != null ? org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.GUARDIAN_CLIENT_SIDE_SPIKES_ANIMATION_O.getFloat(m) : e.mcc$local_clientSideSpikesAnimationO;
    }

    public static void mcc$set$clientSideSpikesAnimationO(EntityGuardian e, float v) {
        var m = e.mcc$self();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.GUARDIAN_CLIENT_SIDE_SPIKES_ANIMATION_O.set(m, v);
        else e.mcc$local_clientSideSpikesAnimationO = v;
    }

    public static int mcc$get$clientSideAttackTime(EntityGuardian e) {
        var m = e.mcc$self();
        return m != null ? org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.GUARDIAN_CLIENT_SIDE_ATTACK_TIME.getInt(m) : e.mcc$local_clientSideAttackTime;
    }

    public static void mcc$set$clientSideAttackTime(EntityGuardian e, int v) {
        var m = e.mcc$self();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.GUARDIAN_CLIENT_SIDE_ATTACK_TIME.set(m, v);
        else e.mcc$local_clientSideAttackTime = v;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(30.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.5D);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(6.0D);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(16.0D);
    }

    private static final legacyconnector.v1_12_2.net.minecraft.network.datasync.DataParameter<Boolean> MOVING =
            legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager.createKey(EntityGuardian.class,
                    legacyconnector.v1_12_2.net.minecraft.network.datasync.DataSerializers.BOOLEAN);
    private boolean mcc$touchedGround;

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(MOVING, false);
    }

    /** Whether the guardian swims somewhere (its spikes are drawn in while it does). */
    public boolean isMoving() {
        var m = mcc$self();
        return m != null && !mcc$hosted() ? m.isMoving() : Boolean.TRUE.equals(dataManager.get(MOVING));
    }

    protected SoundEvent getFlopSound() {
        return legacy(SoundEvents.GUARDIAN_FLOP);
    }

    /**
     * A mod's own guardian: the tail and spike animation, the flop sound on land and the bubbles behind it, as in 1.12.2. The move helper tells
     * whether it is moving. The game's guardian does all this itself, and the
     * beam's part is left out because a hosted guardian has no beam target here.
     */
    @Override
    public void onLivingUpdate() {
        if (mcc$hosted() && mcc$self() == null) {
            if (mcc$living() != null && mcc$living().level().isClientSide()) mcc$animate();
        }
        super.onLivingUpdate();
    }

    private void mcc$animate() {
        boolean water = isInWater(), moving = isMoving();
        float speed = mcc$local_clientSideTailAnimationSpeed;
        mcc$local_clientSideTailAnimationO = mcc$local_clientSideTailAnimation;
        if (!water) {
            speed = 2.0F;
            double motionY = mcc$living().getDeltaMovement().y;
            if (motionY > 0.0D && mcc$touchedGround && !isSilent()) {
                mcc$world().playSound(mcc$x(), mcc$y(), mcc$z(), getFlopSound(), getSoundCategory(), 1.0F, 1.0F, false);
            }
            mcc$touchedGround = motionY < 0.0D && mcc$world().isBlockNormalCube(new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(this).down(), false);
        } else if (moving) speed = speed < 0.5F ? 4.0F : speed + (0.5F - speed) * 0.1F;
        else speed += (0.125F - speed) * 0.2F;
        mcc$local_clientSideTailAnimationSpeed = speed;
        mcc$local_clientSideTailAnimation += speed;

        float spikes = mcc$local_clientSideSpikesAnimation;
        mcc$local_clientSideSpikesAnimationO = spikes;
        mcc$local_clientSideSpikesAnimation = !water ? rand.nextFloat() : moving ? spikes + (0.0F - spikes) * 0.25F : spikes + (1.0F - spikes) * 0.06F;

        if (!moving || !water) return;
        var look = getLook(0.0F);
        float width = mcc$get$width(this), height = mcc$get$height(this);
        for (int i = 0; i < 2; i++) {
            mcc$world().spawnParticle(legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes.WATER_BUBBLE,
                    mcc$x() + (rand.nextDouble() - 0.5D) * width - look.x * 1.5D, mcc$y() + rand.nextDouble() * height - look.y * 1.5D,
                    mcc$z() + (rand.nextDouble() - 0.5D) * width - look.z * 1.5D, 0.0D, 0.0D, 0.0D);
        }
    }

    public boolean hasTargetedEntity() {
        var m = mcc$self();
        return m != null && !mcc$hosted() && m.hasActiveAttackTarget();
    }

    public legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase getTargetedEntity() {
        var m = mcc$self();
        if (m == null || mcc$hosted()) return null;
        return org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122.wrap(m.getActiveAttackTarget()) instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase l ? l : null;
    }

    public float getTailAnimation(float partialTicks) {
        var m = mcc$self();
        return m != null ? m.getTailAnimation(partialTicks) : mcc$local_clientSideTailAnimationO + (mcc$local_clientSideTailAnimation - mcc$local_clientSideTailAnimationO) * partialTicks;
    }

    public float getSpikesAnimation(float partialTicks) {
        var m = mcc$self();
        return m != null ? m.getSpikesAnimation(partialTicks) : mcc$local_clientSideSpikesAnimationO + (mcc$local_clientSideSpikesAnimation - mcc$local_clientSideSpikesAnimationO) * partialTicks;
    }

    /** 1.12: how far the laser charge has progressed (0..1); a guardian model reads it to move the eye and spikes. */
    public float getAttackAnimationScale(float partialTicks) {
        var m = mcc$self();
        return m != null ? m.getAttackAnimationScale(partialTicks) : (mcc$local_clientSideAttackTime + partialTicks) / getAttackDuration();
    }

    public int getAttackDuration() {
        return 80;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return legacy(SoundEvents.GUARDIAN_AMBIENT);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return legacy(SoundEvents.GUARDIAN_HURT);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return legacy(SoundEvents.GUARDIAN_DEATH);
    }

    @Override
    protected ResourceLocation getLootTable() {
        return new ResourceLocation("minecraft", "entities/guardian");
    }

    @Override
    public float getEyeHeight() {
        return mcc$hosted() ? mcc$get$height(this) * 0.5F : super.getEyeHeight();
    }
}
