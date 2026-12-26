package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;

/** {@code Entity.getPosition()} of 1.8 to 1.12.2: the block half a block above the feet, also for an entity that is in the game. */
class EntityPosition1122Test {
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, Dist.CLIENT);
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void theBlockIsTakenHalfABlockAboveTheFeet() throws ReflectiveOperationException {
        assertEquals(new BlockPos(0, 151, 3), at(0.5, 150.5, 3.93).getPosition(), "in the middle of a block: a mod asks for the one below");
        assertEquals(new BlockPos(0, 150, 3), at(0.5, 150.4, 3.93).getPosition());
        assertEquals(new BlockPos(-1, 64, -1), at(-0.5, 64, -0.5).getPosition(), "on the ground: the block it stands in");
        assertEquals(new BlockPos(0, 65, 0), at(0.5, 64.9375, 0.5).getPosition(), "on a path or farmland: the block over it");
    }

    private static Entity at(double x, double y, double z) throws ReflectiveOperationException {
        var unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        var unsafe = (sun.misc.Unsafe) unsafeField.get(null);
        // only the position is asked for: no level, no constructor
        var host = (EntityHost1122) unsafe.allocateInstance(EntityHost1122.class);
        var position = net.minecraft.world.entity.Entity.class.getDeclaredField("position");
        position.setAccessible(true);
        position.set(host, new Vec3(x, y, z));
        var legacy = new Plain(host);
        EntityBridge1122.bind(legacy, host);
        return legacy;
    }

    private static final class Plain extends Entity {
        private Plain(net.minecraft.world.entity.Entity modern) {
            super(modern);
        }
    }
}
