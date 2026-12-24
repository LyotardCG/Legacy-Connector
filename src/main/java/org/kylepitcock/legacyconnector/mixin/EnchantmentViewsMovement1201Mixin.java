package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyEnchantmentViews;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The block-change point of a living entity, where 1.20.1 called {@code FrostWalkerEnchantment.onEntityMoved}: a 1.19.2/1.20.1 mixin of that method runs here,
 * after the entry's own {@code location_changed} effects ({@link LegacyEnchantmentViews#changedBlock}). Nothing is called without such a mixin.
 */
// priority above mods': Mixin refuses an injection into a method another mixin merged (a legacy mod's @Overwrite) unless the injecting mixin's
// priority is higher, and fails the whole class; applied after, the require = 0 injectors go into the mod's method where their point exists
@Mixin(value = LivingEntity.class, priority = 10000)
public abstract class EnchantmentViewsMovement1201Mixin {
    @Inject(method = "onChangedBlock", at = @At("TAIL"), require = 0)
    private void legacyconnector$changedBlock(ServerLevel level, BlockPos pos, CallbackInfo ci) {
        LegacyEnchantmentViews.changedBlock(level, (LivingEntity) (Object) this, pos);
    }
}
