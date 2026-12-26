package legacyconnector.v1_7_10.net.minecraft.network;

import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentText;

/**
 * A player's server-side connection handler. Mods subclass it for fake players ({@code super(server, fakeManager,
 * player)}: CoFH, EnderIO), overriding {@link #sendPacket} to drop what would go to a client that does not exist.
 */
public class NetHandlerPlayServer implements legacyconnector.v1_7_10.net.minecraft.network.play.INetHandlerPlayServer {
    /** Not final, as in 1.7.10: a respawned player takes over the old player's handler ({@code EntityPlayerMP.mcc$keepHandler}). */
    public EntityPlayerMP playerEntity;
    public final legacyconnector.v1_7_10.net.minecraft.server.MinecraftServer serverController;
    public final NetworkManager netManager;

    public NetHandlerPlayServer(EntityPlayerMP player) {
        this.playerEntity = player;
        this.serverController = player == null ? null : player.mcServer;
        // mods read the field directly (Logistics Pipes checks netManager.isChannelOpen() for every watching player)
        this.netManager = mcc$connectionOf(player);
    }

    private static NetworkManager mcc$connectionOf(EntityPlayerMP player) {
        var sp = player == null ? null : player.mcc$serverPlayer();
        return sp == null || sp.connection == null ? NetworkManager.MCC_DUMMY : NetworkManager.mcc$of(sp.connection.connection);
    }

    public NetHandlerPlayServer(legacyconnector.v1_7_10.net.minecraft.server.MinecraftServer server, NetworkManager manager, EntityPlayerMP player) {
        this.playerEntity = player;
        this.serverController = server;
        this.netManager = manager;
    }

    /**
     * 1.6.4 {@code NetServerHandler.handleFlying}: what a mod's handler subclass reaches with {@code super.handleFlying(packet)}; the host's own
     * handling of the movement packet being passed to the override (HandlerOverrides164).
     */
    public void handleFlying(legacyconnector.v1_6_4.net.minecraft.network.packet.Packet10Flying packet) {
        org.kylebeep.legacyconnector.v1_6_4.bridge.HandlerOverrides164.superCall(packet);
    }

    /** 1.6.4 {@code NetServerHandler.handlePlace}: as {@link #handleFlying}, for the use / place packet. */
    public void handlePlace(legacyconnector.v1_6_4.net.minecraft.network.packet.Packet15Place packet) {
        org.kylebeep.legacyconnector.v1_6_4.bridge.HandlerOverrides164.superCall(packet);
    }

    /** 1.6.4 {@code NetServerHandler.handleBlockDig}: as {@link #handleFlying}, for the digging packet. */
    public void handleBlockDig(legacyconnector.v1_6_4.net.minecraft.network.packet.Packet14BlockDig packet) {
        org.kylebeep.legacyconnector.v1_6_4.bridge.HandlerOverrides164.superCall(packet);
    }

    /** 1.6.4 {@code NetServerHandler.handleBlockItemSwitch}: as {@link #handleFlying}, for the held slot packet. */
    public void handleBlockItemSwitch(legacyconnector.v1_6_4.net.minecraft.network.packet.Packet16BlockItemSwitch packet) {
        org.kylebeep.legacyconnector.v1_6_4.bridge.HandlerOverrides164.superCall(packet);
    }

    /** 1.6.4 {@code NetServerHandler.handleAnimation}: as {@link #handleFlying}, for the arm swing packet. */
    public void handleAnimation(legacyconnector.v1_6_4.net.minecraft.network.packet.Packet18Animation packet) {
        org.kylebeep.legacyconnector.v1_6_4.bridge.HandlerOverrides164.superCall(packet);
    }

    /** 1.6.4 {@code NetServerHandler.handleEntityAction}: as {@link #handleFlying}, for the entity action packet. */
    public void handleEntityAction(legacyconnector.v1_6_4.net.minecraft.network.packet.Packet19EntityAction packet) {
        org.kylebeep.legacyconnector.v1_6_4.bridge.HandlerOverrides164.superCall(packet);
    }

    /** 1.6.4 {@code NetServerHandler.handleUseEntity}: as {@link #handleFlying}, for the entity use / attack packet. */
    public void handleUseEntity(legacyconnector.v1_6_4.net.minecraft.network.packet.Packet7UseEntity packet) {
        org.kylebeep.legacyconnector.v1_6_4.bridge.HandlerOverrides164.superCall(packet);
    }

    /** 1.6.4 {@code NetServerHandler.handleClientCommand}: as {@link #handleFlying}, for the respawn packet. */
    public void handleClientCommand(legacyconnector.v1_6_4.net.minecraft.network.packet.Packet205ClientCommand packet) {
        org.kylebeep.legacyconnector.v1_6_4.bridge.HandlerOverrides164.superCall(packet);
    }

    /** 1.6.4 {@code NetServerHandler.handleCloseWindow}: as {@link #handleFlying}, for the window close packet. */
    public void handleCloseWindow(legacyconnector.v1_6_4.net.minecraft.network.packet.Packet101CloseWindow packet) {
        org.kylebeep.legacyconnector.v1_6_4.bridge.HandlerOverrides164.superCall(packet);
    }

