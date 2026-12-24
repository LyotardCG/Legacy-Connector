package org.kylepitcock.legacyconnector.mixin;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStep;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A block set through the world generation region outside the chunks its step may write. The game refuses the write (the block is dropped) and logs
 * one "Detected setBlock in a far chunk" line per block: a generator whose own steps write further than 1.21.1's (a 1.16 generator carving across chunk
 * borders) fills the log with hundreds of thousands of lines. The write is refused all the same; it is logged once per calling class, with that
 * caller's stack, so the writer can be found.
 */
@Mixin(WorldGenRegion.class)
public abstract class WorldGenRegionFarWriteMixin {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/WorldGen");
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();
    private static final StackWalker WALKER = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    @Shadow
    @Final
    public ChunkStep generatingStep;

    @Shadow
    public abstract ChunkPos getCenter();

    @Inject(method = "ensureCanWrite", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$farWrite(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        ChunkPos center = getCenter();
        int radius = generatingStep.blockStateWriteRadius();
        int dx = Math.abs(center.x - SectionPos.blockToSectionCoord(pos.getX()));
        int dz = Math.abs(center.z - SectionPos.blockToSectionCoord(pos.getZ()));
        if (dx <= radius && dz <= radius) return;
        String caller = WALKER.walk(frames -> frames.map(f -> f.getDeclaringClass().getName())
                .filter(n -> !n.startsWith("net.minecraft.") && !n.startsWith("java.") && !n.startsWith("org.kylepitcock.legacyconnector.mixin."))
                .findFirst().orElse("?"));
        if (REPORTED.add(caller)) {
            LOG.warn("{} set a block in a far chunk during {} (centre {}, block {}): the block is dropped, as the game drops it; further far writes of {} "
                    + "are not logged", caller, generatingStep.targetStatus(), center, pos, caller, new Throwable("caller"));
        }
        cir.setReturnValue(false);
    }
}
