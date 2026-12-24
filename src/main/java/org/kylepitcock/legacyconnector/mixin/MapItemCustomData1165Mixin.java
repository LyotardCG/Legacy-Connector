package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.MapData1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A Forge 1.16.5 map item that overrides {@code getCustomMapData(stack, world)} kept its own map data (under its own name): 1.16's
 * {@code FilledMapItem.inventoryTick} took the map from it, so the held map was updated by the item's {@code update} and sent to its holder. 1.21.1
 * reads the vanilla map of the stack's id there, and so does {@code getUpdatePacket(stack, level, player)}, which 1.16 also answered from that map (a mod's
 * override builds its own packet around {@code super.getUpdatePacket(...)}). An item marked {@link MapData1165.CustomMapData} (forward stage A1 bridge) answers instead; every other
 * map item keeps the game's map. Wrapped, so other mods' changes to the call still apply.
 */
@Mixin(MapItem.class)
public abstract class MapItemCustomData1165Mixin {
    @WrapOperation(method = "inventoryTick", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/MapItem;getSavedData(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;"))
    private MapItemSavedData legacyconnector$customMapData1165(ItemStack stack, Level level, Operation<MapItemSavedData> original) {
        if ((Object) this instanceof MapData1165.CustomMapData own) return own.getCustomMapData(stack, level);
        return original.call(stack, level);
    }

    @WrapOperation(method = "getUpdatePacket", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/MapItem;getSavedData(Lnet/minecraft/world/level/saveddata/maps/MapId;Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;"))
    private MapItemSavedData legacyconnector$customMapDataPacket1165(net.minecraft.world.level.saveddata.maps.MapId id, Level level,
            Operation<MapItemSavedData> original, @Local(argsOnly = true) ItemStack stack) {
        if ((Object) this instanceof MapData1165.CustomMapData own) return own.getCustomMapData(stack, level);
        return original.call(id, level);
    }
}
