package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.util.FormattedCharSequence;
import org.junit.jupiter.api.Test;

/** Forge 36's tooltip width: the event's components are recognised as the gathered tooltip; without a 1.16 tooltip call nothing is changed. */
class TooltipStyle1165Test {
    private static ClientTooltipComponent line() {
        return ClientTooltipComponent.create(FormattedCharSequence.EMPTY);
    }

    @Test
    void theEventsViewIsTheGatheredList() {
        List<ClientTooltipComponent> gathered = List.of(line(), line());
        assertTrue(TooltipStyle1165.same(Collections.unmodifiableList(gathered), gathered), "NeoForge hands out an unmodifiable view");
        assertFalse(TooltipStyle1165.same(List.of(line(), line()), gathered), "other components of the same size");
        assertFalse(TooltipStyle1165.same(List.of(gathered.get(0)), gathered));
    }

    @Test
    void nothingChangesBeforeA116Call() {
        if (TooltipStyle1165.installed()) return; // another test drew a tooltip first
        List<ClientTooltipComponent> components = List.of(line());
        assertSame(components, TooltipStyle1165.gathered(components));
        assertSame(components, TooltipStyle1165.components(components));
    }
}
