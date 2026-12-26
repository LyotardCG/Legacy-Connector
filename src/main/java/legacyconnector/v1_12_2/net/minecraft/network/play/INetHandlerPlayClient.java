package legacyconnector.v1_12_2.net.minecraft.network.play;

import legacyconnector.v1_12_2.net.minecraft.network.INetHandler;

/** The client's handler of the server's packets. */
public interface INetHandlerPlayClient extends INetHandler {
    /** The server ends the connection with a reason. */
    default void handleDisconnect(legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketDisconnect packet) {
    }

    // the packets a mod builds and hands to a handler; the packets the server sends are handled as modern ones and are not passed here

    default void handleTeams(legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketTeams packet) {
    }

    default void handleOpenWindow(legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketOpenWindow packet) {
    }

    default void handleConfirmTransaction(legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketConfirmTransaction packet) {
    }

    default void handleEntityMetadata(legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketEntityMetadata packet) {
    }

    default void handleWindowItems(legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketWindowItems packet) {
    }

    default void handleDestroyEntities(legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketDestroyEntities packet) {
    }

    default void handleScoreboardObjective(legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketScoreboardObjective packet) {
    }

    default void handleDisplayObjective(legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketDisplayObjective packet) {
    }

    default void handleMoveVehicle(legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketMoveVehicle packet) {
    }

    default void handlePlayerListHeaderFooter(legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketPlayerListHeaderFooter packet) {
    }

    default void handleUpdateBossInfo(legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketUpdateBossInfo packet) {
    }

    default void handleUpdateScore(legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketUpdateScore packet) {
    }

    default void handleAdvancementInfo(legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketAdvancementInfo packet) {
    }
}
