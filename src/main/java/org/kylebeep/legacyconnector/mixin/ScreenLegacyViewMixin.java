package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.gui.screens.Screen;
import org.kylebeep.legacyconnector.core.client.LegacyScreenView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** The field of {@link LegacyScreenView}: the legacy stand-in of this screen. */
@Mixin(Screen.class)
public abstract class ScreenLegacyViewMixin implements LegacyScreenView {
    @Unique
    private Object legacyconnector$legacyView;

    @Override
    public Object legacyconnector$view() {
        return legacyconnector$legacyView;
    }

    @Override
    public void legacyconnector$view(Object view) {
        legacyconnector$legacyView = view;
    }
}
