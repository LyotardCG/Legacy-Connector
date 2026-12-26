package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.inventory.AbstractContainerMenu;
import org.kylebeep.legacyconnector.core.MenuViews;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** A menu keeps the legacy containers that show it (see {@link MenuViews}). */
@Mixin(AbstractContainerMenu.class)
public abstract class MenuViewsMixin implements MenuViews.Holder {
    @Unique
    private Object[] legacyconnector$views;

    @Override
    public Object[] legacyconnector$views() {
        return legacyconnector$views;
    }

    @Override
    public void legacyconnector$views(Object[] views) {
        legacyconnector$views = views;
    }
}
