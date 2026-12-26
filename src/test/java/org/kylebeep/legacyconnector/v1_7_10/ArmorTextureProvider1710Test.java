package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import legacyconnector.v1_6_4.net.minecraftforge.common.IArmorTextureProvider;
import org.junit.jupiter.api.Test;

/** Forge up to 1.5.2: armor names its texture through {@code IArmorTextureProvider}; {@code Item.getArmorTexture}, which the armor layer asks, answers with it. */
class ArmorTextureProvider1710Test {
    @Test
    void theProviderNamesTheTexture() {
        IArmorTextureProvider provider = stack -> "/mod/armor_1.png";
        assertEquals("/mod/armor_1.png", IArmorTextureProvider.mcc$textureOf(provider, null));
        // Forge 3.x (1.2.5) had the interface in another package
        legacyconnector.v1_6_4.net.minecraft.src.forge.IArmorTextureProvider old = stack -> "/old/armor.png";
        assertEquals("/old/armor.png", IArmorTextureProvider.mcc$textureOf(old, null));
    }

    @Test
    void noNameKeepsTheMaterialsTexture() {
        IArmorTextureProvider empty = stack -> "", none = stack -> null;
        assertNull(IArmorTextureProvider.mcc$textureOf(empty, null));
        assertNull(IArmorTextureProvider.mcc$textureOf(none, null));
        assertNull(IArmorTextureProvider.mcc$textureOf(new Object(), null));
    }
}
