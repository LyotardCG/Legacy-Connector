package legacyconnector.v1_6_4.facade.forestry.api.recipes;

/**
 * Facade of the 1.7.10 Forestry API's {@code ISqueezerManager} for 1.4.7 to 1.6.4 mods (see {@code Hierarchy.facadeOf}): the Forestry API of those
 * versions took Forge's {@code LiquidStack} where the 1.7.10 one takes {@code FluidStack}; the loader links such calls here, the manager
 * first. A manager of that version's own (the original Forestry hosted) declares the old method and gets the call as is; the 1.7.10
 * managers get the liquids converted to fluids. Never instantiated.
 */
public final class ISqueezerManager {
    private ISqueezerManager() {}

    public static void addRecipe(legacyconnector.v1_7_10.forestry.api.recipes.ISqueezerManager self, int timePerItem, legacyconnector.v1_7_10.net.minecraft.item.ItemStack[] resources, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack liquid) {
        java.lang.reflect.Method own = org.kylepitcock.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.find(self, "addRecipe", int.class, legacyconnector.v1_7_10.net.minecraft.item.ItemStack[].class, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack.class);
        if (own != null) {
            org.kylepitcock.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.invoke(own, self, timePerItem, resources, liquid);
            return;
        }
        self.addRecipe(timePerItem, resources, org.kylepitcock.legacyconnector.v1_6_4.bridge.Liquids164.toFluid(liquid));
    }

    public static void addRecipe(legacyconnector.v1_7_10.forestry.api.recipes.ISqueezerManager self, int timePerItem, legacyconnector.v1_7_10.net.minecraft.item.ItemStack[] resources, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack liquid, legacyconnector.v1_7_10.net.minecraft.item.ItemStack remnants, int chance) {
        java.lang.reflect.Method own = org.kylepitcock.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.find(self, "addRecipe", int.class, legacyconnector.v1_7_10.net.minecraft.item.ItemStack[].class, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack.class, legacyconnector.v1_7_10.net.minecraft.item.ItemStack.class, int.class);
        if (own != null) {
            org.kylepitcock.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.invoke(own, self, timePerItem, resources, liquid, remnants, chance);
            return;
        }
        self.addRecipe(timePerItem, resources, org.kylepitcock.legacyconnector.v1_6_4.bridge.Liquids164.toFluid(liquid), remnants, chance);
    }
}
