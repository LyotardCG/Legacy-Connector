package legacyconnector.v1_12_2.net.minecraft.entity.projectile;

import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 evoker fangs (the modern fangs: warm-up, bite, owner). */
public class EntityEvokerFangs extends legacyconnector.v1_12_2.net.minecraft.entity.Entity {
    public EntityEvokerFangs(World world) {
        super(world);
        setSize(0.5F, 0.8F);
    }

    /**
     * Fangs at a position facing {@code rotation} (radians) that bite after {@code warmupDelay} ticks, owned by {@code caster}: for the
     * exact class a modern fangs entity made through its own constructor.
     */
    public EntityEvokerFangs(World world, double x, double y, double z, float rotation, int warmupDelay,
            legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase caster) {
        this(world);
        if (mcc$self() != null) {
            var owner = caster == null ? null : caster.mcc$living();
            org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122.bind(this,
                    new net.minecraft.world.entity.projectile.EvokerFangs(mcc$self().level(), x, y, z, rotation, warmupDelay, owner));
            return;
        }
        mcc$warmupDelay = warmupDelay;
        setCaster(caster);
        mcc$set$rotationYaw(this, rotation * (180F / (float) Math.PI));
        setPosition(x, y, z);
    }

    private int mcc$warmupDelay;
    private legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase mcc$caster;

    public void setCaster(legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase caster) {
        var m = mcc$self();
        if (m != null) m.setOwner(caster == null ? null : caster.mcc$living());
        mcc$caster = caster;
        casterUuid = caster == null ? null : caster.getUniqueID();
    }

    protected EntityEvokerFangs(net.minecraft.world.entity.Entity modern) {
        super(modern);
    }

    protected net.minecraft.world.entity.projectile.EvokerFangs mcc$self() {
        return !mcc$hosted() && mcc$entity instanceof net.minecraft.world.entity.projectile.EvokerFangs m ? m : null;
    }

    @Override
    protected void entityInit() {
    }

    public legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase getCaster() {
        var m = mcc$self();
        if (m == null) {
            if (mcc$caster == null && casterUuid != null && mcc$entity != null && mcc$entity.level() instanceof net.minecraft.server.level.ServerLevel level
                    && org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122.wrap(level.getEntity(casterUuid)) instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase living) {
                mcc$caster = living;
            }
            return mcc$caster;
        }
        return org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122.wrap(m.getOwner())
                instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase l ? l : null;
    }

    public float getAnimationProgress(float partialTicks) {
        var m = mcc$self();
        return m != null ? m.getAnimationProgress(partialTicks) : 0.0F;
    }

    private java.util.UUID casterUuid;

    @Override
    protected void writeEntityToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        if (mcc$self() != null && mcc$ownTag(tag)) return;
        if (mcc$self() != null) {
            var saved = mcc$saved();
            tag.setInteger("Warmup", saved.getInt("Warmup"));
            if (saved.hasUUID("Owner")) tag.setUniqueId("OwnerUUID", saved.getUUID("Owner"));
            return;
        }
        tag.setInteger("Warmup", mcc$warmupDelay);
        if (casterUuid != null) tag.setUniqueId("OwnerUUID", casterUuid);
    }

    @Override
    protected void readEntityFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        if (mcc$self() != null && mcc$ownTag(tag)) return;
        mcc$warmupDelay = tag.getInteger("Warmup");
        casterUuid = tag.hasUniqueId("OwnerUUID") ? tag.getUniqueId("OwnerUUID") : null;
        if (mcc$self() != null) mcc$reload(saved -> {
            saved.putInt("Warmup", mcc$warmupDelay);
            if (casterUuid == null) saved.remove("Owner");
            else saved.putUUID("Owner", casterUuid);
        });
    }
}
