package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.LastSeenMessages;

/**
 * 1.19.2's {@code LastSeenMessages.Update} (the messages a client acknowledges with a chat message it sends: the list it signed, the last one it
 * received). 1.21.1's {@code Update} is another record (an offset and a bit set) under the same name; a 1.19.2 mod's update is this class, which holds
 * 1.21.1's pair from {@code LastSeenMessagesTracker.generateAndApplyUpdate}: the list the signature covers ({@link #lastSeen}) and the update the server
 * applies ({@link #modern}). On the wire it is 1.21.1's update; the list stays with the client, which signed it.
 */
public final class LegacyLastSeenUpdate1192 {
    private final LastSeenMessages lastSeen;
    private final LastSeenMessages.Update update;

    public LegacyLastSeenUpdate1192(LastSeenMessages lastSeen, LastSeenMessages.Update update) {
        this.lastSeen = lastSeen;
        this.update = update;
    }

    public LegacyLastSeenUpdate1192(FriendlyByteBuf buf) {
        this(LastSeenMessages.EMPTY, new LastSeenMessages.Update(buf));
    }

    public void write(FriendlyByteBuf buf) {
        update.write(buf);
    }

    public LastSeenMessages lastSeen() {
        return lastSeen;
    }

    public LastSeenMessages.Update modern() {
        return update;
    }
}
