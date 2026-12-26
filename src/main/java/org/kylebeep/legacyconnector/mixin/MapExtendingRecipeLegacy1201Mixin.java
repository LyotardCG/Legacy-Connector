package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.MapExtendingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.kylebeep.legacyconnector.v1_20_1.migrate.RoundCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The body of {@code MapExtendingRecipe.matches} up to 1.20.1 after its shape test, for hooks in it; it can only refuse what 1.21.1 accepts. */
@Mixin(value = MapExtendingRecipe.class, priority = 100)
public abstract class MapExtendingRecipeLegacy1201Mixin {
    @Unique
    private static byte legacyconnector$path;

    @Inject(method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$oldMatches(CraftingInput input, Level level, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) return;
        byte b = legacyconnector$path;
        if (b == 0) legacyconnector$path = b = LegacyHookTargets.hooked("net/minecraft/world/item/crafting/MapExtendingRecipe", "lc$legacyMatches",
                "(Lnet/minecraft/world/inventory/CraftingContainer;Lnet/minecraft/world/level/Level;)Z") ? (byte) 2 : (byte) 1;
        if (b == 2 && !lc$legacyMatches(RoundCompat.craftingContainer(input), level)) cir.setReturnValue(false);
    }

    private boolean lc$legacyMatches(CraftingContainer container, Level level) {
        ItemStack map = ItemStack.EMPTY;
        for (int i = 0; i < container.getContainerSize() && map.isEmpty(); ++i) {
            ItemStack stack = container.getItem(i);
            if (stack.is(Items.FILLED_MAP)) map = stack;
        }
        if (map.isEmpty()) return false;
        MapItemSavedData data = MapItem.getSavedData(map, level);
        if (data == null) return false;
        return !data.isExplorationMap() && data.scale < 4;
    }
}
