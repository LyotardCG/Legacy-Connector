package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentHelper;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.effect.EntityLightningBolt;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySkeleton;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.AbstractHorse;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntitySkeletonHorse;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.DifficultyInstance;

/** The skeleton trap: a player within 10 blocks turns the lone horse into four horsemen. */
public class EntityAISkeletonRiders extends EntityAIBase {
    private final EntitySkeletonHorse horse;

    public EntityAISkeletonRiders(EntitySkeletonHorse horse) {
        this.horse = horse;
    }

    @Override
    public boolean shouldExecute() {
        return Entity.mcc$get$world(horse).isAnyPlayerWithinRangeAt(Entity.mcc$get$posX(horse), Entity.mcc$get$posY(horse), Entity.mcc$get$posZ(horse), 10.0D);
    }

    @Override
    public void updateTask() {
        var world = Entity.mcc$get$world(horse);
        DifficultyInstance difficulty = world.getDifficultyForLocation(new BlockPos(horse));
        horse.setTrap(false);
        horse.setHorseTamed(true);
        horse.setGrowingAge(0);
        world.addWeatherEffect(new EntityLightningBolt(world, Entity.mcc$get$posX(horse), Entity.mcc$get$posY(horse), Entity.mcc$get$posZ(horse), true));
        createSkeleton(difficulty, horse).startRiding(horse);
        for (int i = 0; i < 3; ++i) {
            AbstractHorse other = createHorse(difficulty);
            createSkeleton(difficulty, other).startRiding(other);
            other.addVelocity(horse.getRNG().nextGaussian() * 0.5D, 0.0D, horse.getRNG().nextGaussian() * 0.5D);
        }
    }

    private AbstractHorse createHorse(DifficultyInstance difficulty) {
        var other = new EntitySkeletonHorse(Entity.mcc$get$world(horse));
        other.onInitialSpawn(difficulty, null);
        other.setPosition(Entity.mcc$get$posX(horse), Entity.mcc$get$posY(horse), Entity.mcc$get$posZ(horse));
        Entity.mcc$set$hurtResistantTime(other, 60);
        other.enablePersistence();
        other.setHorseTamed(true);
        other.setGrowingAge(0);
        Entity.mcc$get$world(other).spawnEntity(other);
        return other;
    }

    private EntitySkeleton createSkeleton(DifficultyInstance difficulty, AbstractHorse mount) {
        var world = Entity.mcc$get$world(mount);
        var skeleton = new EntitySkeleton(world);
        skeleton.onInitialSpawn(difficulty, null);
        skeleton.setPosition(Entity.mcc$get$posX(mount), Entity.mcc$get$posY(mount), Entity.mcc$get$posZ(mount));
        Entity.mcc$set$hurtResistantTime(skeleton, 60);
        skeleton.enablePersistence();
        if (skeleton.getItemStackFromSlot(EntityEquipmentSlot.HEAD).isEmpty()) {
            skeleton.setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        }
        enchant(difficulty, skeleton, EntityEquipmentSlot.MAINHAND);
        enchant(difficulty, skeleton, EntityEquipmentSlot.HEAD);
        world.spawnEntity(skeleton);
        return skeleton;
    }

    private static void enchant(DifficultyInstance difficulty, EntitySkeleton skeleton, EntityEquipmentSlot slot) {
        int level = (int) (5.0F + difficulty.getClampedAdditionalDifficulty() * skeleton.getRNG().nextInt(18));
        skeleton.setItemStackToSlot(slot, EnchantmentHelper.addRandomEnchantment(skeleton.getRNG(), skeleton.getItemStackFromSlot(slot), level, false));
    }
}
