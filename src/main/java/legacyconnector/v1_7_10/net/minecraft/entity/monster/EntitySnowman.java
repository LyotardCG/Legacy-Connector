package legacyconnector.v1_7_10.net.minecraft.entity.monster;

import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.IRangedAttackMob;
import legacyconnector.v1_7_10.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIArrowAttack;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAILookIdle;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIWander;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIWatchClosest;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntitySnowball;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.util.DamageSource;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** 1.7.10 snow golem: throws snowballs at monsters. A plain one is the modern snow golem; mods' (Chisel's) run here. */
public class EntitySnowman extends EntityGolem implements IRangedAttackMob {
    /** View of a modern snow golem. */
    public EntitySnowman(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    public EntitySnowman(World world) {
        super(world);
        setSize(0.4F, 1.8F);
        mcc$avoidWater();
        tasks.addTask(1, new EntityAIArrowAttack(this, 1.25D, 20, 10.0F));
        tasks.addTask(2, new EntityAIWander(this, 1.0D));
        tasks.addTask(3, new EntityAIWatchClosest(this, EntityPlayer.class, 6.0F));
        tasks.addTask(4, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityLiving.class, 0, true, false, IMob.mobSelector));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(4.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.20000000298023224D);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public void attackEntityWithRangedAttack(EntityLivingBase target, float distanceFactor) {
        World world = mcc$world();
        EntitySnowball snowball = new EntitySnowball(world, this);
        double dx = mcc$get$posX(target) - mcc$get$posX(this);
        double dy = mcc$get$posY(target) + target.getEyeHeight() - 1.100000023841858D - mcc$get$posY(snowball);
        double dz = mcc$get$posZ(target) - mcc$get$posZ(this);
        float lift = (float) Math.sqrt(dx * dx + dz * dz) * 0.2F;
        snowball.setThrowableHeading(dx, dy + lift, dz, 1.6F, 12.0F);
        playSound("random.bow", 1.0F, 1.0F / (getRNG().nextFloat() * 0.4F + 0.8F));
        world.spawnEntityInWorld(snowball);
    }

    /** Water and hot lands melt it; where it is cold it leaves a trail of snow. */
    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!mcc$hosted()) return;
        World world = mcc$world();
        int x = MathHelper.floor_double(mcc$get$posX(this)), y = MathHelper.floor_double(mcc$get$posY(this)), z = MathHelper.floor_double(mcc$get$posZ(this));
        if (isWet()) attackEntityFrom(DamageSource.drown, 1.0F);
        if (world.getBiomeGenForCoords(x, z).getFloatTemperature(x, y, z) > 1.0F) attackEntityFrom(DamageSource.onFire, 1.0F);
        for (int i = 0; i < 4; i++) {
            x = MathHelper.floor_double(mcc$get$posX(this) + (i % 2 * 2 - 1) * 0.25F);
            y = MathHelper.floor_double(mcc$get$posY(this));
            z = MathHelper.floor_double(mcc$get$posZ(this) + (i / 2 % 2 * 2 - 1) * 0.25F);
            if (world.getBlock(x, y, z).getMaterial() == Material.air && world.getBiomeGenForCoords(x, z).getFloatTemperature(x, y, z) < 0.8F
                    && Blocks.snow_layer.canPlaceBlockAt(world, x, y, z)) world.setBlock(x, y, z, Blocks.snow_layer);
        }
    }

    @Override
    protected Item getDropItem() {
        return Items.snowball;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        int count = rand.nextInt(16);
        for (int i = 0; i < count; i++) dropItem(Items.snowball, 1);
    }
}
