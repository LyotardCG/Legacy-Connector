package org.kylepitcock.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.kylepitcock.legacyconnector.v1_16_5.client.DispatcherSections1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Marks the vanilla compile's gathering of NeoForge's extra section renderers ({@code AddSectionGeometryEvent}): the vanilla section compiler calls the
 * block dispatcher for every block itself, so {@link DispatcherSections1165} adds its pass for a mod's own dispatcher only to sections another mesher
 * builds (one that tesselates models without the dispatcher).
 */
@Mixin(targets = "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection")
public abstract class SectionTask1165Mixin {
    @WrapOperation(method = "createCompileTask", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/client/ClientHooks;gatherAdditionalRenderers(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/Level;)Ljava/util/List;"),
            require = 0)
    private List<?> legacyconnector$vanillaGather(BlockPos origin, Level level, Operation<List<?>> original) {
        boolean before = DispatcherSections1165.enterVanillaGather();
        try {
            return original.call(origin, level);
        } finally {
            DispatcherSections1165.exitVanillaGather(before);
        }
    }
}
