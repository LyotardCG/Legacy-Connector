package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesClientGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link ClientGuiSectionHudHookMixin} for the parts of the HUD that Forge 1.20.1 draws itself, in {@code ForgeGui}. */
@CoremodHook
@Mixin(ForgeGui.class)
public abstract class ForgeGuiSectionHudHookMixin {
    @WrapOperation(method = {"renderSleepFade", "renderRecordOverlay", "renderTitle", "renderHealth", "renderArmor", "renderFood", "renderAir"}, remap = false,
            at = @At(value = "INVOKE", remap = true, target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V"), require = 0)
    private void legacyconnector$coremodHudSection(ProfilerFiller profiler, String name, Operation<Void> original, @Local(argsOnly = true) GuiGraphics graphics) {
        if (!CoremodSitesClientGui.PROFILE.listed()) {
            original.call(profiler, name);
            return;
        }
        GuiGraphics previous = CoremodSitesClientGui.guiSection(graphics);
        try {
            original.call(profiler, name);
        } finally {
            CoremodSitesClientGui.guiSection(previous);
        }
    }

    @WrapOperation(method = "renderHealthMount", remap = false,
            at = @At(value = "INVOKE", remap = true, target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V"), require = 0)
    private void legacyconnector$coremodHudSectionSwap(ProfilerFiller profiler, String name, Operation<Void> original, @Local(argsOnly = true) GuiGraphics graphics) {
        if (!CoremodSitesClientGui.PROFILE.listed()) {
            original.call(profiler, name);
            return;
        }
        GuiGraphics previous = CoremodSitesClientGui.guiSection(graphics);
        try {
            original.call(profiler, name);
        } finally {
            CoremodSitesClientGui.guiSection(previous);
        }
    }
}
