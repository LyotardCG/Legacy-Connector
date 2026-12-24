package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.util.MovingObjectPosition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites.Site;

/**
 * 1.7.10 coremod places of block collision outside a block's own space: coremods that let a block reach into other blocks' space (a large door, a
 * multi-block structure whose one block owns a box spanning several) patched the world's ray trace, the collision box list, the item block's placement
 * and the chunk's block change, and kept per-chunk lists of such blocks of their own. The places:
 * <ul>
 * <li>{@code World.rayTraceBlocks}: told where a trace runs from and to, and asked at its returns for the hit (theirs when nearer) -> the end of
 * {@code BlockGetter.clip} on a level, asked once for the game's hit (a miss is offered as none);</li>
 * <li>{@code World.getCollidingBoundingBoxes}, after the blocks' boxes: hooks add boxes to the list -> appended to {@code getBlockCollisions} while an entity
 * moves (the queries 1.7.10 asked the method from, as {@code CoremodSites.COLLISION_BOXES});</li>
 * <li>{@code ItemBlock.onItemUse}, where the game would place: false keeps the block out -> the legacy item block's placement and
 * {@code BlockItem.place} before {@code placeBlock};</li>
 * <li>{@code Chunk.setBlock}, before the change: false leaves the block as it is -> {@code LevelChunk.setBlockState} first thing (a change to the same
 * state is no change, as 1.7.10 returned early for the same block and metadata).</li>
 * </ul>
 * Nothing here knows a mod: the hooks are the methods those coremods called on their handler (instance hooks, see {@code CoremodSites.INSTANCE}).
 */
public final class CoremodSitesCollision {
    private static final Class<?> WORLD = legacyconnector.v1_7_10.net.minecraft.world.World.class;
    private static final Class<?> VEC3 = legacyconnector.v1_7_10.net.minecraft.util.Vec3.class;
    private static final Class<?> BOX = legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB.class;
    private static final Class<?> ENTITY = legacyconnector.v1_7_10.net.minecraft.entity.Entity.class;
    private static final Class<?> PLAYER = legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer.class;
    private static final Class<?> BLOCK = legacyconnector.v1_7_10.net.minecraft.block.Block.class;
    private static final Class<?> STACK = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.class;
    private static final Class<?> CHUNK = legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk.class;

    private static final String RAY = "net/minecraft/world/World.func_147447_a(Lnet/minecraft/util/Vec3;Lnet/minecraft/util/Vec3;ZZZ)Lnet/minecraft/util/MovingObjectPosition;#";

    private CoremodSitesCollision() {}

    /** World.rayTraceBlocks, first thing: where the trace runs. Values: from, to. */
    public static final Site RAY_START = CoremodSites.site("block ray trace: start", new Class<?>[] {VEC3, VEC3}, RAY + "head").plain();

    /**
     * World.rayTraceBlocks, at its returns (the first block, a block hit in the loop, the last block passed without a box): the hooks answer the hit.
     * Values: world, the hit (null: none). Plain keys: every occurrence of each ({@code @2}...); a hook method taken at several of them is asked once,
     * at the end, for what those returns together answered.
     */
    public static final Site RAY_RESULT = CoremodSites.site("block ray trace: result", new Class<?>[] {WORLD, MovingObjectPosition.class},
            RAY + "after:ifnull", RAY + "after:if_icmpne", RAY + "after:goto").returns(MovingObjectPosition.class).plain();

    /** World.getCollidingBoundingBoxes, after the blocks' boxes: hooks add boxes to the list. Values: world, region, the list, entity. */
    public static final Site EXTRA_BOXES = CoremodSites.site("extra collision boxes", new Class<?>[] {WORLD, BOX, List.class, ENTITY},
            "net/minecraft/world/World.func_72945_a(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/AxisAlignedBB;)Ljava/util/List;#after:goto").plain();

    /** ItemBlock.onItemUse, where the game would place: false keeps the block out. Values: stack, player, world, block, x, y, z, side. */
    public static final Site PLACE_ALLOWED = CoremodSites.site("item block may place",
            new Class<?>[] {STACK, PLAYER, WORLD, BLOCK, int.class, int.class, int.class, int.class},
            "net/minecraft/item/ItemBlock.func_77648_a(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;IIIIFFF)Z#after:ifeq")
            .returns(boolean.class).plain();

    /**
     * Chunk.setBlock, after the old block's pre-destroy and before the change: false leaves the block as it is. Values: chunk, x, y, z (world
     * coordinates), the old block, the new block.
     */
    public static final Site CHANGE_ALLOWED = CoremodSites.site("chunk block may change",
            new Class<?>[] {CHUNK, int.class, int.class, int.class, BLOCK, BLOCK},
            "net/minecraft/world/chunk/Chunk.func_150807_a(IIILnet/minecraft/block/Block;I)Z#after:invokevirtual net/minecraft/block/Block.func_149725_f(Lnet/minecraft/world/World;IIII)V")
            .returns(boolean.class).plain();

    /** Set while a hook runs from a place here (a hook that traces or collides itself gets the game's own answer, not itself again). */
    private static final ThreadLocal<Boolean> IN_HOOK = new ThreadLocal<>();

    /** Loads the class (the start report lists its places). */
    static void touch() {}

    // ---------------------------------------------------------------- ray trace

