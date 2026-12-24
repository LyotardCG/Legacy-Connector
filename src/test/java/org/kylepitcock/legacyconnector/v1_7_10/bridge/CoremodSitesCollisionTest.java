package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.invoke.MethodHandle;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.util.MovingObjectPosition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.core.LegacyModRecord;
import org.kylepitcock.legacyconnector.core.LegacyMods;

/**
 * The collision places against the hooks a chunk collision coremod put into World, ItemBlock and Chunk in 1.7.10 (read off the transformed classes): the
 * hook list's keys land on the places, an instance hook binds to its handler through the getter, and the hits and boxes convert both ways.
 */
class CoremodSitesCollisionTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final String RAY = "net/minecraft/world/World.func_147447_a(Lnet/minecraft/util/Vec3;Lnet/minecraft/util/Vec3;ZZZ)Lnet/minecraft/util/MovingObjectPosition;#";
    private static final String H = "mod/chunk/Collision";
    private static final String OP = "instance:" + H + ".get()L" + H + ";";
    private static final String RESULT = "(Lnet/minecraft/world/World;Lnet/minecraft/util/MovingObjectPosition;)Lnet/minecraft/util/MovingObjectPosition;";

    /** The hook list lines (key, method, desc) as the loader wrote them for the coremod, in place order. */
    private static final String[][] LINES = {
        {RAY + "head", "setRayTraceInfos", "(Lnet/minecraft/util/Vec3;Lnet/minecraft/util/Vec3;)V"},
        {RAY + "after:ifnull", "getRayTraceResult", RESULT},
        {RAY + "after:if_icmpne", "getRayTraceResult", RESULT},
        {RAY + "after:ifnull@2", "getRayTraceResult", RESULT},
        {RAY + "after:goto", "getRayTraceResult", RESULT},
        {"net/minecraft/world/World.func_72945_a(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/AxisAlignedBB;)Ljava/util/List;#after:goto", "getCollisionBoundingBoxes",
            "(Lnet/minecraft/world/World;Lnet/minecraft/util/AxisAlignedBB;Ljava/util/List;Lnet/minecraft/entity/Entity;)V"},
        {"net/minecraft/item/ItemBlock.func_77648_a(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;IIIIFFF)Z#after:ifeq",
            "canPlaceBlockAt", "(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;Lnet/minecraft/block/Block;IIII)Z"},
        {"net/minecraft/world/chunk/Chunk.func_150807_a(IIILnet/minecraft/block/Block;I)Z#after:invokevirtual net/minecraft/block/Block.func_149725_f(Lnet/minecraft/world/World;IIII)V",
            "updateCoordinates", "(Lnet/minecraft/world/chunk/Chunk;IIILnet/minecraft/block/Block;Lnet/minecraft/block/Block;)Z"},
    };

    private static List<String> taken(CoremodHookIndex index, String field) throws Exception {
        String[] keys = switch (field) {
            case "RAY_START" -> new String[] {LINES[0][0]};
            case "RAY_RESULT" -> new String[] {RAY + "after:ifnull", RAY + "after:if_icmpne", RAY + "after:goto"};
            case "EXTRA_BOXES" -> new String[] {LINES[5][0]};
            case "PLACE_ALLOWED" -> new String[] {LINES[6][0]};
            default -> new String[] {LINES[7][0]};
        };
        Set<CoremodSites.Listed> earlier = Collections.newSetFromMap(new IdentityHashMap<>());
        List<String> out = new ArrayList<>();
        for (CoremodSites.Listed l : index.take(keys, earlier)) {
            assertEquals(OP, l.op(), field);
            out.add(l.name());
        }
        return out;
    }

    @Test
    void theCoremodsHooksLandOnThePlaces() throws Exception {
        CoremodHookIndex index = new CoremodHookIndex();
        for (String[] l : LINES) index.add(l[0] + "\t" + H + "\t" + l[1] + "\t" + l[2] + "\t" + OP);
        assertEquals(List.of("setRayTraceInfos"), taken(index, "RAY_START"));
        // every return of the trace is taken (a plain key takes each occurrence), and the hook method once: the place asks it once
        assertEquals(List.of("getRayTraceResult"), taken(index, "RAY_RESULT"));
        assertEquals(List.of("getCollisionBoundingBoxes"), taken(index, "EXTRA_BOXES"));
        assertEquals(List.of("canPlaceBlockAt"), taken(index, "PLACE_ALLOWED"));
        assertEquals(List.of("updateCoordinates"), taken(index, "CHANGE_ALLOWED"));
    }

    /** A handler like the coremods': one object made on first use, asked through a static getter. */
    public static final class Handler {
        static Handler instance;
        static int made;
        int asked;

        public static Handler get() {
            if (instance == null) {
                instance = new Handler();
                made++;
            }
            return instance;
        }

        public boolean mayChange(int x, int y) {
            asked++;
            return x != 7;
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void anInstanceHookIsCalledOnWhatItsGetterAnswers() throws Throwable {
        Field modsField = LegacyMods.class.getDeclaredField("MODS");
        modsField.setAccessible(true);
        List<LegacyModRecord> mods = (List<LegacyModRecord>) modsField.get(null);
        List<LegacyModRecord> previous = new ArrayList<>(mods);
        var meta = new com.google.gson.JsonObject();
        meta.addProperty("modernId", "test");
        LegacyModRecord rec = new LegacyModRecord("1.7.10", "test", Handler.class.getName(), null, null, meta);
        rec.mainClass = Handler.class;
        Handler.instance = null;
        Handler.made = 0;
        try {
            mods.clear();
            mods.add(rec);
            String owner = Handler.class.getName().replace('.', '/');
            var listed = new CoremodSites.Listed("x#head", owner, "mayChange", "(II)Z", "instance:" + owner + ".get()L" + owner + ";");
            Method bind = CoremodSites.class.getDeclaredMethod("bind", CoremodSites.Listed.class, Class[].class, boolean.class, Class.class, String.class);
            bind.setAccessible(true);
            Object bound = bind.invoke(null, listed, new Class<?>[] {int.class, int.class}, false, boolean.class, null);
            assertNotNull(bound, "the instance hook binds");
            // the getter is asked at the call, not at the bind (a handler made late is found)
            assertEquals(0, Handler.made);
            Field handleField = bound.getClass().getDeclaredField("handle");
            handleField.setAccessible(true);
            MethodHandle handle = (MethodHandle) handleField.get(bound);
            assertEquals(Boolean.FALSE, handle.invoke(new Object[] {7, 1}));
            assertEquals(Boolean.TRUE, handle.invoke(new Object[] {3, 1}));
            assertEquals(1, Handler.made);
            assertEquals(2, Handler.instance.asked);
            Field opField = bound.getClass().getDeclaredField("op");
            opField.setAccessible(true);
            assertEquals("", opField.get(bound), "no arithmetic op for an instance hook");
        } finally {
            mods.clear();
            mods.addAll(previous);
        }
    }

    @Test
    void hitsConvertBothWays() {
        BlockPos pos = new BlockPos(3, 70, -5);
        BlockHitResult hit = new BlockHitResult(new Vec3(3.5, 70.2, -4.0), Direction.SOUTH, pos, false);
        MovingObjectPosition mop = CoremodSitesCollision.legacy(hit);
        assertEquals(3, mop.blockX);
        assertEquals(70, mop.blockY);
        assertEquals(-5, mop.blockZ);
        assertEquals(3, mop.sideHit);
        Vec3 to = new Vec3(10, 70, 10);
        // the same block and side: the game's own hit
        assertSame(hit, CoremodSitesCollision.modern(mop, hit, to));
        // another block (a box reaching into the trace from a block further on): that block, at the hook's hit point
        MovingObjectPosition other = new MovingObjectPosition(4, 71, -5, 4, legacyconnector.v1_7_10.net.minecraft.util.Vec3.createVectorHelper(4.0, 71.5, -4.5));
        BlockHitResult moved = CoremodSitesCollision.modern(other, hit, to);
        assertEquals(new BlockPos(4, 71, -5), moved.getBlockPos());
        assertEquals(Direction.WEST, moved.getDirection());
        assertEquals(4.0, moved.getLocation().x, 1e-9);
        // a miss is offered as none, and none answered keeps it a miss
        BlockHitResult miss = BlockHitResult.miss(to, Direction.UP, BlockPos.containing(to));
        assertNull(CoremodSitesCollision.legacy(miss));
        assertSame(miss, CoremodSitesCollision.modern(null, miss, to));
        // a hit the hooks took away is a miss at the end of the trace
        assertEquals(HitResult.Type.MISS, CoremodSitesCollision.modern(null, hit, to).getType());
        // a hook's hit where the game found none
        assertEquals(new BlockPos(4, 71, -5), CoremodSitesCollision.modern(other, miss, to).getBlockPos());
    }

    @Test
    void addedBoxesJoinTheGamesShapes() {
        List<VoxelShape> game = List.of(Shapes.block());
        List<Object> boxes = new ArrayList<>();
        assertSame(game, CoremodSitesCollision.withBoxes(game, boxes), "nothing added: the game's answer");
        boxes.add(legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB.mcc$of(new AABB(1, 0, 0, 3, 2, 0.25)));
        // a flat box has no volume: left out (the modern callers take every shape's bounds)
        boxes.add(legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB.mcc$of(new AABB(0, 0, 0, 1, 0, 1)));
        List<VoxelShape> out = new ArrayList<>();
        CoremodSitesCollision.withBoxes(game, boxes).forEach(out::add);
        assertEquals(2, out.size());
        assertEquals(new AABB(1, 0, 0, 3, 2, 0.25), out.get(1).bounds());
    }
}
