package org.kylepitcock.legacyconnector.core.crossversion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A 1.12.2 add-on reading the material a 1.7.10 mod made ({@code BotaniaAPI.manasteelToolMaterial}, an EnumHelper constant of 1.7.10's
 * Item.ToolMaterial) gets it in 1.12.2's class: vanilla constants by name (EMERALD is 1.12's DIAMOND), a mod's constant with its stats,
 * made once, and converted back to the original. Same for armor materials (whose damage reduction 1.12 orders feet first), rarities and
 * any enum that is the same legacy class in both versions.
 */
class CrossMaterialsTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static <T> T to(Object value, Class<T> type) {
        assertTrue(CrossVersion.convertible(value.getClass(), type), value.getClass().getName() + " -> " + type.getName());
        return type.cast(CrossVersion.convert(value, type));
    }

    @Test
    void vanillaToolMaterialsMapByName() {
        assertSame(legacyconnector.v1_12_2.net.minecraft.item.Item.ToolMaterial.IRON,
                to(legacyconnector.v1_7_10.net.minecraft.item.Item.ToolMaterial.IRON, legacyconnector.v1_12_2.net.minecraft.item.Item.ToolMaterial.class));
        assertSame(legacyconnector.v1_12_2.net.minecraft.item.Item.ToolMaterial.DIAMOND,
                to(legacyconnector.v1_7_10.net.minecraft.item.Item.ToolMaterial.EMERALD, legacyconnector.v1_12_2.net.minecraft.item.Item.ToolMaterial.class));
        assertSame(legacyconnector.v1_7_10.net.minecraft.item.Item.ToolMaterial.EMERALD,
                to(legacyconnector.v1_12_2.net.minecraft.item.Item.ToolMaterial.DIAMOND, legacyconnector.v1_7_10.net.minecraft.item.Item.ToolMaterial.class));
    }

    @Test
    void aModsToolMaterialKeepsItsStatsAndRoundTrips() {
        var manasteel = legacyconnector.v1_7_10.net.minecraftforge.common.util.EnumHelper.addToolMaterial("LCTEST_MANASTEEL", 3, 300, 6.2F, 2F, 20);
        var in1122 = to(manasteel, legacyconnector.v1_12_2.net.minecraft.item.Item.ToolMaterial.class);
        assertEquals("LCTEST_MANASTEEL", in1122.name());
        assertEquals(3, in1122.getHarvestLevel());
        assertEquals(300, in1122.getMaxUses());
        assertEquals(6.2F, in1122.getEfficiency());
        assertEquals(2F, in1122.getAttackDamage());
        assertEquals(20, in1122.getEnchantability());
        assertSame(in1122, to(manasteel, legacyconnector.v1_12_2.net.minecraft.item.Item.ToolMaterial.class), "made once");
        assertSame(manasteel, to(in1122, legacyconnector.v1_7_10.net.minecraft.item.Item.ToolMaterial.class), "back to the original");
    }

    @Test
    void aModsArmorMaterialKeepsItsReductionPerPiece() {
        var armor = legacyconnector.v1_7_10.net.minecraftforge.common.util.EnumHelper.addArmorMaterial("LCTEST_MANAWEAVE", 16, new int[] {2, 6, 5, 1}, 18);
        var in1122 = to(armor, legacyconnector.v1_12_2.net.minecraft.item.ItemArmor.ArmorMaterial.class);
        var slot = legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.class;
        assertEquals(2, in1122.getDamageReductionAmount(legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.HEAD));
        assertEquals(6, in1122.getDamageReductionAmount(legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.CHEST));
        assertEquals(5, in1122.getDamageReductionAmount(legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.LEGS));
        assertEquals(1, in1122.getDamageReductionAmount(legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.FEET));
        // the same durability per piece as in 1.7.10 (11/16/15/13 x factor, helmet first)
        assertEquals(armor.getDurability(0), in1122.getDurability(legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.HEAD));
        assertEquals(armor.getDurability(3), in1122.getDurability(legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.FEET));
        assertEquals(18, in1122.getEnchantability());
        assertNotNull(slot);
        assertSame(armor, to(in1122, legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.ArmorMaterial.class));
    }

    @Test
    void raritiesMapByNameAndAModsRarityKeepsItsColour() {
        assertSame(legacyconnector.v1_12_2.net.minecraft.item.EnumRarity.RARE,
                to(legacyconnector.v1_7_10.net.minecraft.item.EnumRarity.rare, legacyconnector.v1_12_2.net.minecraft.item.EnumRarity.class));
        var relic = legacyconnector.v1_7_10.net.minecraftforge.common.util.EnumHelper.addRarity("LCTEST_RELIC",
                legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting.GOLD, "Relic");
        var in1122 = to(relic, legacyconnector.v1_12_2.net.minecraft.item.EnumRarity.class);
        assertEquals("LCTEST_RELIC", in1122.name());
        assertSame(legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting.GOLD, in1122.color);
        assertEquals("Relic", in1122.rarityName);
    }

    @Test
    void anEnumThatIsTheSameClassInBothVersionsConvertsByName() {
        assertSame(legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureType.WATER_CREATURE,
                to(legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureType.waterCreature, legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureType.class));
        assertSame(legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureType.monster,
                to(legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureType.MONSTER, legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureType.class));
    }
}
