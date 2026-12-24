package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.SignBlockEntity;

/**
 * 1.16's sign text: {@code SignBlockEntity.messages} (the four lines; private, mods read it through access transformers) and {@code getMessage(line)}.
 * 1.17 added filtered lines ({@code getMessage(line, filtered)}), 1.20 moved the lines into a front and a back {@code SignText}. 1.16 signs had one
 * side, the front: both read the front's unfiltered lines. The array is a copy, as every 1.16 reader in the survey only reads it (to copy, narrate or
 * compare the lines); a mod writes a line through {@code setMessage}, which the 1.19.2 stage maps.
 */
public final class SignText1165 {
    private SignText1165() {}

    public static Component[] messages(SignBlockEntity sign) {
        return sign.getFrontText().getMessages(false).clone();
    }

    public static Component getMessage(SignBlockEntity sign, int line) {
        return sign.getFrontText().getMessage(line, false);
    }
}
