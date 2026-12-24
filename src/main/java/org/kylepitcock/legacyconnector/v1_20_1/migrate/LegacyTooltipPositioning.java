package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;

/**
 * Implemented by a mod's widget that overrides 1.20.1's {@code AbstractWidget.createTooltipPositioner()} (forward/1.20.1/mc-bridges.tsv): where the
 * widget's tooltip is drawn. 1.21.1 moved the method, private, into the widget's tooltip holder; WidgetTooltipHolderLegacyPositioner1201Mixin asks the
 * override while the widget's render refreshes its tooltip ({@link #RENDERING}, set by AbstractWidgetLegacyTooltip1201Mixin).
 */
public interface LegacyTooltipPositioning {
    ClientTooltipPositioner createTooltipPositioner();

    /** The widget whose tooltip holder is refreshing on this thread, while its render does that. */
    ThreadLocal<LegacyTooltipPositioning> RENDERING = new ThreadLocal<>();
}
