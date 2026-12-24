package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * Minecraft 1.15's {@code BlockPos.PooledMutableBlockPos} (1.16 removed the pool): a mutable position used in try-with-resources
 * ({@code try (PooledMutableBlockPos pos = PooledMutableBlockPos.acquire()) {...}}). Each acquire makes a new one (allocation is cheap now; a pool shared
 * between threads was the reason 1.16 dropped it); close does nothing. The mutators answer this type, as 1.15's did.
 */
public class LegacyPooledBlockPos1152 extends BlockPos.MutableBlockPos implements AutoCloseable {
    public LegacyPooledBlockPos1152(int x, int y, int z) {
        super(x, y, z);
    }

    public static LegacyPooledBlockPos1152 acquire() {
        return new LegacyPooledBlockPos1152(0, 0, 0);
    }

    public static LegacyPooledBlockPos1152 acquire(Entity entity) {
        return acquire(entity.getX(), entity.getY(), entity.getZ());
    }

    public static LegacyPooledBlockPos1152 acquire(double x, double y, double z) {
        return new LegacyPooledBlockPos1152(Mth.floor(x), Mth.floor(y), Mth.floor(z));
    }

    public static LegacyPooledBlockPos1152 acquire(Vec3i pos) {
        return new LegacyPooledBlockPos1152(pos.getX(), pos.getY(), pos.getZ());
    }

    public static LegacyPooledBlockPos1152 acquire(int x, int y, int z) {
        return new LegacyPooledBlockPos1152(x, y, z);
    }

    @Override
    public LegacyPooledBlockPos1152 set(int x, int y, int z) {
        super.set(x, y, z);
        return this;
    }

    public LegacyPooledBlockPos1152 set(Entity entity) {
        return set(entity.getX(), entity.getY(), entity.getZ());
    }

    @Override
    public LegacyPooledBlockPos1152 set(double x, double y, double z) {
        super.set(x, y, z);
        return this;
    }

    @Override
    public LegacyPooledBlockPos1152 set(Vec3i pos) {
        super.set(pos);
        return this;
    }

    @Override
    public LegacyPooledBlockPos1152 move(Direction direction) {
        super.move(direction);
        return this;
    }

    @Override
    public LegacyPooledBlockPos1152 move(Direction direction, int distance) {
        super.move(direction, distance);
        return this;
    }

    @Override
    public LegacyPooledBlockPos1152 move(int dx, int dy, int dz) {
        super.move(dx, dy, dz);
        return this;
    }

    @Override
    public LegacyPooledBlockPos1152 move(Vec3i offset) {
        super.move(offset);
        return this;
    }

    @Override
    public void close() {}
}
