package legacyconnector.v1_20_1.net.minecraftforge.network;

import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;

/** Forge 1.20.1's menu-opening helpers; NeoForge 1.21.1 has them on the player. */
public final class NetworkHooks {
    private NetworkHooks() {
    }

    /**
     * The provider with a title the open-screen packet can carry. Forge 36-47 wrote the title through Gson, which wrote a null one as {@code null} and
     * read it back as null; 1.21.1's component codec throws on it while encoding, and the player is disconnected. A null title is sent as an empty one:
     * a screen that drew the title it was given drew nothing there (an empty component draws nothing; null threw), and the screens of providers that
     * answer null pass their own title to the screen, as they did. Reached by every hosted version's {@code openGui}/{@code openScreen} (1.16.5 and
     * 1.18.2 rename to this method).
     */
    static MenuProvider titled(MenuProvider provider) {
        if (provider == null || provider.getDisplayName() != null) return provider;
        return new MenuProvider() {
            @Override
            public net.minecraft.network.chat.Component getDisplayName() {
                return net.minecraft.network.chat.Component.empty();
            }

            @Override
            public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id, net.minecraft.world.entity.player.Inventory inventory,
                    net.minecraft.world.entity.player.Player player) {
                return provider.createMenu(id, inventory, player);
            }

            @Override
            public boolean shouldTriggerClientSideContainerClosingOnOpen() {
                return provider.shouldTriggerClientSideContainerClosingOnOpen();
            }

            @Override
            public void writeClientSideData(net.minecraft.world.inventory.AbstractContainerMenu menu, net.minecraft.network.RegistryFriendlyByteBuf buffer) {
                provider.writeClientSideData(menu, buffer);
            }
        };
    }

    public static void openScreen(ServerPlayer player, MenuProvider containerSupplier) {
        player.openMenu(titled(containerSupplier));
    }

    public static void openScreen(ServerPlayer player, MenuProvider containerSupplier, net.minecraft.core.BlockPos pos) {
        player.openMenu(titled(containerSupplier), buf -> buf.writeBlockPos(pos));
    }

    public static void openScreen(ServerPlayer player, MenuProvider containerSupplier, Consumer<FriendlyByteBuf> extraDataWriter) {
        player.openMenu(titled(containerSupplier), extraDataWriter::accept);
    }

    /**
     * Forge 1.20.1 handed a custom payload packet to the channel that owns its id and answered whether one did. Here every owned channel's packet is its own
     * NeoForge payload, delivered by NeoForge before this point; a packet that reaches the call (the server listener's
     * {@code lc$unownedPayload}, {@code ServerPacketListenerPayload1201Mixin}) has no owner: false, as Forge answered for it. Mods read their own raw
     * channels at this call (a mixin) and cancel.
     */
    public static boolean onCustomPayload(ICustomPacket<?> packet, net.minecraft.network.Connection connection) {
        return false;
    }

    /** The packet that spawns an entity on the clients (NeoForge 1.21.1 builds it from the tracking entry; a stand-in one is made here). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getEntitySpawningPacket(net.minecraft.world.entity.Entity entity) {
        if (!(entity.level() instanceof net.minecraft.server.level.ServerLevel level)) return null;
        var tracker = new net.minecraft.server.level.ServerEntity(level, entity, entity.getType().updateInterval(), entity.getType().trackDeltas(), p -> {});
        return (net.minecraft.network.protocol.Packet) new net.minecraft.network.protocol.game.ClientboundAddEntityPacket(entity, tracker);
    }

    /**
     * {@code NetworkHooks.getConnectionData(connection)}: the mods and channels the other end announced. APPROXIMATION: this game's own loaded mods (id, name,
     * version) and no channels; NeoForge 1.21.1 keeps no per-connection list (see {@link ConnectionData}).
     */
    public static ConnectionData getConnectionData(net.minecraft.network.Connection connection) {
        java.util.Map<String, java.util.Map.Entry<String, String>> mods = new java.util.LinkedHashMap<>();
        for (var info : net.neoforged.fml.ModList.get().getMods()) {
            mods.put(info.getModId(), java.util.Map.entry(info.getDisplayName(), String.valueOf(info.getVersion())));
        }
        return new ConnectionData(mods, java.util.Map.of());
    }

    /** {@code NetworkHooks.isVanillaConnection(connection)}: every connection of this game is a modded one. */
    public static boolean isVanillaConnection(net.minecraft.network.Connection connection) {
        return false;
    }

    /**
     * Forge's {@code validatePacketDirection(packetDirection, expectedDirection, connection)} (Forge 37 to 47; a mod's own network handler asks it, Kiwi
     * does for each message): a packet that arrived the other way than its message declares ends the connection, as Forge did.
     */
    public static void validatePacketDirection(NetworkDirection packetDirection, java.util.Optional<NetworkDirection> expectedDirection,
            net.minecraft.network.Connection connection) {
        if (packetDirection != expectedDirection.orElse(packetDirection)) {
            connection.disconnect(net.minecraft.network.chat.Component.literal("Illegal packet received, terminating connection"));
            throw new IllegalStateException("Invalid packet received, aborting connection");
        }
    }

    /**
     * Forge 28 and 31's {@code sendDimensionDataPacket(connection, player)}: it told a client the type of a mod's dimension before the player went there.
     * 1.21.1 sends every dimension type when a player joins, so there is nothing left to send.
     */
    public static void sendDimensionDataPacket(net.minecraft.network.Connection connection, ServerPlayer player) {}
}
