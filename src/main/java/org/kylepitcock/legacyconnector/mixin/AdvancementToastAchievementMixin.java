package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.network.chat.Component;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.Achievements1710;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The toast of an advancement made from a legacy achievement says 1.7.10's "Achievement get!" in place of "Advancement Made!". */
@Mixin(AdvancementToast.class)
public abstract class AdvancementToastAchievementMixin {
    @Shadow @Final private AdvancementHolder advancement;

    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/advancements/AdvancementType;getDisplayName()Lnet/minecraft/network/chat/Component;"))
    private Component legacyconnector$achievementGet(Component original) {
        return Achievements1710.isAchievement(advancement.id()) ? Achievements1710.toastTitle() : original;
    }
}
