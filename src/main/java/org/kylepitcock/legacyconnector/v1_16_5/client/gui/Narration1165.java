package org.kylepitcock.legacyconnector.v1_16_5.client.gui;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;

/**
 * Widget narration for 1.16.5 classes (forward/1.16.5/mc-defaults.tsv). 1.17 made {@code updateNarration} abstract (1.21.1:
 * {@code AbstractWidget.updateWidgetNarration}); a 1.16 widget that extends {@code Widget} directly never wrote it, and a screen holding one failed
 * with AbstractMethodError as soon as it opened (narration runs in {@code Screen.init}). 1.16's widgets narrated their message, as this does.
 */
public final class Narration1165 {
    private Narration1165() {}

    public static void updateWidgetNarration(Object self, NarrationElementOutput output) {
        if (self instanceof AbstractWidget w && w.getMessage() != null) output.add(NarratedElementType.TITLE, w.getMessage());
    }
}
