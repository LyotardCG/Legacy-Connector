package legacyconnector.v1_6_4.facade.forestry.api.recipes;

/**
 * Facade of the 1.7.10 Forestry API's {@code IFermenterManager} for 1.4.7 to 1.6.4 mods (see {@code Hierarchy.facadeOf}): the Forestry API of those
 * versions took Forge's {@code LiquidStack} where the 1.7.10 one takes {@code FluidStack}; the loader links such calls here, the manager
 * first. A manager of that version's own (the original Forestry hosted) declares the old method and gets the call as is; the 1.7.10
 * managers get the liquids converted to fluids. Never instantiated.
 */
public final class IFermenterManager {
    private IFermenterManager() {}

    public static void addRecipe(legacyconnector.v1_7_10.forestry.api.recipes.IFermenterManager self, legacyconnector.v1_7_10.net.minecraft.item.ItemStack resource, int fermentationValue, float modifier, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack output) {
        java.lang.reflect.Method own = org.kylepitcock.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.find(self, "addRecipe", legacyconnector.v1_7_10.net.minecraft.item.ItemStack.class, int.class, float.class, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack.class);
        if (own != null) {
            org.kylepitcock.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.invoke(own, self, resource, fermentationValue, modifier, output);
            return;
        }
        self.addRecipe(resource, fermentationValue, modifier, org.kylepitcock.legacyconnector.v1_6_4.bridge.Liquids164.toFluid(output));
    }

    public static void addRecipe(legacyconnector.v1_7_10.forestry.api.recipes.IFermenterManager self, legacyconnector.v1_7_10.net.minecraft.item.ItemStack resource, int fermentationValue, float modifier, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack output, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack liquid) {
        java.lang.reflect.Method own = org.kylepitcock.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.find(self, "addRecipe", legacyconnector.v1_7_10.net.minecraft.item.ItemStack.class, int.class, float.class, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack.class, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack.class);
        if (own != null) {
            org.kylepitcock.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.invoke(own, self, resource, fermentationValue, modifier, output, liquid);
            return;
        }
        self.addRecipe(resource, fermentationValue, modifier, org.kylepitcock.legacyconnector.v1_6_4.bridge.Liquids164.toFluid(output), org.kylepitcock.legacyconnector.v1_6_4.bridge.Liquids164.toFluid(liquid));
    }
}
