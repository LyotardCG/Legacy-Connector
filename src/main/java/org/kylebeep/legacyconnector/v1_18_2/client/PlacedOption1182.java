package org.kylebeep.legacyconnector.v1_18_2.client;

import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import org.kylebeep.legacyconnector.v1_16_5.client.CycleOption1165;

/** An option whose button the screen has made already: 1.16 to 1.18.2 asked {@code CycleOption.createButton} for it, and mods hook that call. */
public final class PlacedOption1182 extends CycleOption1165 {
    private final AbstractWidget made;

    public PlacedOption1182(AbstractWidget made) {
        super("", (options, step) -> {
        }, (options, option) -> made.getMessage());
        this.made = made;
    }

    @Override
    public AbstractWidget createButton(Options options, int x, int y, int width) {
        return made;
    }
}
