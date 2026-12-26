package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItemFrame;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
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

/** The block a mod's hanging entity hangs on, on the server that placed it and on a client that was only sent it (1.8 to 1.12.2). */
class HangingPosition1122Test {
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
    void aFrameSentToTheClientHangsOnTheBlockItIsIn() {
        for (BlockPos pos : List.of(new BlockPos(10, 64, -7), new BlockPos(-3, 5, 12))) {
            for (EnumFacing facing : new EnumFacing[] {EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST}) {
                var placed = new ModFrame(pos, facing);
                assertEquals(pos, placed.getHangingPosition());
                // the client makes the entity from its world alone, then the game puts the host at the position of the packet
                var client = new ModFrame(host(placed.mcc$x(), placed.mcc$y(), placed.mcc$z()));
                assertEquals(pos, client.getHangingPosition(), facing + ": the renderer reads this first");
            }
        }
    }

    @Test
    void placingItHangsItOnTheBlockThereAndFacingItKeepsThatBlock() {
        var frame = new ModFrame(new BlockPos(0, 0, 0), EnumFacing.SOUTH);
        frame.setPosition(10.5, 64.5, -6.97);
        assertEquals(new BlockPos(10, 64, -7), frame.getHangingPosition());
        frame.setLocationAndAngles(20.5, 70.5, 3.03, 0.0F, 0.0F);
        assertEquals(new BlockPos(20, 70, 3), frame.getHangingPosition());
        frame.face(EnumFacing.WEST);
        assertEquals(new BlockPos(20, 70, 3), frame.getHangingPosition());
        assertEquals(20.96875, frame.mcc$x(), 1.0E-6);
        assertEquals(70.5, frame.mcc$y(), 1.0E-6);
        assertEquals(3.5, frame.mcc$z(), 1.0E-6);
    }

    @Test
    void aPictureTwoBlocksWideKeepsTheBlockItWasGiven() {
        var wide = new ModFrame(new BlockPos(4, 60, 4), EnumFacing.SOUTH, 32);
        assertEquals(new BlockPos(4, 60, 4), wide.getHangingPosition());
        assertEquals(5.0, wide.mcc$x(), 1.0E-6);
    }

    private static net.minecraft.world.entity.Entity host(double x, double y, double z) {
        try {
            var unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            unsafeField.setAccessible(true);
            var host = (EntityHost1122) ((sun.misc.Unsafe) unsafeField.get(null)).allocateInstance(EntityHost1122.class);
            var position = net.minecraft.world.entity.Entity.class.getDeclaredField("position");
            position.setAccessible(true);
            position.set(host, new Vec3(x, y, z));
            return host;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static final class ModFrame extends EntityItemFrame {
        private int pixels = 12;

        private ModFrame(net.minecraft.world.entity.Entity modern) {
            super(modern);
            EntityBridge1122.bind(this, modern);
        }

        private ModFrame(BlockPos pos, EnumFacing facing) {
            super(null, pos, facing);
        }

        private ModFrame(BlockPos pos, EnumFacing facing, int pixels) {
            super(null, pos, facing);
            this.pixels = pixels;
            face(facing);
        }

        private void face(EnumFacing facing) {
            updateFacingWithBoundingBox(facing);
        }

        @Override
        public int getWidthPixels() {
            return pixels == 0 ? 12 : pixels;
        }
    }
}