    /** {@code BlockGetter.clip} on a level: the hooks' hit for the trace, or the game's. */
    public static BlockHitResult clip(Level level, ClipContext context, BlockHitResult hit) {
        if (hit == null || !RAY_RESULT.active() || IN_HOOK.get() != null) return hit;
        IN_HOOK.set(Boolean.TRUE);
        try {
            Vec3 from = context.getFrom();
            Vec3 to = context.getTo();
            if (RAY_START.active()) RAY_START.fire(legacy(from), legacy(to));
            Object given = legacy(hit);
            Object answer = RAY_RESULT.modify(1, legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level), given);
            return answer == given ? hit : modern(answer, hit, to);
        } finally {
            IN_HOOK.remove();
        }
    }

    private static legacyconnector.v1_7_10.net.minecraft.util.Vec3 legacy(Vec3 v) {
        return legacyconnector.v1_7_10.net.minecraft.util.Vec3.createVectorHelper(v.x, v.y, v.z);
    }

    /** The legacy hit of a block hit; null for a miss (1.7.10's trace answered null when it hit nothing). */
    static MovingObjectPosition legacy(BlockHitResult hit) {
        if (hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos pos = hit.getBlockPos();
        return new MovingObjectPosition(pos.getX(), pos.getY(), pos.getZ(), hit.getDirection().get3DDataValue(), legacy(hit.getLocation()));
    }

    /** The modern hit of a hook's answer: the game's when it names the same block and side, a miss when it names none. */
    static BlockHitResult modern(Object answer, BlockHitResult hit, Vec3 to) {
        boolean missed = hit.getType() == HitResult.Type.MISS;
        if (!(answer instanceof MovingObjectPosition mop) || mop.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            return missed ? hit : BlockHitResult.miss(to, hit.getDirection(), hit.getBlockPos());
        }
        Direction side = Direction.from3DDataValue(mop.sideHit);
        BlockPos pos = new BlockPos(mop.blockX, mop.blockY, mop.blockZ);
        if (!missed && hit.getBlockPos().equals(pos) && hit.getDirection() == side) return hit;
        Vec3 location = mop.hitVec != null ? new Vec3(mop.hitVec.xCoord, mop.hitVec.yCoord, mop.hitVec.zCoord) : Vec3.atCenterOf(pos);
        return new BlockHitResult(location, side, pos, false);
    }

    // ---------------------------------------------------------------- collision boxes

    /** The block collisions of a region with the boxes hooks add (during an entity's movement; other queries keep the game's answer). */
    public static Iterable<VoxelShape> withExtraBoxes(Level level, net.minecraft.world.entity.Entity entity, AABB region, Iterable<VoxelShape> shapes) {
        if (entity == null || !CoremodSites.inMovement() || !EXTRA_BOXES.active() || IN_HOOK.get() != null) return shapes;
        Object legacyEntity = EntityBridge.wrap(entity);
        if (legacyEntity == null) return shapes;
        List<Object> boxes = new ArrayList<>();
        IN_HOOK.set(Boolean.TRUE);
        try {
            EXTRA_BOXES.fire(legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level),
                    legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB.mcc$of(region), boxes, legacyEntity);
        } finally {
            IN_HOOK.remove();
        }
        return withBoxes(shapes, boxes);
    }

    /** {@code shapes} and the boxes (legacy boxes; flat or inverted ones have no volume and are left out, as the modern callers need bounds). */
    static Iterable<VoxelShape> withBoxes(Iterable<VoxelShape> shapes, List<?> boxes) {
        if (boxes.isEmpty()) return shapes;
        List<VoxelShape> out = new ArrayList<>();
        for (VoxelShape s : shapes) out.add(s);
        int game = out.size();
        for (Object box : boxes) {
            if (box instanceof legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB b) {
                VoxelShape shape = Shapes.create(b.mcc$modern());
                if (!shape.isEmpty()) out.add(shape);
            }
        }
        return out.size() == game ? shapes : out;
    }

    // ---------------------------------------------------------------- placement and block changes

    /** {@link #PLACE_ALLOWED} for a placement (legacy values): false when a hook keeps the block out. */
    public static boolean placeAllowed(Object stack, Object player, Object world, Object block, int x, int y, int z, int side) {
        if (!PLACE_ALLOWED.active() || player == null || block == null) return true;
        return !PLACE_ALLOWED.vetoes(stack, player, world, block, x, y, z, side);
    }

    /** {@link #PLACE_ALLOWED} for a modern placement: false when a hook keeps the block out. */
    public static boolean placeAllowed(net.minecraft.world.item.context.BlockPlaceContext context, BlockState state) {
        if (!PLACE_ALLOWED.active() || context.getPlayer() == null) return true;
        BlockPos pos = context.getClickedPos();
        return placeAllowed(legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(context.getItemInHand()), EntityBridge.wrap(context.getPlayer()),
                legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(context.getLevel()), BlockBridge.legacyBlock(state), pos.getX(), pos.getY(), pos.getZ(),
                context.getClickedFace().get3DDataValue());
    }

    /** {@link #CHANGE_ALLOWED}: false when a hook leaves the block as it is. */
    public static boolean changeAllowed(LevelChunk chunk, BlockPos pos, BlockState state) {
        if (!CHANGE_ALLOWED.active() || !CoremodSitesWorld.ownThread(chunk.getLevel())) return true;
        BlockState old = chunk.getBlockState(pos);
        if (old == state) return true;
        return !CHANGE_ALLOWED.vetoes(CoremodSitesWorld.view(chunk), pos.getX(), pos.getY(), pos.getZ(), BlockBridge.legacyBlock(old),
                BlockBridge.legacyBlock(state));
    }
}
