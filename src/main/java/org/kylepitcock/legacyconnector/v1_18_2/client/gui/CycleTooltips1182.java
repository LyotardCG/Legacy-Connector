package org.kylepitcock.legacyconnector.v1_18_2.client.gui;

import java.util.List;
import java.util.function.Function;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import org.kylepitcock.legacyconnector.v1_19_2.client.OptionTooltips1192;

/**
 * 1.18.2's {@code CycleButton.TooltipSupplier} was a {@code Function<T, List<FormattedCharSequence>>} (stage B's mc-classes.tsv renames it to
 * {@link Function}); 1.19.3 on take an {@code OptionInstance.TooltipSupplier} that answers a {@link Tooltip}. The mod's function is asked on each tooltip
 * and its lines become the tooltip's text; no lines is no tooltip, as in 1.18.2.
 */
public final class CycleTooltips1182 {
    private CycleTooltips1182() {}

    /** {@code CycleButton.Builder.withTooltip(supplier)}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static CycleButton.Builder withTooltip(CycleButton.Builder builder, Function supplier) {
        if (supplier == null) return builder;
        return builder.withTooltip(value -> {
            Object lines = supplier.apply(value);
            return lines instanceof List<?> list && !list.isEmpty() ? Tooltip.create(OptionTooltips1192.text(list)) : null;
        });
    }
}
