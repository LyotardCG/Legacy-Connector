package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.network.protocol.common.ServerboundClientInformationPacket;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.ChatVisiblity;

/**
 * 1.20.1's {@code ServerboundClientInformationPacket} was a record of the client's settings (language, view distance, ...). Since 1.20.2 it holds one
 * {@link ClientInformation} with the same components, which {@code ServerPlayer.updateOptions} takes.
 */
public final class ClientInformation1201 {
    private ClientInformation1201() {}

    /** The packet a hook of 1.20.1's {@code ServerPlayer.updateOptions(packet)} reads. */
    public static ServerboundClientInformationPacket packet(ClientInformation information) {
        return new ServerboundClientInformationPacket(information);
    }

    public static String language(ServerboundClientInformationPacket packet) {
        return packet.information().language();
    }

    public static int viewDistance(ServerboundClientInformationPacket packet) {
        return packet.information().viewDistance();
    }

    public static ChatVisiblity chatVisibility(ServerboundClientInformationPacket packet) {
        return packet.information().chatVisibility();
    }

    public static boolean chatColors(ServerboundClientInformationPacket packet) {
        return packet.information().chatColors();
    }

    public static int modelCustomisation(ServerboundClientInformationPacket packet) {
        return packet.information().modelCustomisation();
    }

    public static HumanoidArm mainHand(ServerboundClientInformationPacket packet) {
        return packet.information().mainHand();
    }

    public static boolean textFilteringEnabled(ServerboundClientInformationPacket packet) {
        return packet.information().textFilteringEnabled();
    }

    public static boolean allowsListing(ServerboundClientInformationPacket packet) {
        return packet.information().allowsListing();
    }
}
