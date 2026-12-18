package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.advancements.Advancement;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.Achievements1710;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge 1.20.1 replacement of the upstream mixin (same name, see build.gradle): the chat line of an advancement made from a legacy achievement is
 * 1.7.10's "%s has just earned the achievement %s". 1.20.1 builds the line inside PlayerAdvancements.award (1.21: AdvancementType.createAnnouncement).
 */
@Mixin(PlayerAdvancements.class)
public abstract class AdvancementAnnouncementAchievementMixin {
    @Shadow private ServerPlayer player;

    @WrapOperation(method = "award", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"),
            require = 0)
    private MutableComponent legacyconnector$achievementAnnouncement(String key, Object[] args, Operation<MutableComponent> original, Advancement advancement,
            String criterion) {
        if (key.startsWith("chat.type.advancement.") && Achievements1710.isAchievement(advancement.getId())) return Achievements1710.announcement(advancement, player);
        return original.call(key, args);
    }
}
