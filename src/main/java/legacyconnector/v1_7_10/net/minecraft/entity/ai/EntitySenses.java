package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.entity.Mob;

/** Line-of-sight checks, cached per tick by the host's sensing. */
public class EntitySenses {
    private final EntityLiving entity;
    private final EntityLivingBase looker;

    public EntitySenses(EntityLiving entity) {
        this.entity = entity;
        this.looker = entity;
    }

    /** Until 1.5.2 every living entity had one. */
    public EntitySenses(EntityLivingBase looker) {
        this.entity = looker instanceof EntityLiving mob ? mob : null;
        this.looker = looker;
    }

    public void clearSensingCache() {
    }

    public boolean canSee(Entity target) {
        if (target == null || target.mcc$entity == null) return false;
        if (looker.mcc$entity instanceof Mob m) return m.getSensing().hasLineOfSight(target.mcc$entity);
        return looker.mcc$entity != null && looker.mcc$entity instanceof net.minecraft.world.entity.LivingEntity l && l.hasLineOfSight(target.mcc$entity);
    }
}
