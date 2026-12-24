package org.kylepitcock.legacyconnector.v1_16_5.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * MOD COMPAT (Astral Sorcery 1.16.5, checked against 1.13.12; mod id "astralsorcery"): the mod's collision handlers (the Aevitas mantle's walkable air
 * under a player) reached 1.16's movement through two JavaScript coremods, whose targets 1.17 replaced:
 * <ul>
 * <li>{@code add_custom_entity_collision}: {@code ASMHookEndpoint.wrapCustomEntityCollision(Vec3, Entity)} after the allowed movement of
 * {@code Entity.collideBoundingBoxHeuristically}'s first branch, taken for a movement along at most one axis;</li>
 * <li>{@code add_custom_voxel_collision}: the mod's extra boxes ({@code CollisionManager.getAdditionalBoundingBoxes}) handed out as collision shapes by
 * the block collision stream ({@code VoxelShapeSpliterator}), each one that touches the stream's area grown by 1e-7, which the other branch (any other
 * movement) collided with.</li>
 * </ul>
 * 1.21 sends every movement through {@code Entity.collideBoundingBox}; {@code AstralCollision1165Mixin} does the same two things there (the boxes join the colliders {@code collectColliders} gathers), chosen by the
 * same test. Collision checks other than movement (1.16's other users of the stream) are not covered. Does nothing without the mod.
 */
public final class AstralCollision1165 {
    private static final String ENDPOINT = "hellfirepvp.astralsorcery.common.util.ASMHookEndpoint";
    private static final String MANAGER = "hellfirepvp.astralsorcery.common.util.collision.CollisionManager";
    private static volatile boolean resolved;
    private static MethodHandle entityHook;
    private static MethodHandle needs;
    private static MethodHandle boxes;
    private static int failures;

    private AstralCollision1165() {}

    /** 1.16's {@code collideBoundingBoxHeuristically} took its first branch (and the entity hook) when two of the three components were zero. */
    public static boolean alongOneAxis(Vec3 movement) {
        boolean x = movement.x == 0.0, y = movement.y == 0.0, z = movement.z == 0.0;
        return x && y || x && z || y && z;
    }

    /** The entity hook on the allowed movement of a movement along one axis. */
    public static Vec3 wrap(Vec3 allowed, Entity entity, Vec3 movement) {
        if (entity == null || !alongOneAxis(movement) || !resolve()) return allowed;
        try {
            Vec3 out = (Vec3) entityHook.invokeExact(allowed, entity);
            return out == null ? allowed : out;
        } catch (Throwable t) {
            return failed(t, allowed);
        }
    }

    /** The block collisions of any other movement, with the mod's extra boxes that touch {@code area} appended. */
    public static List<VoxelShape> withExtraBoxes(List<VoxelShape> blocks, Entity entity, Vec3 movement, AABB area) {
        List<VoxelShape> extra = extraBoxes(entity, movement, area);
        if (extra.isEmpty()) return blocks;
        List<VoxelShape> all = new ArrayList<>(blocks);
        all.addAll(extra);
        return all;
    }

    /** The mod's extra boxes that touch {@code area}, for a movement along more than one axis; empty otherwise. */
    static List<VoxelShape> extraBoxes(Entity entity, Vec3 movement, AABB area) {
        if (entity == null || movement == null || alongOneAxis(movement) || !resolve()) return List.of();
        try {
            if (!(boolean) needs.invokeExact(entity)) return List.of();
            @SuppressWarnings("unchecked")
            List<AABB> list = (List<AABB>) boxes.invokeExact(entity);
            if (list == null || list.isEmpty()) return List.of();
            VoxelShape reach = Shapes.create(area.inflate(1.0E-7));
            List<VoxelShape> extra = new ArrayList<>(list.size());
            for (AABB box : list) {
                VoxelShape shape = Shapes.create(box);
                if (Shapes.joinIsNotEmpty(shape, reach, BooleanOp.AND)) extra.add(shape);
            }
            return extra;
        } catch (Throwable t) {
            return failed(t, List.of());
        }
    }

    /**
     * The movement the outermost collision call of this thread is working on ({@code Entity.collideBoundingBox}, or Lithium's
     * {@code lithium$CollideMovement}, which Lithium's {@code collideBoundingBox} calls and its {@code Entity.collide} redirect calls directly), and
     * how deep the calls nest: the entity hook runs once, on the outermost result.
     */
    private static final ThreadLocal<Vec3> MOVEMENT = new ThreadLocal<>();
    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    public static void enter(Vec3 movement) {
        int[] depth = DEPTH.get();
        if (depth[0] <= 0 || depth[0] > 16) { // > 16: a call that threw never left; start over
            depth[0] = 0;
            MOVEMENT.set(movement);
        }
        depth[0]++;
    }

    /** The end of a collision call: the outermost one gets the entity hook on its result. */
    public static Vec3 leave(Vec3 allowed, Entity entity, Vec3 movement) {
        int[] depth = DEPTH.get();
        if (--depth[0] > 0) return allowed;
        depth[0] = 0;
        MOVEMENT.remove();
        return wrap(allowed, entity, movement);
    }

    /**
     * Lithium (its collision mixin overwrites {@code collideBoundingBox} and never calls {@code collectColliders}) adds the entity collisions of a
     * movement once, through {@code LithiumEntityCollisions.appendEntityCollisions(list, level, entity, area)}; the mod's extra boxes join that list,
     * which Lithium collides with on every axis after the blocks, as {@link #withExtraBoxes} does on the vanilla path.
     */
    public static void appendForLithium(List<VoxelShape> collisions, Entity entity, AABB area) {
        if (collisions == null || area == null) return;
        collisions.addAll(extraBoxes(entity, MOVEMENT.get(), area));
    }

    private static <T> T failed(Throwable t, T fallback) {
        if (t instanceof Error e && !(e instanceof LinkageError)) throw e;
        if (failures++ < 3) org.slf4j.LoggerFactory.getLogger("LegacyConnector/Compat").warn("Astral Sorcery's collision hook failed", t);
        if (failures > 20) entityHook = null;
        return fallback;
    }

    private static boolean resolve() {
        if (!resolved) {
            synchronized (AstralCollision1165.class) {
                if (!resolved) {
                    try {
                        ClassLoader loader = AstralCollision1165.class.getClassLoader();
                        Class<?> endpoint = Class.forName(ENDPOINT, true, loader);
                        Class<?> manager = Class.forName(MANAGER, true, loader);
                        var lookup = MethodHandles.publicLookup();
                        entityHook = lookup.findStatic(endpoint, "wrapCustomEntityCollision", MethodType.methodType(Vec3.class, Vec3.class, Entity.class));
                        needs = lookup.findStatic(manager, "needsCustomCollision", MethodType.methodType(boolean.class, Entity.class));
                        boxes = lookup.findStatic(manager, "getAdditionalBoundingBoxes", MethodType.methodType(List.class, Entity.class));
                    } catch (ClassNotFoundException | NoSuchMethodException | IllegalAccessException | LinkageError absent) {
                        entityHook = null; // not installed, or another version without these hooks (the 1.12.2 mod)
                    }
                    resolved = true;
                }
            }
        }
        return entityHook != null;
    }
}
