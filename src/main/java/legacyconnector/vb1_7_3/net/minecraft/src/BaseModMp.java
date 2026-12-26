package legacyconnector.vb1_7_3.net.minecraft.src;

import legacyconnector.vb1_7_3.net.minecraft.entity.player.ServerPlayerEntity;

/** ModLoaderMP's {@code BaseModMp}: the hooks of its client and of its server, each called on its own side of a connection. */
public abstract class BaseModMp extends BaseMod {
    public BaseModMp() {}

    /** ModLoaderMP's id of a mod is the hash of its class name, stable between sessions. */
    public final int getId() {
        return getClass().getSimpleName().hashCode();
    }

    /** A packet the server sent to this client. */
    public void HandlePacket(Packet230ModLoader packet) {}

    /** A packet a client sent to this server. */
    public void HandlePacket(Packet230ModLoader packet, ServerPlayerEntity player) {}

    /** A player joined this server. */
    public void HandleLogin(ServerPlayerEntity player) {}

    /** A key a client sent ({@link ModLoaderMp#SendKey}). */
    public void HandleSendKey(ServerPlayerEntity player, int key) {}

    /** The client's screen for an id the server opened ({@link ModLoaderMp#RegisterGUI}). */
    public legacyconnector.vb1_7_3.net.minecraft.client.gui.screen.Screen HandleGUI(int id) { return null; }

    /** The help lines of this mod's commands. */
    public void GetCommandInfo(legacyconnector.vb1_7_3.net.minecraft.server.command.CommandOutput output) {}

    /** A command an operator or the console typed; true when it was this mod's. */
    public boolean HandleCommand(String command, String username, legacyconnector.vb1_7_3.net.minecraft.server.command.CommandOutput output,
            legacyconnector.vb1_7_3.net.minecraft.server.command.ServerCommandHandler console) {
        return false;
    }

    public void HandleTileEntityPacket(int x, int y, int z, int type, int[] ints, float[] floats, String[] strings) {}

    public boolean hasClientSide() {
        return true;
    }
}
