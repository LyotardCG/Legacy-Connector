package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.EditBoxShift1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.14-1.20.1's {@code EditBox.keyPressed} began with {@code if (!canConsumeInput()) return false; shiftPressed = Screen.hasShiftDown();}. 1.20.2 removed the
 * field; {@link EditBoxShift1201} keeps it for translated mods, which read it through their old cursor calls and accessors. Only records the value: the key
 * handling itself is 1.21.1's.
 */
@Mixin(EditBox.class)
public abstract class EditBoxShiftPressed1201Mixin {
    @Inject(method = "keyPressed", at = @At("HEAD"))
    private void legacyconnector$shiftPressed(int key, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        EditBox self = (EditBox) (Object) this;
        if (self.canConsumeInput()) EditBoxShift1201.setShiftPressed(self, Screen.hasShiftDown());
    }
}
