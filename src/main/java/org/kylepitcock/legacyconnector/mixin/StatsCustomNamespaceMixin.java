package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.Stats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1's {@code Stats.registerCustom(String, StatFormatter)} parsed its name as a resource location ({@code new ResourceLocation(name)}: a name with a
 * namespace such as {@code botania:corporea_items_requested} kept it); 1.21.1's {@code makeCustomStat} builds {@code minecraft:<name>} and throws on a colon.
 * A mod's mixin invoker onto it (Botania's StatsAccessor) passes such names, so a name with a colon is parsed.
 */
@Mixin(Stats.class)
public abstract class StatsCustomNamespaceMixin {
    @WrapOperation(method = "makeCustomStat", at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/ResourceLocation;withDefaultNamespace(Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;"), require = 0)
    private static ResourceLocation legacyconnector$namespacedCustomStat(String name, Operation<ResourceLocation> original) {
        return name.indexOf(':') >= 0 ? ResourceLocation.parse(name) : original.call(name);
    }
}
