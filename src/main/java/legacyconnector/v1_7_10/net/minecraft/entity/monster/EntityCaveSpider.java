package legacyconnector.v1_7_10.net.minecraft.entity.monster;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.IEntityLivingData;
import legacyconnector.v1_7_10.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_7_10.net.minecraft.potion.Potion;
import legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_7_10.net.minecraft.world.EnumDifficulty;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** 1.7.10 cave spider: a small spider. */
public class EntityCaveSpider extends EntitySpider {
    /** View of a modern vanilla mob (mods test and cast vanilla mobs against this class). */
    public EntityCaveSpider(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    public EntityCaveSpider(World world) {
        super(world);
        setSize(0.7F, 0.5F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(12.0D);
    }

    /** Its bite poisons: 7 seconds on normal, 15 on hard. */
    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (!super.attackEntityAsMob(target)) return false;
        if (mcc$hosted() && target instanceof EntityLivingBase living) {
            EnumDifficulty difficulty = World.mcc$get$difficultySetting(mcc$world());
            int seconds = difficulty == EnumDifficulty.NORMAL ? 7 : difficulty == EnumDifficulty.HARD ? 15 : 0;
            if (seconds > 0) living.addPotionEffect(new PotionEffect(Potion.poison.id, seconds * 20, 0));
        }
        return true;
    }

    /** No skeleton on its back and no effect; only a mod's own setup of 1.5.2 and older is asked. */
    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        initCreature();
        return data;
    }

    @Override
    public void initCreature() {}
}
