package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import net.minecraft.world.entity.Mob;

public class EntityJumpHelper {
    protected final EntityLiving entity;

    public EntityJumpHelper(EntityLiving entity) {
        this.entity = entity;
    }

    public void setJumping() {
        if (entity.mcc$entity instanceof Mob m) m.getJumpControl().jump();
    }

    /** Hands the jump to the mob. The host does it each tick after the mob's AI, unless the mob's own AI did it. */
    public void doJump() {
        if (!(entity.mcc$entity instanceof Mob m)) return;
        entity.mcc$applyJump();
        m.getJumpControl().tick();
        entity.mcc$ranHelper(4, getClass() != EntityJumpHelper.class);
    }
}
