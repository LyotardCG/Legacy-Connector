package org.kylebeep.legacyconnector.v1_16_5.client.gui;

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

    /** {@code ObjectSelectionList.Entry.getNarration()} (1.17): a 1.16 list entry told the narrator nothing. */
    public static net.minecraft.network.chat.Component entryNarration(Object entry) {
        return net.minecraft.network.chat.CommonComponents.EMPTY;
    }

    /** {@code ContainerObjectSelectionList.Entry.narratables()} (1.17): the entry's children that can tell what they are. */
    public static java.util.List<net.minecraft.client.gui.narration.NarratableEntry> narratables(Object entry) {
        java.util.List<net.minecraft.client.gui.narration.NarratableEntry> out = new java.util.ArrayList<>();
        for (Object child : ((net.minecraft.client.gui.components.events.ContainerEventHandler) entry).children()) {
            if (child instanceof net.minecraft.client.gui.narration.NarratableEntry narratable) out.add(narratable);
        }
        return out;
    }
}
