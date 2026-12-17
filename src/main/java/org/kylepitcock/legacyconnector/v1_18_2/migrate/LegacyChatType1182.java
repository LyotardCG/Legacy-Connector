package org.kylepitcock.legacyconnector.v1_18_2.migrate;

/**
 * Minecraft 1.18.2's {@code ChatType} enum (1.19 made chat types registry entries and moved server messages to {@code sendSystemMessage}). Forward
 * stage B renames the class to this one; {@link Chat1182} turns the calls that took one into their 1.21.1 equivalents.
 */
public enum LegacyChatType1182 {
    CHAT((byte) 0, false),
    SYSTEM((byte) 1, true),
    GAME_INFO((byte) 2, true);

    private final byte index;
    private final boolean interrupt;

    LegacyChatType1182(byte index, boolean interrupt) {
        this.index = index;
        this.interrupt = interrupt;
    }

    public byte getIndex() {
        return index;
    }

    public boolean shouldInterrupt() {
        return interrupt;
    }

    public static LegacyChatType1182 getForIndex(byte index) {
        for (LegacyChatType1182 t : values()) if (t.index == index) return t;
        return CHAT;
    }
}
