package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.network.chat.Component;

/**
 * 1.19.2's {@code ChatMessageContent} (removed in 1.19.3): a chat message's plain text and the component it shows as (a chat preview's decoration).
 * 1.21.1 signs the plain text only and decorates on the server ({@link LegacyChatPreviewCache1192}).
 */
public record LegacyChatMessageContent1192(String plain, Component decorated) {
    public LegacyChatMessageContent1192(String plain) {
        this(plain, Component.literal(plain));
    }

    public boolean isDecorated() {
        return !decorated.equals(Component.literal(plain));
    }
}
