package org.kylebeep.legacyconnector.v1_12_2.bridge;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** What the 1.12.2 packets need to describe themselves as modern ones: packets without a public constructor and the client's current state. */
public final class PacketCodec1122 {
    private PacketCodec1122() {
    }

    /** A modern packet read from what the given writer writes: the only way to some that take a live entity or objective otherwise. */
    public static <T> T read(Function<FriendlyByteBuf, T> decoder, Consumer<FriendlyByteBuf> writer) {
        var buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            writer.accept(buf);
            return decoder.apply(buf);
        } finally {
            buf.release();
        }
    }

    /** 1.12.2's authlib took a profile without an id; the modern one wants one and names the missing id the nil one. */
    public static GameProfile profile(UUID id, String name) {
        return new GameProfile(id == null ? net.minecraft.Util.NIL_UUID : id, name);
    }

    /** Whether the client's player sneaks; false on a server. */
    public static boolean sneaking() {
        return FMLEnvironment.dist.isClient() && Client.sneaking();
    }

    /** The state number of the client's container, when it is the given one: the server resends everything for a wrong number. */
    public static int containerState(int windowId) {
        return FMLEnvironment.dist.isClient() ? Client.containerState(windowId) : 0;
    }

    /** The stack on the client's cursor while the given container is open. */
    public static ItemStack cursor(int windowId) {
        return FMLEnvironment.dist.isClient() ? Client.cursor(windowId) : ItemStack.EMPTY;
    }

    /** The client's settings 1.12.2 did not have, the game's defaults on a server. */
    public static boolean filtered() {
        return FMLEnvironment.dist.isClient() && Client.filtered();
    }

    public static boolean listed() {
        return FMLEnvironment.dist.isClient() && Client.listed();
    }

    /** Client classes, loaded on a client only. */
    private static final class Client {
        private static net.minecraft.world.entity.player.Player player() {
            var mc = net.minecraft.client.Minecraft.getInstance();
            return mc == null ? null : mc.player;
        }

        static boolean sneaking() {
            var p = player();
            return p != null && p.isShiftKeyDown();
        }

        static int containerState(int windowId) {
            var p = player();
            return p == null || p.containerMenu.containerId != windowId ? 0 : p.containerMenu.getStateId();
        }

        static ItemStack cursor(int windowId) {
            var p = player();
            return p == null || p.containerMenu.containerId != windowId ? ItemStack.EMPTY : p.containerMenu.getCarried().copy();
        }

        static boolean filtered() {
            var mc = net.minecraft.client.Minecraft.getInstance();
            return mc != null && mc.isTextFilteringEnabled();
        }

        static boolean listed() {
            var mc = net.minecraft.client.Minecraft.getInstance();
            return mc != null && mc.options != null && mc.options.allowServerListing().get();
        }
    }
}
