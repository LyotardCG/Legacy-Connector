package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

class KotlinMetadataRelocatorTest {
    private static final UnaryOperator<String> RELOCATE = n -> n.startsWith("net/minecraft") ? "legacyconnector/v1_12_2/" + n : n;

    @Test
    void mapsInternalNamesDescriptorsAndNestedClassIds() {
        assertEquals("legacyconnector/v1_12_2/net/minecraftforge/fml/common/network/simpleimpl/IMessage",
                KotlinMetadataRelocator.map("net/minecraftforge/fml/common/network/simpleimpl/IMessage", RELOCATE));
        assertEquals("Llegacyconnector/v1_12_2/net/minecraft/potion/Potion;", KotlinMetadataRelocator.map("Lnet/minecraft/potion/Potion;", RELOCATE));
        assertEquals("(Llegacyconnector/v1_12_2/net/minecraft/item/ItemStack;I)[Llegacyconnector/v1_12_2/net/minecraft/item/Item;",
                KotlinMetadataRelocator.map("(Lnet/minecraft/item/ItemStack;I)[Lnet/minecraft/item/Item;", RELOCATE));
        assertEquals("legacyconnector/v1_12_2/net/minecraftforge/fml/common/Mod.EventHandler",
                KotlinMetadataRelocator.map("net/minecraftforge/fml/common/Mod.EventHandler", RELOCATE));
    }

    @Test
    void leavesPlainNamesAndOtherClassesAlone() {
        assertEquals("onPreInit", KotlinMetadataRelocator.map("onPreInit", RELOCATE));
        assertEquals("kotlin/Unit", KotlinMetadataRelocator.map("kotlin/Unit", RELOCATE));
        assertEquals("some text / with spaces", KotlinMetadataRelocator.map("some text / with spaces", RELOCATE));
    }
}
