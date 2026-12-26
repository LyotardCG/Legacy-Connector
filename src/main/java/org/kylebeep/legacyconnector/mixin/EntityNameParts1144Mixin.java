package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.v1_14_4.migrate.NameTags1144;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.14's {@code EntityRenderer.renderName(entity, x, y, z)}, which {@code render} called and 1.15 wrote into it: a renderer that overrides it decides itself
 * whether and what it draws (unless a handler of the name tag event denied the name). Applied only with a 1.14.4 or 1.13.2 mod ({@code LegacyMixinPlugin}).
 */
@Mixin(EntityRenderer.class)
public abstract class EntityNameParts1144Mixin {
    private static final String RENDER = "render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    @WrapOperation(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;shouldShowName(Lnet/minecraft/world/entity/Entity;)Z"), require = 0)
    private boolean legacyconnector$asksOldName(EntityRenderer<?> self, Entity entity, Operation<Boolean> original) {
        return this instanceof NameTags1144.OldName || original.call(self, entity);
    }

    @WrapOperation(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;renderNameTag(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/network/chat/Component;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IF)V"),
            require = 0)
    private void legacyconnector$oldName(EntityRenderer<?> self, Entity entity, Component name, PoseStack pose, MultiBufferSource buffers, int light,
            float partialTicks, Operation<Void> original) {
        if (this instanceof NameTags1144.OldName old) NameTags1144.ownName(old, entity, pose, buffers, light);
        else original.call(self, entity, name, pose, buffers, light, partialTicks);
    }
}
