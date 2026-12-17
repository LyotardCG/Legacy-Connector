package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.network.FriendlyByteBuf;

/** A mod's own GeckoLib 4.8 {@code SerializableDataTicket}: the translator puts this on the class, 4.9 gets a codec over the two methods. */
public interface GeckoTicket {
    void encode(Object data, FriendlyByteBuf buffer);

    Object decode(FriendlyByteBuf buffer);
}
