package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122Item;

/**
 * Forge's {@code Item.onBlockStartBreak} on the client: 1.12's {@code PlayerControllerMP.onPlayerDestroyBlock} asked the held item first and
 * left the block alone when it answered true, so a weapon that stops block breaking never showed the block gone. The server already cancels
 * the break ({@link EventBridge1122}); without this the client broke the block locally and the server's refusal put it back a moment later.
 * <p>
 * 1.12 called it after the client had sent the digging packet of the block itself; the modern client destroys the block inside its prediction
 * and sends that packet afterwards. So the packets the item's code sends meanwhile (an area tool's digging packets for its other blocks) wait
 * and go out right after the client's own ({@link #flush}, from {@code MultiPlayerGameMode.startPrediction}). Sent first, they made the
 * server dig the other blocks instead, the target's stop no longer matched, and the area came back on the client (#311).
 */
public final class StartBreak1122 {
    private static final ThreadLocal<Boolean> RUNNING = ThreadLocal.withInitial(() -> false);
    /** Packets legacy code sent to the server while the item's onBlockStartBreak ran on the client, in order. */
    private static final java.util.List<net.minecraft.network.protocol.Packet<?>> HELD = new java.util.ArrayList<>();

    private StartBreak1122() {}

    /** Whether a packet legacy code sends now waits for the client's own digging packet (true while the item's onBlockStartBreak runs). */
    public static boolean hold(net.minecraft.network.protocol.Packet<?> packet) {
        if (!RUNNING.get()) return false;
        synchronized (HELD) {
            HELD.add(packet);
        }
        return true;
    }

    /** Sends the packets that waited, after the client's own digging packet (or on the next client tick, whichever comes first). */
    public static void flush() {
        java.util.List<net.minecraft.network.protocol.Packet<?>> out;
        synchronized (HELD) {
            if (HELD.isEmpty()) return;
            out = new java.util.ArrayList<>(HELD);
            HELD.clear();
        }
        var connection = net.minecraft.client.Minecraft.getInstance().getConnection();
        if (connection == null) return;
        for (var p : out) connection.send(p);
    }

    /** Whether the legacy item in the player's main hand cancels breaking the block at {@code pos}. */
    public static boolean cancels(net.minecraft.world.entity.player.Player player, net.minecraft.core.BlockPos pos) {
        var stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof Legacy1122Item item) || RUNNING.get()) return false;
        RUNNING.set(true);
        try {
            return item.mcc$blockStartBreak(stack, pos, player);
        } catch (RuntimeException | LinkageError e) {
            return false;
        } finally {
            RUNNING.set(false);
        }
    }
}
