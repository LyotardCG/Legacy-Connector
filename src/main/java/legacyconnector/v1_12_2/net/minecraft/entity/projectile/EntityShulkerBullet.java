package legacyconnector.v1_12_2.net.minecraft.entity.projectile;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTUtil;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 shulker bullet (the modern homing bullet). */
public class EntityShulkerBullet extends Entity {
    /** Phantom field: who fired the bullet. */
    @Deprecated
    private EntityLivingBase owner;
    private EntityLivingBase mcc$owner;
    // the flight of a mod's own bullet (a subclass); the game flies its own
    private Entity target;
    private EnumFacing direction;
    private int steps;
    private double targetDeltaX;
    private double targetDeltaY;
    private double targetDeltaZ;
    private java.util.UUID ownerUniqueId;
    private BlockPos ownerBlockPos;
    private java.util.UUID targetUniqueId;
    private BlockPos targetBlockPos;

    public EntityShulkerBullet(World world) {
        super(world);
        setSize(0.3125F, 0.3125F);
        mcc$set$noClip(this, true);
    }

    /** The client's constructor: a bullet at a place with a motion. */
    public EntityShulkerBullet(World world, double x, double y, double z, double motionX, double motionY, double motionZ) {
        this(world);
        setLocationAndAngles(x, y, z, mcc$get$rotationYaw(this), mcc$get$rotationPitch(this));
        mcc$set$motionX(this, motionX);
        mcc$set$motionY(this, motionY);
        mcc$set$motionZ(this, motionZ);
    }

    public static EntityLivingBase mcc$get$owner(EntityShulkerBullet b) {
        var m = b.mcc$self();
        if (m != null) return org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122.wrap(m.getOwner()) instanceof EntityLivingBase l ? l : null;
        return b.mcc$owner;
    }

    public static void mcc$set$owner(EntityShulkerBullet b, EntityLivingBase owner) {
        b.mcc$owner = owner;
        var m = b.mcc$self();
        if (m != null) org.kylebeep.legacyconnector.core.entity.ProjectileOwner.set(m, owner == null ? null : owner.mcc$entity);
    }

    /** A bullet fired by {@code owner} that homes in on {@code target}, setting off along {@code axis} (the modern bullet). */
    public EntityShulkerBullet(World world, EntityLivingBase owner,
            Entity target, EnumFacing.Axis axis) {
        this(world);
        var m = mcc$self();
        var o = owner == null ? null : owner.mcc$living();
        var t = target == null ? null : target.mcc$modern();
        if (m != null && o != null && t != null) {
            var a = axis == null ? net.minecraft.core.Direction.Axis.Y : net.minecraft.core.Direction.Axis.valueOf(axis.name());
            org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122.bind(this, new net.minecraft.world.entity.projectile.ShulkerBullet(m.level(), o, t, a));
        } else if (owner != null) {
            var pos = new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(owner);
            setLocationAndAngles(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, mcc$get$rotationYaw(this), mcc$get$rotationPitch(this));
            this.mcc$owner = owner;
            this.target = target;
            this.direction = EnumFacing.UP;
            selectNextMoveDirection(axis);
        }
    }

    protected EntityShulkerBullet(net.minecraft.world.entity.Entity modern) {
        super(modern);
    }

    protected net.minecraft.world.entity.projectile.ShulkerBullet mcc$self() {
        return !mcc$hosted() && mcc$entity instanceof net.minecraft.world.entity.projectile.ShulkerBullet m ? m : null;
    }

    @Override
    protected void entityInit() {
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        if (!mcc$hosted()) return; // the game reads its own bullet
        steps = tag.getInteger("Steps");
        targetDeltaX = tag.getDouble("TXD");
        targetDeltaY = tag.getDouble("TYD");
        targetDeltaZ = tag.getDouble("TZD");
        if (tag.hasKey("Dir", 99)) direction = EnumFacing.byIndex(tag.getInteger("Dir"));
        if (tag.hasKey("Owner", 10)) {
            NBTTagCompound saved = tag.getCompoundTag("Owner");
            ownerUniqueId = NBTUtil.getUUIDFromTag(saved);
            ownerBlockPos = new BlockPos(saved.getInteger("X"), saved.getInteger("Y"), saved.getInteger("Z"));
        }
        if (tag.hasKey("Target", 10)) {
            NBTTagCompound saved = tag.getCompoundTag("Target");
            targetUniqueId = NBTUtil.getUUIDFromTag(saved);
            targetBlockPos = new BlockPos(saved.getInteger("X"), saved.getInteger("Y"), saved.getInteger("Z"));
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        if (!mcc$hosted()) return;
        if (mcc$owner != null) tag.setTag("Owner", mcc$whereabouts(mcc$owner));
        if (target != null) tag.setTag("Target", mcc$whereabouts(target));
        if (direction != null) tag.setInteger("Dir", direction.getIndex());
        tag.setInteger("Steps", steps);
        tag.setDouble("TXD", targetDeltaX);
        tag.setDouble("TYD", targetDeltaY);
        tag.setDouble("TZD", targetDeltaZ);
    }

    private static NBTTagCompound mcc$whereabouts(Entity entity) {
        BlockPos pos = new BlockPos(entity);
        NBTTagCompound tag = NBTUtil.createUUIDTag(entity.getUniqueID());
        tag.setInteger("X", pos.getX());
        tag.setInteger("Y", pos.getY());
        tag.setInteger("Z", pos.getZ());
        return tag;
    }

    /** The living entity with that id within two blocks of where it was saved. */
    private static EntityLivingBase mcc$near(World world, java.util.UUID id, BlockPos pos) {
        for (Object o : world.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(pos.add(-2, -2, -2), pos.add(2, 2, 2)))) {
            if (o instanceof EntityLivingBase e && e.getUniqueID().equals(id)) return e;
        }
        return null;
    }

