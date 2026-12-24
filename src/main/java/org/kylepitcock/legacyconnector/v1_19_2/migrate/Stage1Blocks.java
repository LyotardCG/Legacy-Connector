package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.SignBlockEntity;

/**
 * Forward stage C (1.19.2 -> 1.20.1), stage 1 rows for blocks and block entities (forward/1.19.2/mc-calls.tsv). A 1.19.2 sign had one side; its text
 * is the front text of the two-sided sign of 1.20. Each method stands for a 1.19.2 member the translated code called; the comment names it.
 */
public final class Stage1Blocks {
    private Stage1Blocks() {}

    /** {@code SignBlockEntity.setMessage(int, Component)}. */
    public static void setMessage(SignBlockEntity sign, int line, Component message) {
        sign.updateText(text -> text.setMessage(line, message), true);
    }

    /** {@code SignBlockEntity.getMessage(int, boolean filtered)}. */
    public static Component getMessage(SignBlockEntity sign, int line, boolean filtered) {
        return sign.getFrontText().getMessage(line, filtered);
    }

    /** {@code SignBlockEntity.getRenderMessages(boolean filtered, Function)}: the formatted lines of the front text, cached by the text as before. */
    public static net.minecraft.util.FormattedCharSequence[] getRenderMessages(SignBlockEntity sign, boolean filtered,
            java.util.function.Function<Component, net.minecraft.util.FormattedCharSequence> formatter) {
        return sign.getFrontText().getRenderMessages(filtered, formatter);
    }

    /**
     * {@code SignBlockEntity.setEditable(boolean)}: 1.19.2 kept an unsaved flag that the sign was cleared of after an edit. 1.20 signs take edits
     * while they are not waxed, from the player allowed to edit them; clearing that player is what "not editable" did, and true asks nothing more.
     */
    public static void setEditable(SignBlockEntity sign, boolean editable) {
        if (!editable) sign.setAllowedPlayerEditor(null);
    }

    /** {@code SignBlockEntity.setColor(DyeColor)}: true when the color changed. */
    public static boolean setColor(SignBlockEntity sign, DyeColor color) {
        if (sign.getFrontText().getColor() == color) return false;
        return sign.updateText(text -> text.setColor(color), true);
    }

    /** {@code SignBlockEntity.getColor()}. */
    public static DyeColor getColor(SignBlockEntity sign) {
        return sign.getFrontText().getColor();
    }

    /** {@code SignBlockEntity.hasGlowingText()}. */
    public static boolean hasGlowingText(SignBlockEntity sign) {
        return sign.getFrontText().hasGlowingText();
    }

    /** {@code SignBlockEntity.setHasGlowingText(boolean)}: true when it changed. */
    public static boolean setHasGlowingText(SignBlockEntity sign, boolean glowing) {
        if (sign.getFrontText().hasGlowingText() == glowing) return false;
        return sign.updateText(text -> text.setHasGlowingText(glowing), true);
    }
}
