package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import net.minecraft.world.entity.Mob;

/** The jump helper over the mob's modern jump control. */
public class EntityJumpHelper {
    private final EntityLiving entity;
    protected boolean isJumping;

    public EntityJumpHelper(EntityLiving entity) {
        this.entity = entity;
    }

    public void setJumping() {
        isJumping = true;
        if (getClass() == EntityJumpHelper.class && entity.mcc$entity instanceof Mob m) m.getJumpControl().jump();
    }

    /** Hands the jump to the entity. The mob does it each tick, a mod may do it earlier. */
    public void doJump() {
        if (getClass() == EntityJumpHelper.class && entity.mcc$entity instanceof Mob m) {
            isJumping = false;
            m.getJumpControl().tick();
            return;
        }
        entity.setJumping(isJumping);
        isJumping = false;
    }
}
