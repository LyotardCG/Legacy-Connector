package legacyconnector.v1_7_10.net.minecraft.entity.monster;

import legacyconnector.v1_7_10.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraftforge.common.ForgeHooks;

/** 1.7.10 magma cube: a slime that is immune to fire. */
public class EntityMagmaCube extends EntitySlime {
    /** View of a modern vanilla mob (mods test and cast vanilla mobs against this class). */
    public EntityMagmaCube(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    public EntityMagmaCube(World world) {
        super(world);
        this.isImmuneToFire = true;
    }

    @Override
    public boolean mcc$answers(String method) {
        return method.equals("jump") || method.equals("handleLavaMovement") || super.mcc$answers(method);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.20000000298023224D);
    }

    /** Anywhere there is room, but in no peaceful world. */
    @Override
    public boolean getCanSpawnHere() {
        return !mcc$peaceful() && mcc$freeSpot();
    }

    @Override
    public int getTotalArmorValue() {
        return getSlimeSize() * 3;
    }

    /** It glows. */
    @Override
    public int getBrightnessForRender(float partial) {
        return 15728880;
    }

    @Override
    public float getBrightness(float partial) {
        return 1.0F;
    }

    @Override
    protected EntitySlime createInstance() {
        return new EntityMagmaCube(mcc$get$worldObj(this));
    }

    @Override
    protected Item getDropItem() {
        return Items.magma_cream;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        Item item = getDropItem();
        if (item != null && getSlimeSize() > 1) {
            int count = rand.nextInt(4) - 2;
            if (looting > 0) count += rand.nextInt(looting + 1);
            for (int i = 0; i < count; i++) dropItem(item, 1);
        }
    }

    @Override
    public boolean isBurning() {
        return false;
    }

    /** Higher the bigger it is. */
    @Override
    protected void jump() {
        mcc$set$motionY(this, 0.42F + getSlimeSize() * 0.1F);
        mcc$set$isAirBorne(this, true);
        ForgeHooks.onLivingJump(this);
    }

    @Override
    protected void fall(float distance) {
    }

    /** The smallest hurts too. */
    @Override
    protected boolean canDamagePlayer() {
        return true;
    }

    @Override
    protected String getJumpSound() {
        return "mob.magmacube." + (getSlimeSize() > 1 ? "big" : "small");
    }

    @Override
    public boolean handleLavaMovement() {
        return false;
    }

    /** The body settles slower than a slime's (it keeps 90% of the squash each tick). */
    @Override
    protected void alterSquishAmount() {
        this.squishAmount *= 0.9F;
    }

    /** Magma cubes wait four times as long as slimes between two jumps. */
    @Override
    protected int getJumpDelay() {
        return super.getJumpDelay() * 4;
    }

    /** Magma cubes squish on every landing, whatever their size. */
    @Override
    protected boolean makesSoundOnLand() {
        return true;
    }

    /** Magma cubes hit two harder than a slime of their size. */
    @Override
    protected int getAttackStrength() {
        return super.getAttackStrength() + 2;
    }

    @Override
    protected String getSlimeParticle() {
        return "flame";
    }
}
