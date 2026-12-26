package legacyconnector.v1_6_4.net.minecraftforge.common;

import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/**
 * Forge's {@code IArmorTextureProvider} up to 1.5.2 (6.x and 7.x; 3.x had it in {@code forge}): an armor item names the class path file worn armor
 * is drawn with. {@code Item.getArmorTexture} took its place; its default answers with this interface, as Forge 7.8's did.
 */
public interface IArmorTextureProvider {
    String getArmorTextureFile(ItemStack stack);

    /** The texture {@code item} names for {@code stack}; null when it is no provider or names none (an empty name: the armor material's texture). */
    static String mcc$textureOf(Object item, ItemStack stack) {
        String own = item instanceof IArmorTextureProvider provider ? provider.getArmorTextureFile(stack) : null;
        return own == null || own.isEmpty() ? null : own;
    }
}
