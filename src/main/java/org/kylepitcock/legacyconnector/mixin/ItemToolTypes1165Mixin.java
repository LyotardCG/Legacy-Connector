package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.item.Item;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.Harvest1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge 1.16 items carried the tool types of their properties ({@code addToolType}); 1.21.1 items keep no properties, so the tool types a legacy mod gave
 * them are copied to the item when it is built ({@link Harvest1165}; nothing is recorded, and nothing happens, without a Forge 1.16 mod).
 */
@Mixin(Item.class)
public abstract class ItemToolTypes1165Mixin {
    @Inject(method = "<init>", at = @At("TAIL"), require = 0)
    private void legacyconnector$toolTypes(Item.Properties properties, CallbackInfo ci) {
        Harvest1165.itemMade((Item) (Object) this, properties);
    }
}
