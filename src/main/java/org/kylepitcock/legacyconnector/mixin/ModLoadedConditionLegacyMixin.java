package org.kylepitcock.legacyconnector.mixin;

import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import org.kylepitcock.legacyconnector.core.LegacyMods;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A modern data condition {@code neoforge:mod_loaded <id>} asks for the modern mod of that id. A legacy mod run through a shim (1.7.10,
 * 1.12.2, Beta and the like) that holds the id is not it: modern mods' integration data then names blocks and items only the modern
 * version has (Pastel's {@code botania:enchanted_soil} recipe broke its loader next to legacy Botania). Legacy mods hosted in place
 * (1.20.1 and other 1.13+ versions) keep counting: their converted data and add-ons (Tetranomicon on tetra) mean them. Legacy data
 * packs of shim-hosted mods test their conditions themselves and never reach this one. A modern mod id that {@code core/ModernNames} serves
 * (a table maps the modern version's ids onto the legacy mod's items) does count: its add-ons' data names ids that exist then.
 */
@Mixin(value = ModLoadedCondition.class, remap = false)
public abstract class ModLoadedConditionLegacyMixin {
    @Inject(method = "test", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$shimHostedIsNotModern(ICondition.IContext context, CallbackInfoReturnable<Boolean> cir) {
        String id = ((ModLoadedCondition) (Object) this).modid();
        if (org.kylepitcock.legacyconnector.core.ModernNames.serves(id)) cir.setReturnValue(true);
        else if (LegacyMods.shimHostedId(id)) cir.setReturnValue(false);
    }
}
