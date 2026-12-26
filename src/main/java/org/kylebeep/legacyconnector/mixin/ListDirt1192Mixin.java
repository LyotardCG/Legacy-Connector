package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.gui.components.AbstractSelectionList;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MenuDirt1192;
import org.spongepowered.asm.mixin.Mixin;

/** The numbers of the old dirt, in a method that mods' {@code @ModifyConstant} hooks can change ({@link MenuDirt1192}); merged before any mod's mixin. */
@Mixin(value = AbstractSelectionList.class, priority = 100)
public abstract class ListDirt1192Mixin implements MenuDirt1192.Source {
    @Override
    public MenuDirt1192 legacyconnector$dirt() {
        return new MenuDirt1192(64, 32, 32.0F);
    }
}
