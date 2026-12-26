package legacyconnector.v1_7_10.net.minecraft.world.gen.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.7.10's trees take their size from the mod's random before they look at the place, so a refused tree has taken it too (read from the bytecode). */
class RefusedTrees1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** One block up to y 10, {@code above} up to {@code top}, then air. */
    private static World ground(Block ground, Block above, int top) {
        return new World((LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getBlockState" -> {
                        int y = ((net.minecraft.core.BlockPos) args[0]).getY();
                        yield (y <= 10 ? ground : y <= top ? above : Blocks.AIR).defaultBlockState();
                    }
                    case "getHeight" -> args == null || args.length == 0 ? 256 : top + 1;
                    case "getMaxBuildHeight" -> 256;
                    default -> method.getReturnType() == boolean.class ? (Object) false : method.getReturnType() == int.class ? (Object) 0 : null;
                })) {};
    }

    private static void refused(World world, WorldGenAbstractTree tree, int y, Consumer<Random> original) {
        for (long seed = 0; seed < 6; seed++) {
            Random rand = new Random(seed), expected = new Random(seed);
            assertFalse(tree.generate(world, rand, 3, y, 5));
            original.accept(expected);
            assertEquals(expected.nextLong(), rand.nextLong(), tree.getClass().getSimpleName());
        }
    }

    @Test
    void onLeaves() {
        World leaves = ground(Blocks.OAK_LEAVES, Blocks.AIR, 10);
        refused(leaves, new WorldGenForest(false, false), 11, r -> r.nextInt(3));
        refused(leaves, new WorldGenForest(false, true), 11, r -> { r.nextInt(3); r.nextInt(7); });
        refused(leaves, new WorldGenCanopyTree(false), 11, r -> { r.nextInt(3); r.nextInt(2); });
        refused(leaves, new WorldGenSavannaTree(false), 11, r -> { r.nextInt(3); r.nextInt(3); });
        refused(leaves, new WorldGenSwamp(), 11, r -> r.nextInt(4));
        refused(leaves, new WorldGenTaiga1(), 11, r -> { int h = r.nextInt(5) + 7, bare = h - r.nextInt(2) - 3; r.nextInt(h - bare + 1); });
        refused(leaves, new WorldGenTaiga2(false), 11, r -> { r.nextInt(4); r.nextInt(2); r.nextInt(2); });
        refused(leaves, new WorldGenTrees(false), 11, r -> r.nextInt(3));
        refused(leaves, new WorldGenMegaPineTree(false, false), 11, r -> { r.nextInt(3); r.nextInt(15); });
        refused(leaves, new WorldGenBigTree(false), 11, Random::nextLong);
    }

    @Test
    void aSwampOakInWaterTwoBlocksDeep() {
        refused(ground(Blocks.DIRT, Blocks.WATER, 12), new WorldGenSwamp(), 13, r -> r.nextInt(4));
    }

    /** Whether a tree has room where the block stands. */
    private static boolean room(legacyconnector.v1_7_10.net.minecraft.block.Block block) {
        World world = new World((LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class},
                (proxy, method, args) -> method.getReturnType() == boolean.class ? (Object) false : method.getReturnType() == int.class ? (Object) 0 : null)) {
            @Override
            public legacyconnector.v1_7_10.net.minecraft.block.Block getBlock(int x, int y, int z) {
                return block;
            }
        };
        return new WorldGenTrees(false).isReplaceable(world, 3, 11, 5);
    }

    private static legacyconnector.v1_7_10.net.minecraft.block.Block of(legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        return new legacyconnector.v1_7_10.net.minecraft.block.Block(material) {};
    }

    @Test
    void aTreeHasRoomBesideAModsLogsAndLeaves() {
        assertTrue(room(new legacyconnector.v1_7_10.net.minecraft.block.BlockLog() {}), "log");
        assertTrue(room(of(legacyconnector.v1_7_10.net.minecraft.block.material.Material.leaves)), "leaves");
        assertFalse(room(of(legacyconnector.v1_7_10.net.minecraft.block.material.Material.wood)), "planks");
        assertFalse(room(of(legacyconnector.v1_7_10.net.minecraft.block.material.Material.plants)), "plant");
        assertTrue(room(legacyconnector.v1_7_10.net.minecraft.init.Blocks.dirt));
        assertTrue(room(legacyconnector.v1_7_10.net.minecraft.init.Blocks.vine));
        assertFalse(room(legacyconnector.v1_7_10.net.minecraft.init.Blocks.water));
        assertFalse(room(legacyconnector.v1_7_10.net.minecraft.init.Blocks.tallgrass));
        assertFalse(room(legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone));
    }

    @Test
    void onMycelium() throws Exception {
        withDirtTag(() -> refused(ground(Blocks.MYCELIUM, Blocks.AIR, 10), new WorldGenForest(false, false), 11, r -> r.nextInt(3)));
    }

    /** The modern game counts mycelium as dirt; the tags are bound for this test only, or every soil tag would be empty and the test would prove nothing. */
    private static void withDirtTag(Runnable test) throws Exception {
        var bind = net.minecraft.core.Holder.Reference.class.getDeclaredMethod("bindTags", java.util.Collection.class);
        bind.setAccessible(true);
        var blocks = List.of(net.minecraft.world.level.block.Blocks.PODZOL, net.minecraft.world.level.block.Blocks.MYCELIUM);
        var before = blocks.stream().map(b -> b.builtInRegistryHolder().tags().toList()).toList();
        try {
            for (var b : blocks) bind.invoke(b.builtInRegistryHolder(), List.of(net.minecraft.tags.BlockTags.DIRT));
            test.run();
        } finally {
            for (int i = 0; i < blocks.size(); i++) bind.invoke(blocks.get(i).builtInRegistryHolder(), before.get(i));
        }
    }
}
