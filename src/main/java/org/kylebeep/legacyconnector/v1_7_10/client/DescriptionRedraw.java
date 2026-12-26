package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylebeep.legacyconnector.forge.compat.event.TickEvents.ClientTickEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * Client, main thread: tile entities whose block is still to be drawn again for a description packet. One that is described all the time redraws its chunk
 * section at most every {@link #EVERY} ticks; the last description is always drawn, one that came too early waits here.
 */
public final class DescriptionRedraw {
    static final int EVERY = 20;
    private static final Map<BlockEntity, Long> WAITING = new IdentityHashMap<>();
    private static boolean listening;

    private DescriptionRedraw() {}

    /** Whether a tile entity drawn at game time {@code last} may be drawn again ({@code Long.MIN_VALUE}: not drawn yet). */
    public static boolean due(long last, long now) {
        return last == Long.MIN_VALUE || now < last || now - last >= EVERY;
    }

    public static void draw(BlockEntity tile) {
        var state = tile.getBlockState();
        if (tile.getLevel() != null) tile.getLevel().sendBlockUpdated(tile.getBlockPos(), state, state, 0);
    }

    /** Draws the block as soon as it may be; {@code last}: when it was drawn before. */
    public static void later(BlockEntity tile, long last) {
        if (!listening) {
            listening = true;
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL, false, ClientTickEvent.Post.class, e -> settle());
        }
        WAITING.putIfAbsent(tile, last);
    }

    private static void settle() {
        if (WAITING.isEmpty()) return;
        var level = Minecraft.getInstance().level;
        WAITING.entrySet().removeIf(e -> {
            BlockEntity tile = e.getKey();
            if (level == null || tile.isRemoved() || tile.getLevel() != level) return true;
            if (!due(e.getValue(), level.getGameTime())) return false;
            draw(tile);
            return true;
        });
    }
}