    /** 1.6.4 {@code NetServerHandler.handleEnchantItem}: as {@link #handleFlying}, for the enchanting packet. */
    public void handleEnchantItem(legacyconnector.v1_6_4.net.minecraft.network.packet.Packet108EnchantItem packet) {
        org.kylebeep.legacyconnector.v1_6_4.bridge.HandlerOverrides164.superCall(packet);
    }

    /** 1.6.4 {@code NetServerHandler.handlePlayerAbilities}: as {@link #handleFlying}, for the abilities packet. */
    public void handlePlayerAbilities(legacyconnector.v1_6_4.net.minecraft.network.packet.Packet202PlayerAbilities packet) {
        org.kylebeep.legacyconnector.v1_6_4.bridge.HandlerOverrides164.superCall(packet);
    }

    /** 1.6.4 {@code NetServerHandler.func_110774_a}: as {@link #handleFlying}, for the riding input packet. */
    public void func_110774_a(legacyconnector.v1_6_4.net.minecraft.network.packet.Packet27PlayerInput packet) {
        org.kylebeep.legacyconnector.v1_6_4.bridge.HandlerOverrides164.superCall(packet);
    }

    /** Phantom field: read and written through {@link #mcc$get$floatingTickCount} (reflection by name too: Smart Moving resets it while climbing). */
    @Deprecated
    public int floatingTickCount;

    private static java.lang.reflect.Field mcc$aboveGround;

    private static java.lang.reflect.Field mcc$aboveGroundField() throws ReflectiveOperationException {
        if (mcc$aboveGround == null) {
            java.lang.reflect.Field f = net.minecraft.server.network.ServerGamePacketListenerImpl.class.getDeclaredField("aboveGroundTickCount");
            f.setAccessible(true);
            mcc$aboveGround = f;
        }
        return mcc$aboveGround;
    }

    private net.minecraft.server.network.ServerGamePacketListenerImpl mcc$connection() {
        var sp = playerEntity == null ? null : playerEntity.mcc$serverPlayer();
        return sp == null ? null : sp.connection;
    }

    /** How long the player has been in the air without flying (the server kicks for flying at 80): mods that lift a player set it to 0. */
    public static int mcc$get$floatingTickCount(NetHandlerPlayServer h) {
        var c = h.mcc$connection();
        try {
            return c == null ? 0 : mcc$aboveGroundField().getInt(c);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0;
        }
    }

