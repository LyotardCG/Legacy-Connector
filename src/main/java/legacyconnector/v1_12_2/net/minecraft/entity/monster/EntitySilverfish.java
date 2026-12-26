package legacyconnector.v1_12_2.net.minecraft.entity.monster;

import legacyconnector.v1_12_2.net.minecraft.block.BlockSilverfish;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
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

/** 1.12.2 silverfish: hides in stone and calls its kind when hurt. */
public class EntitySilverfish extends EntityMob {
    public EntitySilverfish(World world) {
        super(world);
        setSize(0.4F, 0.3F);
    }

    protected EntitySilverfish(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    protected net.minecraft.world.entity.monster.Silverfish mcc$self() {
        return mcc$entity instanceof net.minecraft.world.entity.monster.Silverfish m ? m : null;
    }

    // set by initEntityAI, which the constructor above this class runs
    private AISummonSilverfish summonSilverfish;

    @Override
    protected void initEntityAI() {
        tasks.addTask(1, new legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAISwimming(this));
        summonSilverfish = new AISummonSilverfish(this);
        tasks.addTask(3, summonSilverfish);
        tasks.addTask(4, new legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIAttackMelee(this, 1.0D, false));
        tasks.addTask(5, new AIHideInStone(this));
        targetTasks.addTask(1, new legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIHurtByTarget(this, true));
        targetTasks.addTask(2, new legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAINearestAttackableTarget<>(this, EntityPlayer.class, true));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(8.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.25D);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(1.0D);
    }

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }

    @Override
    public double getYOffset() {
        return 0.1D;
    }

    @Override
    public float getEyeHeight() {
        return 0.1F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return legacy(SoundEvents.SILVERFISH_AMBIENT);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return legacy(SoundEvents.SILVERFISH_HURT);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return legacy(SoundEvents.SILVERFISH_DEATH);
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureAttribute getCreatureAttribute() {
        return legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureAttribute.ARTHROPOD;
    }

    @Override
    protected ResourceLocation getLootTable() {
        return new ResourceLocation("minecraft", "entities/silverfish");
    }

    /** Hurt by something alive or by magic it calls the others out of the stone. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (mcc$hosted()) {
            if (isEntityInvulnerable(source)) return false;
            if ((source instanceof legacyconnector.v1_12_2.net.minecraft.util.EntityDamageSource || source == DamageSource.MAGIC) && summonSilverfish != null) summonSilverfish.notifyHurt();
        }
        return super.attackEntityFrom(source, amount);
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
    protected void playStepSound(BlockPos pos, legacyconnector.v1_12_2.net.minecraft.block.Block block) {
        playSound(legacy(SoundEvents.SILVERFISH_STEP), 0.15F, 1.0F);
    }

    /** It likes stone. */
    @Override
    public float getBlockPathWeight(BlockPos pos) {
        return mcc$hosted() && mcc$get$world(this).getBlockState(pos.down()).getBlock() == Blocks.STONE ? 10.0F : super.getBlockPathWeight(pos);
    }

    @Override
    protected boolean isValidLightLevel() {
        return true;
    }

    /** Never right beside a player. */
    @Override
    public boolean getCanSpawnHere() {
        return super.getCanSpawnHere() && (mcc$entity == null || mcc$get$world(this).getNearestPlayerNotCreative(this, 5.0D) == null);
    }

    /** Slips into the stone beside it, one try in ten, when it has nothing else to do. */
    static class AIHideInStone extends legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIWander {
        private legacyconnector.v1_12_2.net.minecraft.util.EnumFacing facing;
        private boolean doMerge;

        public AIHideInStone(EntitySilverfish silverfish) {
            super(silverfish, 1.0D, 10);
            setMutexBits(1);
        }

        private BlockPos mcc$beside() {
            return new BlockPos(mcc$get$posX(entity), mcc$get$posY(entity) + 0.5D, mcc$get$posZ(entity)).offset(facing);
        }

        @Override
        public boolean shouldExecute() {
            if (entity.getAttackTarget() != null || !entity.getNavigator().noPath()) return false;
            var random = entity.getRNG();
            World world = mcc$get$world(entity);
            if (legacyconnector.v1_12_2.net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(world, entity) && random.nextInt(10) == 0) {
                facing = legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.random(random);
                if (BlockSilverfish.canContainSilverfish(world.getBlockState(mcc$beside()))) {
                    doMerge = true;
                    return true;
                }
            }
            doMerge = false;
            return super.shouldExecute();
        }

        @Override
        public boolean shouldContinueExecuting() {
            return !doMerge && super.shouldContinueExecuting();
        }

        @Override
        public void startExecuting() {
            if (!doMerge) {
                super.startExecuting();
                return;
            }
            World world = mcc$get$world(entity);
            BlockPos pos = mcc$beside();
            var state = world.getBlockState(pos);
            if (!BlockSilverfish.canContainSilverfish(state)) return;
            world.setBlockState(pos, Blocks.MONSTER_EGG.getDefaultState().withProperty(BlockSilverfish.VARIANT, BlockSilverfish.EnumType.forModelBlock(state)), 3);
            entity.spawnExplosionParticle();
            entity.setDead();
        }
    }

    /** A second after the hurt the infested stone around breaks open, block after block, until a coin says stop. */
    static class AISummonSilverfish extends legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIBase {
        private final EntitySilverfish silverfish;
        private int lookForFriends;

        public AISummonSilverfish(EntitySilverfish silverfish) {
            this.silverfish = silverfish;
        }

        public void notifyHurt() {
            if (lookForFriends == 0) lookForFriends = 20;
        }

        @Override
        public boolean shouldExecute() {
            return lookForFriends > 0;
        }

        @Override
        public void updateTask() {
            if (--lookForFriends > 0) return;
            World world = mcc$get$world(silverfish);
            var random = silverfish.getRNG();
            BlockPos at = new BlockPos(silverfish);
            for (int y = 0; y <= 5 && y >= -5; y = (y <= 0 ? 1 : 0) - y) {
                for (int x = 0; x <= 10 && x >= -10; x = (x <= 0 ? 1 : 0) - x) {
                    for (int z = 0; z <= 10 && z >= -10; z = (z <= 0 ? 1 : 0) - z) {
                        BlockPos pos = at.add(x, y, z);
                        var state = world.getBlockState(pos);
                        if (state.getBlock() != Blocks.MONSTER_EGG) continue;
                        if (legacyconnector.v1_12_2.net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(world, silverfish)) world.destroyBlock(pos, true);
                        else world.setBlockState(pos, state.getValue(BlockSilverfish.VARIANT).getModelBlock(), 3);
                        if (random.nextBoolean()) return;
                    }
                }
            }
        }
    }
}
