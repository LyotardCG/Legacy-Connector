package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/**
 * Issue 501: the stored game mode a legacy readFromNBT applies to a live server player. Only server players are touched; without a server
 * player (or without the key) the call does nothing. The player path needs a running server and was not exercised here.
 */
class LegacyPlayerGameTypeTest {
    @Test
    void anythingButAServerPlayerIsLeftAlone() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("playerGameType", 1);
        assertDoesNotThrow(() -> LegacyPlayerGameType.apply(null, tag));
        assertDoesNotThrow(() -> LegacyPlayerGameType.apply(null, null));
    }
}
