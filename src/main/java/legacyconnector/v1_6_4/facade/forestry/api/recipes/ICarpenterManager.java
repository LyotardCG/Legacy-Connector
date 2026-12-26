package legacyconnector.v1_6_4.facade.forestry.api.recipes;

/**
 * Facade of the 1.7.10 Forestry API's {@code ICarpenterManager} for 1.4.7 to 1.6.4 mods (see {@code Hierarchy.facadeOf}): the Forestry API of those
 * versions took Forge's {@code LiquidStack} where the 1.7.10 one takes {@code FluidStack}; the loader links such calls here, the manager
 * first. A manager of that version's own (the original Forestry hosted) declares the old method and gets the call as is; the 1.7.10
 * managers get the liquids converted to fluids. Never instantiated.
 */
public final class ICarpenterManager {
    private ICarpenterManager() {}

    public static void addRecipe(legacyconnector.v1_7_10.forestry.api.recipes.ICarpenterManager self, int packagingTime, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack liquid, legacyconnector.v1_7_10.net.minecraft.item.ItemStack box, legacyconnector.v1_7_10.net.minecraft.item.ItemStack product, java.lang.Object[] materials) {
        java.lang.reflect.Method own = org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.find(self, "addRecipe", int.class, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack.class, legacyconnector.v1_7_10.net.minecraft.item.ItemStack.class, legacyconnector.v1_7_10.net.minecraft.item.ItemStack.class, java.lang.Object[].class);
        if (own != null) {
            org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.invoke(own, self, packagingTime, liquid, box, product, materials);
            return;
        }
        self.addRecipe(packagingTime, org.kylebeep.legacyconnector.v1_6_4.bridge.Liquids164.toFluid(liquid), box, product, materials);
    }

    /**
     * 1.4.7 to 1.6.4 {@code addCrating(oreName, uncrated, crated)}: nine of the ore name around a crate with 100 mB of water in 5 ticks give the
     * crated item; the crated item alone gives nine back. Nothing is packed where Forestry's crate does not exist (there is no box to ask for).
     */
    public static void addCrating(legacyconnector.v1_7_10.forestry.api.recipes.ICarpenterManager self, String toCrate, legacyconnector.v1_7_10.net.minecraft.item.ItemStack unpack, legacyconnector.v1_7_10.net.minecraft.item.ItemStack crated) {
        java.lang.reflect.Method own = org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.find(self, "addCrating", String.class, legacyconnector.v1_7_10.net.minecraft.item.ItemStack.class, legacyconnector.v1_7_10.net.minecraft.item.ItemStack.class);
        if (own != null) {
            org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.invoke(own, self, toCrate, unpack, crated);
            return;
        }
        legacyconnector.v1_7_10.net.minecraft.item.Item crate = legacyconnector.v1_7_10.cpw.mods.fml.common.registry.GameRegistry.findItem("Forestry", "crate");
        if (crate != null) {
            self.addRecipe(5, new legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack(legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidRegistry.WATER, 100),
                    new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(crate), crated, new Object[] {"###", "###", "###", '#', toCrate});
        }
        self.addRecipe(null, new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(unpack.getItem(), 9, unpack.getItemDamage()), new Object[] {"#", '#', crated});
    }
}
