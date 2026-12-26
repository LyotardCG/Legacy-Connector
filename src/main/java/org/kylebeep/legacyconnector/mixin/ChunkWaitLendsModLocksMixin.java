package org.kylebeep.legacyconnector.mixin;

import java.util.function.BooleanSupplier;
import net.minecraft.util.thread.BlockableEventLoop;
import org.kylebeep.legacyconnector.core.LegacyModLocks;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The server thread waits here for a chunk that workers generate. When a legacy mod's code asked for the chunk, the thread holds that mod's lock, and the
 * workers need the lock for the mod's own generation handlers: the wait lends it to them ({@link LegacyModLocks#lending})
 * and ends when the chunk is there and none of them is in the middle of the mod's code.
 */
@Mixin(targets = "net.minecraft.server.level.ServerChunkCache$MainThreadExecutor")
public abstract class ChunkWaitLendsModLocksMixin extends BlockableEventLoop<Runnable> {
    private ChunkWaitLendsModLocksMixin(String name) {
        super(name);
    }

    @Override
    public void managedBlock(BooleanSupplier done) {
        if (done.getAsBoolean()) super.managedBlock(done);
        else LegacyModLocks.lending(done, super::managedBlock);
    }
}
