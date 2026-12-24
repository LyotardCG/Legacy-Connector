package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import javax.annotation.Nullable;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/**
 * Private Minecraft methods that mods reach through a mixin {@code @Invoker}, whose 1.20.1 shape 1.21.1 changed: each helper does what the 1.20.1 method did,
 * on 1.21.1 types, as the 1.21.1 method does it (a private method cannot be called from here, so its few lines are repeated).
 */
public final class ReshapedInvokers1201 {
    private ReshapedInvokers1201() {}

    /**
     * Forge 1.20.1's instance {@code AbstractFurnaceBlockEntity.canBurn(registryAccess, recipe, items, maxStackSize)}: 1.21.1's is static and takes the recipe
     * holder and the furnace. Same test: an input, a non-empty result that fits the output slot.
     */
    public static boolean furnaceCanBurn(AbstractFurnaceBlockEntity furnace, RegistryAccess registryAccess, @Nullable Recipe<?> recipe, NonNullList<ItemStack> items,
            int maxStackSize) {
        if (items.get(0).isEmpty() || recipe == null) return false;
        ItemStack result = recipe instanceof AbstractCookingRecipe cooking
                ? cooking.assemble(new SingleRecipeInput(furnace.getItem(0)), registryAccess)
                : recipe.getResultItem(registryAccess);
        if (result.isEmpty()) return false;
        ItemStack out = items.get(2);
        if (out.isEmpty()) return true;
        if (!ItemStack.isSameItemSameComponents(out, result)) return false;
        int sum = out.getCount() + result.getCount();
        return sum <= maxStackSize && sum <= out.getMaxStackSize() || sum <= result.getMaxStackSize();
    }

    /**
     * 1.20.1's static {@code MapItem.createAndStoreSavedData(stack, level, x, z, scale, tracking, unlimited, dimension)}: a fresh map stored under a free id,
     * which the stack then names (1.21.1's {@code createNewSavedData} returns the id; the stack carries it as its map id component).
     */
    public static void createAndStoreSavedData(ItemStack stack, Level level, int x, int z, int scale, boolean trackingPosition, boolean unlimitedTracking,
            ResourceKey<Level> dimension) {
        MapItemSavedData data = MapItemSavedData.createFresh(x, z, (byte) scale, trackingPosition, unlimitedTracking, dimension);
        MapId id = level.getFreeMapId();
        level.setMapData(id, data);
        stack.set(DataComponents.MAP_ID, id);
    }

    /**
     * 1.20.1's {@code RenderChunk.beginLayer(builder)} (a mixin invoker; mods drawing their own geometry into a chunk layer start the layer's buffer with it):
     * the buffer begins as block quads, as it did there. The section is not needed for that.
     */
    public static void beginLayer(net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection section, CompatBufferBuilder builder) {
        builder.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.BLOCK);
    }
}
