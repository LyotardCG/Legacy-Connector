package legacyconnector.v1_6_4.facade.forestry.api.apiculture;

import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods;

/**
 * Facade of the bridged Forestry API's {@code IBeeHousing} for 1.4.7 to 1.6.4 mods: the housing held its bees itself, the 1.7.10 one has an
 * inventory for them. A housing of a mod of those versions declares the old methods and is asked directly. See {@code Hierarchy.facadeOf}.
 * Never instantiated.
 */
public final class IBeeHousing {
    private IBeeHousing() {}

    public static ItemStack getQueen(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeHousing self) {
        java.lang.reflect.Method own = OwnLegacyMethods.find(self, "getQueen");
        return own != null ? (ItemStack) OwnLegacyMethods.invoke(own, self) : self.getBeeInventory().getQueen();
    }

    public static ItemStack getDrone(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeHousing self) {
        java.lang.reflect.Method own = OwnLegacyMethods.find(self, "getDrone");
        return own != null ? (ItemStack) OwnLegacyMethods.invoke(own, self) : self.getBeeInventory().getDrone();
    }

    public static void setQueen(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeHousing self, ItemStack stack) {
        java.lang.reflect.Method own = OwnLegacyMethods.find(self, "setQueen", ItemStack.class);
        if (own != null) OwnLegacyMethods.invoke(own, self, stack);
        else self.getBeeInventory().setQueen(stack);
    }

    public static void setDrone(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeHousing self, ItemStack stack) {
        java.lang.reflect.Method own = OwnLegacyMethods.find(self, "setDrone", ItemStack.class);
        if (own != null) OwnLegacyMethods.invoke(own, self, stack);
        else self.getBeeInventory().setDrone(stack);
    }

    /** Whether princess and drone may mate here: true for each of Forestry's own housings (bee house, apiary, alveary). */
    public static boolean canBreed(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeHousing self) {
        java.lang.reflect.Method own = OwnLegacyMethods.find(self, "canBreed");
        return own == null || (Boolean) OwnLegacyMethods.invoke(own, self);
    }
}
