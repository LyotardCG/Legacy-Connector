package org.kylepitcock.legacyconnector.v1_16_5.client.gui;

import java.util.List;
import java.util.Optional;
import net.minecraft.util.FormattedCharSequence;

/**
 * Minecraft 1.16's {@code TooltipAccessor} (removed in 1.19.3, when widgets got {@code Tooltip} objects): a widget that answers its own tooltip
 * lines. Forward stage A1 renames the interface here, so mods' widgets that implement it (cycle buttons, option widgets) keep linking; calls of
 * {@code getTooltip()} on it go through {@code GuiLists1165.tooltip}, which also answers for the layer's option button and slider (those cannot
 * implement this: 1.21.1's {@code AbstractWidget.getTooltip()} has the name with another return type).
 */
public interface TooltipAccessor1165 {
    Optional<List<FormattedCharSequence>> getTooltip();
}
