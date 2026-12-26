package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyListDirt1201;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyListLook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An old mod's list on the game's key list or options list has rows as wide as in its version ({@link LegacyListDirt1201#KEY_ROW}); 1.21.1's are 340 and 310. */
@Mixin({KeyBindsList.class, OptionsList.class})
public abstract class ListRowWidth1201Mixin {
    @ModifyReturnValue(method = "getRowWidth", at = @At("RETURN"))
    private int legacyconnector$oldRowWidth(int width) {
        if (((LegacyListLook) this).legacyconnector$look() == LegacyListDirt1201.NONE) return width;
        return (Object) this instanceof OptionsList ? LegacyListDirt1201.OPTION_ROW : LegacyListDirt1201.KEY_ROW;
    }
}
