package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * 1.16's {@code level.blockEntityList} and {@code tickableBlockEntities}: the copy of the level's block entities; one a mod adds is placed in the level,
 * one it takes out of the ticking list reaches the remover by every way a list can lose an entry.
 */
class BlockEntityList1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static BlockEntity chest(int x) {
        return new ChestBlockEntity(new BlockPos(x, 64, 0), Blocks.CHEST.defaultBlockState());
    }

    @Test
    void addsArePlacedTheSnapshotIsNot() {
        List<BlockEntity> placed = new ArrayList<>();
        Level1165.BlockEntityList list = new Level1165.BlockEntityList(placed::add, be -> {});
        BlockEntity own = chest(0);
        list.snapshot(List.of(own));
        assertEquals(List.of(), placed, "the level's own block entities are not placed again");

        BlockEntity a = chest(1), b = chest(2), c = chest(3);
        list.add(a);
        list.add(0, b);
        list.addAll(List.of(c));
        assertEquals(List.of(a, b, c), placed);
        assertEquals(List.of(b, own, a, c), list, "the list itself holds what was added");

        list.remove(a);
        assertEquals(3, placed.size(), "a removal does not touch the level");
    }

    @Test
    void everyWayOfTakingAnEntryOutReachesTheRemover() {
        List<BlockEntity> removed = new ArrayList<>();
        List<BlockEntity> placed = new ArrayList<>();
        Level1165.BlockEntityList list = new Level1165.BlockEntityList(placed::add, removed::add);
        BlockEntity a = chest(0), b = chest(1), c = chest(2), d = chest(3), e = chest(4), f = chest(5), g = chest(6);
        list.snapshot(List.of(a, b, c, d, e, f, g));

        list.remove(a);
        list.remove(0);
        var it = list.iterator();
        it.next();
        it.remove();
        list.removeIf(x -> x == d);
        BlockEntity h = chest(7);
        list.set(0, h);
        assertEquals(List.of(a, b, c, d, e), removed, "remove(Object), remove(int), iterator, removeIf, set");
        assertEquals(List.of(h), placed, "the replacing entry is placed");

        list.subList(0, 1).clear();
        list.clear();
        assertEquals(List.of(a, b, c, d, e, h, f, g), removed, "sublist and clear");
        assertEquals(0, list.size());
    }
}
