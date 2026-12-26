package testmod1710;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.MovingObjectPosition;

/** A mod's entity: every hook here is counted and then left to {@code super}. */
public class SuperCaller1710 extends Entity {
    public final Map<String, Integer> asked = new HashMap<>();

    public SuperCaller1710(net.minecraft.world.entity.Entity modern) {
        super(modern);
    }

    private void count(String hook) {
        asked.merge(hook, 1, Integer::sum);
    }

    @Override
    public void setVelocity(double x, double y, double z) {
        count("setVelocity");
        super.setVelocity(x, y, z);
    }

    @Override
    public void doBlockCollisions() {
        count("doBlockCollisions");
        super.doBlockCollisions();
    }

    @Override
    public void applyEntityCollision(Entity other) {
        count("applyEntityCollision");
        super.applyEntityCollision(other);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        count("getPickedResult");
        return super.getPickedResult(target);
    }

    @Override
    public void updateRiderPosition() {
        count("updateRiderPosition");
        super.updateRiderPosition();
    }

    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int increments) {
        count("setPositionAndRotation2");
        super.setPositionAndRotation2(x, y, z, yaw, pitch, increments);
    }
}
