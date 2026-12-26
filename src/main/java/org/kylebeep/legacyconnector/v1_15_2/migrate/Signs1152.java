package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.SignBlockEntity;

/**
 * What 1.14's and 1.15's {@code SignBlockEntity} kept for its renderer. {@code getRenderMessage(line, format)}: the line as the caller lays it out. Until
 * 1.14 the sign also held the text cursor of the edit screen ({@code setCursorInfo} and its getters, no line and no cursor to begin with); 1.15 gave the
 * edit screen a renderer of its own. A mod with its own sign screen and renderer passes the cursor through its sign, so the four values are kept per sign.
 */
public final class Signs1152 {
    private record Cursor(int line, int position, int selection, boolean shown) {}

    private static final Cursor NONE = new Cursor(-1, -1, -1, false);
    private static final Map<SignBlockEntity, Cursor> CURSORS = new WeakHashMap<>();

    private Signs1152() {}

    /** The original kept the answer until the line changed; asking the caller's function each time gives the same text. */
    public static String renderMessage(SignBlockEntity sign, int line, Function<Component, String> format) {
        Component message = sign.getFrontText().getMessage(line, false);
        return message == null ? null : format.apply(message);
    }

    private static Cursor cursor(SignBlockEntity sign) {
        synchronized (CURSORS) {
            return CURSORS.getOrDefault(sign, NONE);
        }
    }

    public static void setCursorInfo(SignBlockEntity sign, int line, int position, int selection, boolean shown) {
        synchronized (CURSORS) {
            CURSORS.put(sign, new Cursor(line, position, selection, shown));
        }
    }

    public static void resetCursorInfo(SignBlockEntity sign) {
        synchronized (CURSORS) {
            CURSORS.remove(sign);
        }
    }

    public static boolean isShowCursor(SignBlockEntity sign) {
        return cursor(sign).shown();
    }

    public static int getSelectedLine(SignBlockEntity sign) {
        return cursor(sign).line();
    }

    public static int getCursorPos(SignBlockEntity sign) {
        return cursor(sign).position();
    }

    public static int getSelectionPos(SignBlockEntity sign) {
        return cursor(sign).selection();
    }

    /** {@code new ServerboundSignUpdatePacket(pos, line, line, line, line)} sent each line's plain text; 1.20 signs also have a back. */
    public static net.minecraft.network.protocol.game.ServerboundSignUpdatePacket updatePacket(net.minecraft.core.BlockPos pos, Component first, Component second,
            Component third, Component fourth) {
        return new net.minecraft.network.protocol.game.ServerboundSignUpdatePacket(pos, true, first.getString(), second.getString(), third.getString(),
                fourth.getString());
    }

    /** 1.14's signs without a wood type: its renderer gave every sign that is not one of the game's the oak texture. */
    public static net.minecraft.world.level.block.state.properties.WoodType oak() {
        return net.minecraft.world.level.block.state.properties.WoodType.OAK;
    }
}
