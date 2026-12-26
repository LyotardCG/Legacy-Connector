package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** An old mod's menu stays open up to 8 blocks from the player's feet to the block's centre, whatever the player's reach is. */
class MenuDistance1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static ServerPlayer at(double x, double y, double z) throws ReflectiveOperationException {
        ServerPlayer player = Allocated.of(ServerPlayer.class);
        Allocated.set(player, Entity.class, "position", new Vec3(x, y, z));
        return player;
    }

    @Test
    void theEdgeIsEightFromTheCentre() throws Exception {
        assertTrue(MenuDistance1201.within(at(8.5, 0.5, 0.5), BlockPos.ZERO, 8));
        assertFalse(MenuDistance1201.within(at(8.51, 0.5, 0.5), BlockPos.ZERO, 8));
    }

    @Test
    void theFeetCountNotTheEyes() throws Exception {
        assertTrue(MenuDistance1201.within(at(0.5, 8.5, 0.5), BlockPos.ZERO, 8));
        assertFalse(MenuDistance1201.within(at(0.5, -7.6, 0.5), BlockPos.ZERO, 8));
    }

    /** The game's method runs, and knows who asks: only for that call. */
    @Test
    void theOldDistanceIsAskedDuringTheCallOnly() throws Exception {
        boolean[] during = new boolean[1];
        ContainerLevelAccess access = new ContainerLevelAccess() {
            @Override
            public <T> Optional<T> evaluate(BiFunction<Level, BlockPos, T> question) {
                during[0] = MenuDistance1201.asked();
                return Optional.empty();
            }
        };
        assertTrue(MenuDistance1201.stillValid(access, at(0, 0, 0), Blocks.CHEST));
        assertTrue(during[0]);
        assertFalse(MenuDistance1201.asked());
    }

    @Test
    void aMenuWithoutAPlaceStaysValid() throws Exception {
        assertTrue(MenuDistance1201.stillValid(ContainerLevelAccess.NULL, at(1000, 0, 0), Blocks.CHEST));
    }
}
