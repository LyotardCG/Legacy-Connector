package testmod1122;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.material.EnumPushReaction;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;

/** A mod's entity: every hook here is counted and then left to {@code super}. */
public class SuperCaller extends Entity {
    public final Map<String, Integer> asked = new HashMap<>();

    public SuperCaller(net.minecraft.world.entity.Entity modern) {
        super(modern);
    }

    private void count(String hook) {
        asked.merge(hook, 1, Integer::sum);
    }

    @Override
    public void doBlockCollisions() {
        count("doBlockCollisions");
        super.doBlockCollisions();
    }

    @Override
    public void applyOrientationToEntity(Entity passenger) {
        count("applyOrientationToEntity");
        super.applyOrientationToEntity(passenger);
    }

    @Override
    public void applyEntityCollision(Entity other) {
        count("applyEntityCollision");
        super.applyEntityCollision(other);
    }

    @Override
    public void updateRiderPosition() {
        count("updateRiderPosition");
        super.updateRiderPosition();
    }

    @Override
    public EnumPushReaction getPushReaction() {
        count("getPushReaction");
        return super.getPushReaction();
    }

    @Override
    public boolean canBeAttackedWithItem() {
        count("canBeAttackedWithItem");
        return super.canBeAttackedWithItem();
    }

    @Override
    public boolean isImmuneToExplosions() {
        count("isImmuneToExplosions");
        return super.isImmuneToExplosions();
    }

    @Override
    public boolean getIsInvulnerable() {
        count("getIsInvulnerable");
        return super.getIsInvulnerable();
    }

    @Override
    public void setPositionAndRotationDirect(double x, double y, double z, float yaw, float pitch, int increments, boolean teleport) {
        count("setPositionAndRotationDirect");
        super.setPositionAndRotationDirect(x, y, z, yaw, pitch, increments, teleport);
    }

    @Override
    public void handleStatusUpdate(byte id) {
        count("handleStatusUpdate");
        super.handleStatusUpdate(id);
    }
}