    public static void mcc$set$floatingTickCount(NetHandlerPlayServer h, int value) {
        var c = h.mcc$connection();
        try {
            if (c != null) mcc$aboveGroundField().setInt(c, value);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // the kick timer stays as it is
        }
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer getPlayer() {
        return playerEntity;
    }

    /** 1.2.5 {@code NetServerHandler.getPlayerEntity()} (Feather name): the player this handler serves. */
    public EntityPlayerMP getPlayerEntity() {
        return playerEntity;
    }

    /** The player's connection (the given one for handlers mods made, the real one otherwise). */
    public NetworkManager getNetworkManager() {
        if (netManager != null && netManager != NetworkManager.MCC_DUMMY) return netManager;
        return mcc$connectionOf(playerEntity);
    }

    /**
     * Sends a legacy packet to this player: tile entity descriptions become the modern block entity update, packets of a
     * custom channel go through the channel bridge.
     */
    public void sendPacket(Packet packet) {
        var player = playerEntity.mcc$serverPlayer();
        if (player.connection == null) return;
        if (packet instanceof legacyconnector.v1_7_10.net.minecraft.network.play.server.S35PacketUpdateTileEntity s35 && s35.getNbtCompound() == null) {
            // a mod's own tile update packet with its own wire format (DragonAPI's periodic sync of changed keys)
            net.minecraft.nbt.CompoundTag tag = s35.mcc$subclassTag();
            if (tag == null) return;
            var be = player.level().getBlockEntity(new net.minecraft.core.BlockPos(s35.getX(), s35.getY(), s35.getZ()));
            if (be == null) return;
            player.connection.send(net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(be, b -> tag));
        } else if (packet instanceof legacyconnector.v1_7_10.net.minecraft.network.play.server.S35PacketUpdateTileEntity s35 && s35.getNbtCompound() != null) {
            var pos = new net.minecraft.core.BlockPos(s35.getX(), s35.getY(), s35.getZ());
            var be = player.level().getBlockEntity(pos);
            if (be == null) return;
            net.minecraft.nbt.CompoundTag tag = s35.getNbtCompound().mcc$modern().copy();
            tag.putInt("mcc$type", s35.getTileEntityType());
            player.connection.send(net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(be, b -> tag));
        } else if (packet instanceof legacyconnector.v1_7_10.cpw.mods.fml.common.network.internal.FMLProxyPacket fml) {
            org.kylebeep.legacyconnector.v1_7_10.bridge.FmlChannelBridge.send(fml,
                    legacyconnector.v1_7_10.cpw.mods.fml.common.network.FMLOutboundHandler.OutboundTarget.PLAYER, playerEntity);
        } else if (packet != null) {
            packet.mcc$send(player);
        }
    }

    public void kickPlayerFromServer(String reason) {
        playerEntity.mcc$serverPlayer().connection.disconnect(new ChatComponentText(reason).mcc$toModern());
    }

    public void setPlayerLocation(double x, double y, double z, float yaw, float pitch) {
        playerEntity.mcc$serverPlayer().connection.teleport(x, y, z, yaw, pitch);
    }

    /**
     * Handles a right-click as if the client had sent it: with the held item in the air (direction 255), or on a block
     * within reach (activating it or using the item on it), then tells the client the blocks' real state.
     */
    /** A chat line or command as if the player had typed it (mods hand their own chat packet over here). */
    public void processChatMessage(legacyconnector.v1_7_10.net.minecraft.network.play.client.C01PacketChatMessage packet) {
        org.kylebeep.legacyconnector.core.TypedChat.process(playerEntity.mcc$serverPlayer(), packet.getMessage());
    }

    /**
     * Handles a dig or drop packet as if the client had sent it (status 0 start, 1 abort, 2 finish, 3 drop the stack, 4 drop one item,
     * 5 release the used item): the modern player listener does the work.
     */
    public void processPlayerDigging(legacyconnector.v1_7_10.net.minecraft.network.play.client.C07PacketPlayerDigging packet) {
        var sp = playerEntity.mcc$serverPlayer();
        var action = switch (packet.status) {
            case 0 -> net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK;
            case 1 -> net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK;
            case 2 -> net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK;
            case 3 -> net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS;
            case 4 -> net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.DROP_ITEM;
            case 5 -> net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.RELEASE_USE_ITEM;
            default -> null;
        };
        if (action == null) return;
        net.minecraft.core.Direction face = packet.diggingBlockFace >= 0 && packet.diggingBlockFace < 6
                ? net.minecraft.core.Direction.from3DDataValue(packet.diggingBlockFace) : net.minecraft.core.Direction.DOWN;
        var pos = new net.minecraft.core.BlockPos(packet.diggedBlockX, packet.diggedBlockY, packet.diggedBlockZ);
        if (action == net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK
                || action == net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK
                || action == net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK) {
            // straight to the game mode: the listener would also set the block-change acknowledgement to this packet's sequence, and
            // a legacy packet has none, so a client's pending break was never acknowledged and its blocks stopped updating (#311)
            Runnable dig = () -> {
                sp.resetLastActionTime();
                sp.gameMode.handleBlockBreakAction(pos, action, face, sp.level().getMaxBuildHeight(), 0);
            };
            if (sp.server.isSameThread()) dig.run();
            else sp.server.execute(dig);
            return;
        }
        sp.connection.handlePlayerAction(new net.minecraft.network.protocol.game.ServerboundPlayerActionPacket(action, pos, face));
    }

    public void processPlayerBlockPlacement(legacyconnector.v1_7_10.net.minecraft.network.play.client.C08PacketPlayerBlockPlacement packet) {
        var sp = playerEntity.mcc$serverPlayer();
        var manager = EntityPlayerMP.mcc$get$theItemInWorldManager(playerEntity);
        var world = playerEntity.getServerForPlayer();
        var stack = playerEntity.getCurrentEquippedItem();
        int x = packet.getPlacedBlockX(), y = packet.getPlacedBlockY(), z = packet.getPlacedBlockZ(), side = packet.getPlacedBlockDirection();
        sp.resetLastActionTime();
        if (side == 255) {
            if (stack != null) manager.tryUseItem(playerEntity, world, stack);
        } else {
            net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(x, y, z);
            if (y >= sp.serverLevel().getMaxBuildHeight() - 1 && (side == 1 || y >= sp.serverLevel().getMaxBuildHeight())) {
                sp.sendSystemMessage(net.minecraft.network.chat.Component.translatable("build.tooHigh", sp.serverLevel().getMaxBuildHeight())
                        .withStyle(net.minecraft.ChatFormatting.RED));
            } else {
                double reach = manager.getBlockReachDistance() + 1.0D;
                if (sp.distanceToSqr(x + 0.5D, y + 0.5D, z + 0.5D) < reach * reach && sp.serverLevel().mayInteract(sp, pos)) {
                    manager.activateBlockOrUseItem(playerEntity, world, stack, x, y, z, side, packet.getPlacedBlockOffsetX(),
                            packet.getPlacedBlockOffsetY(), packet.getPlacedBlockOffsetZ());
                }
            }
            sp.connection.send(new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(sp.serverLevel(), pos));
            net.minecraft.core.BlockPos other = pos.relative(net.minecraft.core.Direction.from3DDataValue(side));
            sp.connection.send(new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(sp.serverLevel(), other));
        }
        sp.containerMenu.broadcastChanges();
    }
}
