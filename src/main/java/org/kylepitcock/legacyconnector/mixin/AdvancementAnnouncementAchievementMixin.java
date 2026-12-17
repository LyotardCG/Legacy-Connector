package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.Achievements1710;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The chat line of an advancement made from a legacy achievement is 1.7.10's "%s has just earned the achievement %s". */
@Mixin(AdvancementType.class)
public abstract class AdvancementAnnouncementAchievementMixin {
    @Inject(method = "createAnnouncement", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$achievementAnnouncement(AdvancementHolder holder, ServerPlayer player, CallbackInfoReturnable<MutableComponent> cir) {
        if (Achievements1710.isAchievement(holder.id())) cir.setReturnValue(Achievements1710.announcement(holder, player));
    }
}
