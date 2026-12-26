package org.kylebeep.legacyconnector.v1_16_5.migrate;

/**
 * Methods 1.17 made every level view answer ({@code forward/1.16.5/mc-defaults.tsv}). A 1.16 mod's own view wraps a level of today, so it answers
 * today's overworld range: with 0 to 256 the blocks a wrapped level has below 0 would count as outside.
 */
public final class AbstractGaps1165 {
    private AbstractGaps1165() {}

    public static int height(Object view) {
        return 384;
    }

    public static int minBuildHeight(Object view) {
        return -64;
    }

    /** 1.16's recipe book emptied every slot of the grid and the result of a menu that is not one of the game's two crafting menus. */
    public static boolean shouldMoveToInventory(Object menu, int slot) {
        return true;
    }

    /** {@code FlyingAnimal.isFlying()} (1.17): as the game's parrots and bees answer it. */
    public static boolean isFlying(Object animal) {
        return animal instanceof net.minecraft.world.entity.Entity entity && !entity.onGround();
    }

    /** A 1.16 chunk source that is no server's had nothing to do in a tick. */
    public static void tickChunkSource(Object source, java.util.function.BooleanSupplier hasTimeLeft, boolean tickChunks) {}

    public static int loadedChunks(Object source) {
        return 0;
    }

    /** The F3 line of a mod's own level: its chunk source's, as 1.16's base level answered. */
    public static String chunkSourceStats(Object level) {
        net.minecraft.world.level.chunk.ChunkSource source = ((net.minecraft.world.level.Level) level).getChunkSource();
        return source == null ? "" : source.gatherStats();
    }
}
