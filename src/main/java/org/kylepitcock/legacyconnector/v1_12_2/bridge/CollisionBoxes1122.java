package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.world.GetCollisionBoxesEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The collision boxes 1.12.2 handlers of {@code GetCollisionBoxesEvent} add for a moving entity. The modern movement gathers the block
 * shapes itself, so the handlers get the event with the entity's movement box and an empty list; what they add joins the movement's
 * collisions.
 */
public final class CollisionBoxes1122 {
    private static final ThreadLocal<Boolean> IN = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final java.util.concurrent.atomic.AtomicInteger FAILURES = new java.util.concurrent.atomic.AtomicInteger();

    private CollisionBoxes1122() {}

    public static List<VoxelShape> extend(Entity entity, Vec3 movement, List<VoxelShape> shapes) {
        if (IN.get() || !MinecraftForge.EVENT_BUS.mcc$hasListeners(GetCollisionBoxesEvent.class)) return shapes;
        var world = WorldBridge1122.wrap(entity.level());
        var legacy = world == null ? null : EntityBridge1122.wrap(entity);
        if (legacy == null) return shapes;
        List<AxisAlignedBB> added = new ArrayList<>();
        IN.set(Boolean.TRUE);
        try {
            MinecraftForge.EVENT_BUS.post(new GetCollisionBoxesEvent(world, legacy, AxisAlignedBB.mcc$of(entity.getBoundingBox().expandTowards(movement)), added));
        } catch (RuntimeException | LinkageError e) {
            if (FAILURES.incrementAndGet() <= 3) {
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/1.12.2").warn("A GetCollisionBoxesEvent handler failed", e);
            }
            return shapes;
        } finally {
            IN.set(Boolean.FALSE);
        }
        if (added.isEmpty()) return shapes;
        List<VoxelShape> out = new ArrayList<>(shapes.size() + added.size());
        out.addAll(shapes);
        for (AxisAlignedBB box : added) if (box != null) out.add(Shapes.create(box.mcc$modern()));
        return out;
    }
}
