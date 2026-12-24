package org.kylepitcock.legacyconnector.mixin;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LootSerializerHooks1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Wraps each vanilla loot function codec as it is registered, so 1.20.1 handlers of the function's old JSON {@code Serializer}
 * ({@link LootSerializerHooks1201}) still read and write their fields.
 */
@Mixin(LootItemFunctions.class)
public abstract class LootCodecLegacySerializerHooks1201Mixin {
    @ModifyVariable(method = "register", at = @At("HEAD"), argsOnly = true, require = 0)
    private static MapCodec<?> legacyconnector$legacySerializerHooks(MapCodec<?> codec) {
        return LootSerializerHooks1201.wrap(codec);
    }
}
