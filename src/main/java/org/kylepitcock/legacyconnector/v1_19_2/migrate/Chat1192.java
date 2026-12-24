package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.time.Instant;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/** 1.19.2 signed-chat members that 1.19.3 removed or reshaped, on both sides (the client's are in {@link ClientChat1192}). */
public final class Chat1192 {
    private Chat1192() {}

    /**
     * {@code new ServerboundChatPacket(message, timeStamp, salt, signature, signedPreview, lastSeen)}: 1.21.1's packet. The preview flag is gone (a
     * preview is a server decoration now, {@link LegacyChatPreviewCache1192}).
     */
    public static ServerboundChatPacket chatPacket(String message, Instant timeStamp, long salt, MessageSignature signature, boolean signedPreview,
            LegacyLastSeenUpdate1192 lastSeen) {
        return new ServerboundChatPacket(message, timeStamp, salt, signature, lastSeen.modern());
    }

    /** {@code listener.chatPreviewCache}. */
    public static LegacyChatPreviewCache1192 chatPreviewCache(ServerGamePacketListenerImpl listener) {
        return LegacyChatPreviewCache1192.of(listener);
    }

    /**
     * {@code new MessageSignature(buf)} (1.19.2 read any length; an unsigned message had an empty signature): a flag, then 1.21.1's 256 bytes. Null is an
     * unsigned message (1.21.1 has no empty signature).
     */
    public static MessageSignature readSignature(FriendlyByteBuf buf) {
        return buf.readBoolean() ? MessageSignature.read(buf) : null;
    }

    /** {@code signature.write(buf)}, read back by {@link #readSignature}. */
    public static void writeSignature(MessageSignature signature, FriendlyByteBuf buf) {
        buf.writeBoolean(signature != null);
        if (signature != null) MessageSignature.write(buf, signature);
    }

    /**
     * Forge 43's {@code ServerChatEvent.canChangeMessage()}: false only where a signed message's preview had to match what was sent. The later chat
     * event decorates the signed message on the server, so a listener can always set the message.
     */
    /**
     * 1.19.2's {@code PlayerChatMessage.unsigned(signer, content)}: an unsigned message of the signer's sender with the plain text, showing the
     * decorated text when the content has one.
     */
    public static net.minecraft.network.chat.PlayerChatMessage unsigned(LegacyMessageSigner1192 signer, LegacyChatMessageContent1192 content) {
        var message = net.minecraft.network.chat.PlayerChatMessage.unsigned(signer.profileId(), content.plain());
        return content.isDecorated() ? message.withUnsignedContent(content.decorated()) : message;
    }

    public static boolean canChangeMessage(net.neoforged.neoforge.event.ServerChatEvent event) {
        return true;
    }
}
