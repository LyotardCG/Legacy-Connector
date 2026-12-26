package legacyconnector.v1_12_2.net.minecraft.entity.projectile;

import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 llama spit (the modern spit). */
public class EntityLlamaSpit extends legacyconnector.v1_12_2.net.minecraft.entity.Entity implements legacyconnector.v1_12_2.net.minecraft.entity.IProjectile {
    public EntityLlamaSpit(World world) {
        super(world);
        setSize(0.25F, 0.25F);
    }

    /** Spit from the mouth of the llama. */
    public EntityLlamaSpit(World world, legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama llama) {
        this(world);
        mcc$set$owner(this, llama);
        double ahead = (mcc$get$width(llama) + 1.0F) * 0.5D;
        float yaw = legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase.mcc$get$renderYawOffset(llama) * 0.017453292F;
        setPosition(mcc$get$posX(llama) - ahead * legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper.sin(yaw), mcc$get$posY(llama) + llama.getEyeHeight() - 0.10000000149011612D,
                mcc$get$posZ(llama) + ahead * legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper.cos(yaw));
    }

    /** Spit at a position with a motion (the client's spawn of a spit packet). */
    public EntityLlamaSpit(World world, double x, double y, double z, double motionX, double motionY, double motionZ) {
        this(world);
        setPosition(x, y, z);
        for (int i = 0; i < 7; ++i) {
            double d = 0.4D + 0.1D * i;
            world.spawnParticle(legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes.SPIT, x, y, z, motionX * d, motionY, motionZ * d);
        }
        mcc$set$motionX(this, motionX);
        mcc$set$motionY(this, motionY);
        mcc$set$motionZ(this, motionZ);
    }

    /** Sends the spit along the direction at {@code velocity}, scattered by {@code inaccuracy} (as every 1.12 projectile). */
    @Override
    public void shoot(double x, double y, double z, float velocity, float inaccuracy) {
        var m = mcc$self();
        if (m != null) {
            m.shoot(x, y, z, velocity, inaccuracy);
            return;
        }
        float f = (float) Math.sqrt(x * x + y * y + z * z);
        x = x / f + rand.nextGaussian() * 0.0075D * inaccuracy;
        y = y / f + rand.nextGaussian() * 0.0075D * inaccuracy;
        z = z / f + rand.nextGaussian() * 0.0075D * inaccuracy;
        x *= velocity;
        y *= velocity;
        z *= velocity;
        mcc$set$motionX(this, x);
        mcc$set$motionY(this, y);
        mcc$set$motionZ(this, z);
        float h = (float) Math.sqrt(x * x + z * z);
        mcc$set$rotationYaw(this, (float) (Math.atan2(x, z) * (180D / Math.PI)));
        mcc$set$rotationPitch(this, (float) (Math.atan2(y, h) * (180D / Math.PI)));
        mcc$set$prevRotationYaw(this, mcc$get$rotationYaw(this));
        mcc$set$prevRotationPitch(this, mcc$get$rotationPitch(this));
    }

    protected EntityLlamaSpit(net.minecraft.world.entity.Entity modern) {
        super(modern);
    }

    protected net.minecraft.world.entity.projectile.LlamaSpit mcc$self() {
        return !mcc$hosted() && mcc$entity instanceof net.minecraft.world.entity.projectile.LlamaSpit m ? m : null;
    }

    /** Phantom: the llama that spat ({@link #mcc$get$owner}; the modern spit's owner). */
    @Deprecated
    public legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama owner;
    private legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama mcc$owner;

    public static legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama mcc$get$owner(EntityLlamaSpit e) {
        var m = e.mcc$self();
        if (m != null && m.getOwner() != null) {
            return org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122.wrap(m.getOwner()) instanceof legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama l ? l : null;
        }
        // 1.12.2 looked for it within 15 blocks on the first tick after loading; here it is found when it is asked for
        if (e.mcc$owner == null && e.ownerNbt != null && e.ownerNbt.hasUniqueId("OwnerUUID") && e.mcc$entity != null
                && e.mcc$entity.level() instanceof net.minecraft.server.level.ServerLevel level
                && org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122.wrap(level.getEntity(e.ownerNbt.getUniqueId("OwnerUUID"))) instanceof legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama llama) {
            e.mcc$owner = llama;
        }
        return e.mcc$owner;
    }

    public static void mcc$set$owner(EntityLlamaSpit e, legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama v) {
        var m = e.mcc$self();
        if (m != null) org.kylebeep.legacyconnector.core.entity.ProjectileOwner.set(m, v == null ? null : v.mcc$entity);
        e.mcc$owner = v;
    }

    @Override
    protected void entityInit() {
    }

    private legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound ownerNbt;

    @Override
    protected void writeEntityToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        if (mcc$self() != null && mcc$ownTag(tag)) return;
        var spitter = mcc$get$owner(this);
        if (spitter == null) return;
        var id = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound();
        id.setUniqueId("OwnerUUID", spitter.getUniqueID());
        tag.setTag("Owner", id);
    }

    @Override
    protected void readEntityFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        if (mcc$self() != null && mcc$ownTag(tag)) return;
        if (!tag.hasKey("Owner", 10)) return;
        ownerNbt = tag.getCompoundTag("Owner");
        if (mcc$self() != null && ownerNbt.hasUniqueId("OwnerUUID")) mcc$reload(saved -> saved.putUUID("Owner", ownerNbt.getUniqueId("OwnerUUID")));
    }
}
