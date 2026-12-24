package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 1.16's {@code net.minecraft.util.RewindableStream} (SRG {@code ReuseableStream}), which 1.18 removed: a stream that can be read again, filled lazily
 * from the source stream and replayed from its cache (as 1.16 did). It fed the entity collision statics, which 1.18 changed to take a {@code List} of
 * shapes; {@link #collideBoundingBoxHeuristically}, {@code collideBoundingBox} and {@link #collideBoundingBoxLegacy} are those statics with 1.16's
 * signatures (the loader redirects the calls of {@code Entity}).
 */
public class RewindableStream1165<T> {
    private final List<T> cache = new ArrayList<>();
    private final Spliterator<T> source;

    public RewindableStream1165(Stream<T> stream) {
        this.source = stream.spliterator();
    }

    /** {@code getStream()}: the elements read so far, then the rest of the source (cached as it is read). */
    public Stream<T> getStream() {
        return StreamSupport.stream(new Spliterators.AbstractSpliterator<T>(Long.MAX_VALUE, 0) {
            private int index;

            @Override
            public boolean tryAdvance(java.util.function.Consumer<? super T> action) {
                synchronized (RewindableStream1165.this) {
                    if (index >= cache.size() && !source.tryAdvance(cache::add)) return false;
                    action.accept(cache.get(index++));
                    return true;
                }
            }
        }, false);
    }

    /** Every element (the source read to its end). */
    public List<T> toList() {
        Iterator<T> it = getStream().iterator();
        while (it.hasNext()) it.next();
        synchronized (this) {
            return List.copyOf(cache);
        }
    }

    /**
     * {@code Entity.collideBoundingBoxHeuristically(entity, movement, box, level, context, entityShapes)}: the movement clipped by the blocks, the world
     * border and the given entity shapes. 1.18's {@code Entity.collideBoundingBox} does the same; it takes the collision context from the entity.
     */
    @SuppressWarnings("unchecked")
    public static Vec3 collideBoundingBoxHeuristically(Entity entity, Vec3 movement, AABB box, Level level, CollisionContext context, RewindableStream1165<?> shapes) {
        return Entity.collideBoundingBox(entity, movement, box, level, (List<VoxelShape>) shapes.toList());
    }

    /** {@code Entity.collideBoundingBox(movement, box, level, context, entityShapes)}: as above, without an entity. */
    public static Vec3 collideBoundingBox(Vec3 movement, AABB box, net.minecraft.world.level.LevelReader level, CollisionContext context, RewindableStream1165<?> shapes) {
        if (level instanceof Level l) return collideBoundingBoxHeuristically(null, movement, box, l, context, shapes);
        List<VoxelShape> all = new ArrayList<>(toShapes(shapes));
        for (VoxelShape s : level.getBlockCollisions(null, box.expandTowards(movement))) all.add(s);
        return clip(movement, box, all);
    }

    /** {@code Entity.collideBoundingBoxLegacy(movement, box, shapes)}: the movement clipped by the shapes alone (1.16's axis order). */
    public static Vec3 collideBoundingBoxLegacy(Vec3 movement, AABB box, RewindableStream1165<?> shapes) {
        return clip(movement, box, toShapes(shapes));
    }

    @SuppressWarnings("unchecked")
    private static List<VoxelShape> toShapes(RewindableStream1165<?> shapes) {
        return (List<VoxelShape>) shapes.toList();
    }

    private static Vec3 clip(Vec3 movement, AABB box, List<VoxelShape> shapes) {
        double x = movement.x;
        double y = movement.y;
        double z = movement.z;
        if (y != 0.0D) {
            y = Shapes.collide(Direction.Axis.Y, box, shapes, y);
            if (y != 0.0D) box = box.move(0.0D, y, 0.0D);
        }
        boolean zFirst = Math.abs(x) < Math.abs(z);
        if (zFirst && z != 0.0D) {
            z = Shapes.collide(Direction.Axis.Z, box, shapes, z);
            if (z != 0.0D) box = box.move(0.0D, 0.0D, z);
        }
        if (x != 0.0D) {
            x = Shapes.collide(Direction.Axis.X, box, shapes, x);
            if (!zFirst && x != 0.0D) box = box.move(x, 0.0D, 0.0D);
        }
        if (!zFirst && z != 0.0D) z = Shapes.collide(Direction.Axis.Z, box, shapes, z);
        return new Vec3(x, y, z);
    }
}