    /**
     * Picks the next straight stretch towards the target: one of the sides that lead there and are free (not along {@code last}), else any free one; within
     * two blocks it heads for the target itself. A stretch lasts 10 to 50 ticks.
     */
    private void selectNextMoveDirection(EnumFacing.Axis last) {
        World world = mcc$get$world(this);
        double half = 0.5D;
        BlockPos goal;
        if (target == null) {
            goal = new BlockPos(this).down();
        } else {
            half = mcc$get$height(target) * 0.5D;
            goal = new BlockPos(target.mcc$x(), target.mcc$y() + half, target.mcc$z());
        }
        double x = goal.getX() + 0.5D;
        double y = goal.getY() + half;
        double z = goal.getZ() + 0.5D;
        EnumFacing next = null;
        if (goal.distanceSqToCenter(mcc$x(), mcc$y(), mcc$z()) >= 4.0D) {
            BlockPos here = new BlockPos(this);
            java.util.List<EnumFacing> free = new java.util.ArrayList<>();
            if (last != EnumFacing.Axis.X) mcc$towards(world, here, goal.getX() - here.getX(), EnumFacing.EAST, EnumFacing.WEST, free);
            if (last != EnumFacing.Axis.Y) mcc$towards(world, here, goal.getY() - here.getY(), EnumFacing.UP, EnumFacing.DOWN, free);
            if (last != EnumFacing.Axis.Z) mcc$towards(world, here, goal.getZ() - here.getZ(), EnumFacing.SOUTH, EnumFacing.NORTH, free);
            next = EnumFacing.random(rand);
            if (free.isEmpty()) {
                for (int tries = 5; !world.isAirBlock(here.offset(next)) && tries > 0; --tries) next = EnumFacing.random(rand);
            } else {
                next = free.get(rand.nextInt(free.size()));
            }
            x = mcc$x() + next.getXOffset();
            y = mcc$y() + next.getYOffset();
            z = mcc$z() + next.getZOffset();
        }
        direction = next;
        double dx = x - mcc$x();
        double dy = y - mcc$y();
        double dz = z - mcc$z();
        double length = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        targetDeltaX = length == 0.0D ? 0.0D : dx / length * 0.15D;
        targetDeltaY = length == 0.0D ? 0.0D : dy / length * 0.15D;
        targetDeltaZ = length == 0.0D ? 0.0D : dz / length * 0.15D;
        mcc$set$isAirBorne(this, true);
        steps = 10 + rand.nextInt(5) * 10;
    }

    private static void mcc$towards(World world, BlockPos here, int way, EnumFacing up, EnumFacing down, java.util.List<EnumFacing> free) {
        if (way == 0) return;
        EnumFacing side = way > 0 ? up : down;
        if (world.isAirBlock(here.offset(side))) free.add(side);
    }

