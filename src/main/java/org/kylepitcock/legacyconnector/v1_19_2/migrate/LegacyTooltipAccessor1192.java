package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.List;
import net.minecraft.util.FormattedCharSequence;

/**
 * Minecraft 1.19.2's {@code TooltipAccessor} (removed in 1.19.3, when widgets got {@code Tooltip} objects): a widget or list entry that answers its own
 * tooltip lines, which the screen holding it reads and draws. The class row of the 1.19.2 stage renames the interface here, so mods' widgets that
 * implement it (and their screens' {@code instanceof} checks and calls) keep linking; 1.21.1's {@code AbstractWidget.getTooltip()} returns a
 * {@code Tooltip}, so the two methods differ by return type and do not meet.
 */
public interface LegacyTooltipAccessor1192 {
    List<FormattedCharSequence> getTooltip();
}
