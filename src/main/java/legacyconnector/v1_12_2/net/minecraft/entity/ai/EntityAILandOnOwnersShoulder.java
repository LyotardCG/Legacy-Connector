package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityShoulderRiding;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.player.PlayerCapabilities;

/** A tame pet that touches its owner climbs on the owner's shoulder. */
public class EntityAILandOnOwnersShoulder extends EntityAIBase {
    private final EntityShoulderRiding entity;
    private EntityPlayer owner;
    private boolean isSittingOnShoulder;

    public EntityAILandOnOwnersShoulder(EntityShoulderRiding entityIn) {
        this.entity = entityIn;
    }

    @Override
    public boolean shouldExecute() {
        // an owner that is no player has no shoulders
        return entity.getOwner() instanceof EntityPlayer p && !p.isSpectator() && !PlayerCapabilities.mcc$get$isFlying(EntityPlayer.mcc$get$capabilities(p))
                && !p.isInWater() && !entity.isSitting() && entity.canSitOnShoulder();
    }

    @Override
    public boolean isInterruptible() {
        return !isSittingOnShoulder;
    }

    @Override
    public void startExecuting() {
        owner = (EntityPlayer) entity.getOwner();
        isSittingOnShoulder = false;
    }

    @Override
    public void updateTask() {
        if (isSittingOnShoulder || entity.isSitting() || entity.getLeashed()) return;
        if (entity.getEntityBoundingBox().intersects(owner.getEntityBoundingBox())) isSittingOnShoulder = entity.setEntityOnShoulder(owner);
    }
}
