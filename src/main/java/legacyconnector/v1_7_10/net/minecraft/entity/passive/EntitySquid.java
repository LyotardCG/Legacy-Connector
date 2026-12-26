package legacyconnector.v1_7_10.net.minecraft.entity.passive;

import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A squid. A plain one is the modern squid; mods' subclasses swim as water mobs. */
public class EntitySquid extends EntityWaterMob {
    public float squidPitch;
    public float prevSquidPitch;
    public float squidYaw;
    public float prevSquidYaw;
    public float squidRotation;
    public float prevSquidRotation;
    public float tentacleAngle;
    public float lastTentacleAngle;

    private float randomMotionSpeed;
    private float rotationVelocity;
    private float field_70871_bB;
    private float randomMotionVecX, randomMotionVecY, randomMotionVecZ;

    /** View of a modern squid. */
    public EntitySquid(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    public EntitySquid(World world) {
        super(world);
        setSize(0.95F, 0.95F);
        rotationVelocity = 1.0F / (rand.nextFloat() + 1.0F) * 0.2F;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10.0D);
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }

    @Override
    public boolean getCanSpawnHere() {
        return mcc$get$posY(this) > 45.0D && mcc$get$posY(this) < 63.0D && super.getCanSpawnHere();
    }

    @Override
    protected String getHurtSound() {
        return null;
    }

    @Override
    protected String getDeathSound() {
        return null;
    }

    @Override
    protected Item getDropItem() {
        return null;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        int count = rand.nextInt(3 + looting) + 1;
        for (int i = 0; i < count; i++) entityDropItem(new ItemStack(Items.dye, 1, 0), 0.0F);
    }

    /** Only with its middle in the water; the water moves it on. */
    @Override
    public boolean isInWater() {
        if (!mcc$hosted()) return super.isInWater();
        return mcc$world().handleMaterialAcceleration(mcc$get$boundingBox(this).expand(0.0D, -0.6000000238418579D, 0.0D), Material.water, this);
    }

    /** It swims in pushes: the tentacles close, and it shoots off the way it chose; on land it only falls. */
    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!mcc$hosted()) return;
        boolean server = !mcc$world().isRemote;
        prevSquidPitch = squidPitch;
        prevSquidYaw = squidYaw;
        prevSquidRotation = squidRotation;
        lastTentacleAngle = tentacleAngle;
        squidRotation += rotationVelocity;
        if (squidRotation > 6.2831855F) {
            squidRotation -= 6.2831855F;
            if (rand.nextInt(10) == 0) rotationVelocity = 1.0F / (rand.nextFloat() + 1.0F) * 0.2F;
        }
        if (isInWater()) {
            if (squidRotation < (float) Math.PI) {
                float f = squidRotation / (float) Math.PI;
                tentacleAngle = MathHelper.sin(f * f * (float) Math.PI) * (float) Math.PI * 0.25F;
                if (f > 0.75D) {
                    randomMotionSpeed = 1.0F;
                    field_70871_bB = 1.0F;
                } else {
                    field_70871_bB *= 0.8F;
                }
            } else {
                tentacleAngle = 0.0F;
                randomMotionSpeed *= 0.9F;
                field_70871_bB *= 0.99F;
            }
            if (server) {
                mcc$set$motionX(this, randomMotionVecX * randomMotionSpeed);
                mcc$set$motionY(this, randomMotionVecY * randomMotionSpeed);
                mcc$set$motionZ(this, randomMotionVecZ * randomMotionSpeed);
            }
            double mx = mcc$get$motionX(this), mz = mcc$get$motionZ(this);
            float speed = MathHelper.sqrt_double(mx * mx + mz * mz), yaw = mcc$get$renderYawOffset(this);
            yaw += (-(float) Math.atan2(mx, mz) * 180.0F / (float) Math.PI - yaw) * 0.1F;
            mcc$set$renderYawOffset(this, yaw);
            mcc$set$rotationYaw(this, yaw);
            squidYaw += (float) Math.PI * field_70871_bB * 1.5F;
            squidPitch += (-(float) Math.atan2(speed, mcc$get$motionY(this)) * 180.0F / (float) Math.PI - squidPitch) * 0.1F;
        } else {
            tentacleAngle = MathHelper.abs(MathHelper.sin(squidRotation)) * (float) Math.PI * 0.25F;
            if (server) {
                mcc$set$motionX(this, 0.0D);
                mcc$set$motionY(this, (mcc$get$motionY(this) - 0.08D) * 0.9800000190734863D);
                mcc$set$motionZ(this, 0.0D);
            }
            squidPitch = (float) (squidPitch + (-90.0F - squidPitch) * 0.02D);
        }
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (mcc$hosted()) moveEntity(mcc$get$motionX(this), mcc$get$motionY(this), mcc$get$motionZ(this));
        else super.moveEntityWithHeading(strafe, forward);
    }

    /** A new way now and then; it rests while no player has been near for five seconds. */
    @Override
    protected void updateEntityActionState() {
        mcc$set$entityAge(this, mcc$get$entityAge(this) + 1);
        if (mcc$get$entityAge(this) > 100) {
            randomMotionVecX = randomMotionVecY = randomMotionVecZ = 0.0F;
        } else if (rand.nextInt(50) == 0 || !super.isInWater() || randomMotionVecX == 0.0F && randomMotionVecY == 0.0F && randomMotionVecZ == 0.0F) {
            float f = rand.nextFloat() * (float) Math.PI * 2.0F;
            randomMotionVecX = MathHelper.cos(f) * 0.2F;
            randomMotionVecY = -0.1F + rand.nextFloat() * 0.2F;
            randomMotionVecZ = MathHelper.sin(f) * 0.2F;
        }
    }
}
