package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;

/**
 * 1.16's {@code ClientboundSetTitlesPacket.Type} (STitlePacket.Type): 1.17 split the title packet into one packet per action. Forward/1.16.5/mc-classes.tsv
 * renames the enum to this one; the packet's constructors become {@link #packet} calls (mc-calls.tsv), which answer the 1.17 packet of the action.
 */
public enum TitleType1165 {
    TITLE, SUBTITLE, ACTIONBAR, TIMES, CLEAR, RESET;

    /** {@code new ClientboundSetTitlesPacket(type, text)}: the times packet keeps 1.16's defaults (10, 70, 20 ticks). */
    public static Packet<?> packet(TitleType1165 type, Component text) {
        return packet(type, text, 10, 70, 20);
    }

    /** {@code new ClientboundSetTitlesPacket(type, text, fadeIn, stay, fadeOut)}. */
    public static Packet<?> packet(TitleType1165 type, Component text, int fadeIn, int stay, int fadeOut) {
        return switch (type) {
            case TITLE -> new ClientboundSetTitleTextPacket(text);
            case SUBTITLE -> new ClientboundSetSubtitleTextPacket(text);
            case ACTIONBAR -> new ClientboundSetActionBarTextPacket(text);
            case TIMES -> new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut);
            case CLEAR -> new ClientboundClearTitlesPacket(false);
            case RESET -> new ClientboundClearTitlesPacket(true);
        };
    }

    /** {@code new ClientboundSetTitlesPacket(fadeIn, stay, fadeOut)}: the times. */
    public static Packet<?> times(int fadeIn, int stay, int fadeOut) {
        return new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut);
    }
}