    @Override
    public void onUpdate() {
        World world = mcc$get$world(this);
        if (!mcc$hosted() || world == null) {
            super.onUpdate();
            return;
        }
        if (!world.isRemote && world.getDifficulty() == legacyconnector.v1_12_2.net.minecraft.world.EnumDifficulty.PEACEFUL) {
            setDead();
            return;
        }
        super.onUpdate();
        if (!world.isRemote) {
            if (target == null && targetUniqueId != null) {
                target = mcc$near(world, targetUniqueId, targetBlockPos);
                targetUniqueId = null;
            }
            if (mcc$owner == null && ownerUniqueId != null) {
                mcc$owner = mcc$near(world, ownerUniqueId, ownerBlockPos);
                ownerUniqueId = null;
            }
            if (target != null && target.isEntityAlive() && !(target instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer p && p.isSpectator())) {
                targetDeltaX = MathHelper.clamp(targetDeltaX * 1.025D, -1.0D, 1.0D);
                targetDeltaY = MathHelper.clamp(targetDeltaY * 1.025D, -1.0D, 1.0D);
                targetDeltaZ = MathHelper.clamp(targetDeltaZ * 1.025D, -1.0D, 1.0D);
                mcc$set$motionX(this, mcc$get$motionX(this) + (targetDeltaX - mcc$get$motionX(this)) * 0.2D);
                mcc$set$motionY(this, mcc$get$motionY(this) + (targetDeltaY - mcc$get$motionY(this)) * 0.2D);
                mcc$set$motionZ(this, mcc$get$motionZ(this) + (targetDeltaZ - mcc$get$motionZ(this)) * 0.2D);
            } else if (!hasNoGravity()) {
                mcc$set$motionY(this, mcc$get$motionY(this) - 0.04D);
            }
            RayTraceResult hit = ProjectileHelper.forwardsRaycast(this, true, false, mcc$owner);
            if (hit != null && !org.kylebeep.legacyconnector.v1_12_2.entity.ProjectileEvents1122.impact(this, hit)) bulletHit(hit);
        }
        double motionX = mcc$get$motionX(this);
        double motionY = mcc$get$motionY(this);
        double motionZ = mcc$get$motionZ(this);
        setPosition(mcc$x() + motionX, mcc$y() + motionY, mcc$z() + motionZ);
        ProjectileHelper.rotateTowardsMovement(this, 0.5F);
        if (world.isRemote) {
            world.spawnParticle(EnumParticleTypes.END_ROD, mcc$x() - motionX, mcc$y() - motionY + 0.15D, mcc$z() - motionZ, 0.0D, 0.0D, 0.0D);
            return;
        }
        if (target == null || mcc$get$isDead(target)) return;
        if (steps > 0 && --steps == 0) selectNextMoveDirection(direction == null ? null : direction.getAxis());
        if (direction == null) return;
        BlockPos here = new BlockPos(this);
        EnumFacing.Axis axis = direction.getAxis();
        BlockPos goal = new BlockPos(target);
        boolean level = switch (axis) {
            case X -> here.getX() == goal.getX();
            case Y -> here.getY() == goal.getY();
            case Z -> here.getZ() == goal.getZ();
        };
        if (level || world.isBlockNormalCube(here.offset(direction), false)) selectNextMoveDirection(axis);
    }

    /**
     * What the bullet does where it hits: a puff at a block; four points of damage and ten seconds of levitation to an entity. Then it is gone. Asked for a
     * mod's own bullet; the game answers for its own ones.
     */
    protected void bulletHit(RayTraceResult result) {
        Entity struck = result.entityHit;
        if (struck == null) {
            if (mcc$get$world(this) instanceof legacyconnector.v1_12_2.net.minecraft.world.WorldServer server) {
                server.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, mcc$x(), mcc$y(), mcc$z(), 2, 0.2D, 0.2D, 0.2D, 0.0D);
            }
            playSound(legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_SHULKER_BULLET_HIT, 1.0F, 1.0F);
        } else {
            EntityLivingBase shooter = mcc$get$owner(this);
            if (struck.attackEntityFrom(DamageSource.causeIndirectDamage(this, shooter).setProjectile(), 4.0F)) {
                applyEnchantments(shooter, struck);
                if (struck instanceof EntityLivingBase living) {
                    living.addPotionEffect(new legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect(
                            legacyconnector.v1_12_2.net.minecraft.init.MobEffects.LEVITATION, 200));
                }
            }
        }
        setDead();
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!mcc$hosted()) return super.attackEntityFrom(source, amount);
        if (mcc$get$world(this) instanceof legacyconnector.v1_12_2.net.minecraft.world.WorldServer server) {
            playSound(legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_SHULKER_BULLET_HURT, 1.0F, 1.0F);
            server.spawnParticle(EnumParticleTypes.CRIT, mcc$x(), mcc$y(), mcc$z(), 15, 0.2D, 0.2D, 0.2D, 0.0D);
            setDead();
        }
        return true;
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.SoundCategory getSoundCategory() {
        return legacyconnector.v1_12_2.net.minecraft.util.SoundCategory.HOSTILE;
    }

    @Override
    public boolean isBurning() {
        return false;
    }

    @Override
    public boolean isInRangeToRenderDist(double distance) {
        return distance < 16384.0D;
    }

    @Override
    public float getBrightness() {
        return 1.0F;
    }

    @Override
    public int getBrightnessForRender() {
        return 15728880;
    }
}
