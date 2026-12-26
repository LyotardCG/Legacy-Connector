package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1's private {@code WorldSelectionList.WorldListEntry.loadWorld()} opened the chosen world after {@code joinWorld} had passed its checks; 1.21.1
 * opens it inside {@code joinWorld} itself ({@code WorldOpenFlows.openWorld(levelId, onFail)}). The method is put back ({@code E} row of
 * {@code forward/1.20.1/mixin-targets.tsv}) with an empty body and asked right before that call, so a mod's injection into it runs where 1.20.1 ran it
 * (a menu that shows a world in the background closes that world there before the chosen one opens). Applied before mods' mixins (priority).
 */
@Mixin(value = WorldSelectionList.WorldListEntry.class, priority = 100)
public abstract class WorldListEntryLoadWorldLegacy1201Mixin {
    @Inject(method = "joinWorld", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/worldselection/WorldOpenFlows;openWorld(Ljava/lang/String;Ljava/lang/Runnable;)V"))
    private void legacyconnector$beforeOpenWorld(CallbackInfo ci) {
        this.loadWorld();
    }

    /** The point 1.20.1 code hooked; 1.21.1's joinWorld does the opening after it. */
    private void loadWorld() {
    }
}
