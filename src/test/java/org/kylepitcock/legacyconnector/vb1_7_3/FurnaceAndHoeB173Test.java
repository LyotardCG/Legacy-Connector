package org.kylepitcock.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.vb1_7_3.net.minecraft.block.entity.FurnaceBlockEntity;
import legacyconnector.vb1_7_3.net.minecraft.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The Beta vanilla classes mods use by type: the furnace (own furnaces and views of vanilla ones), the hoe, the in-game HUD's drawing. */
class FurnaceAndHoeB173Test {
    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        VanillaB173.init();
    }

    @SuppressWarnings("unchecked")
    @Test void aModFurnaceBurnsCoalAndSmeltsEveryTwoHundredTicks() {
        legacyconnector.vb1_7_3.net.minecraft.recipe.SmeltingRecipeManager.getInstance().getRecipes().put(4, new ItemStack(1, 1, 0));
        var furnace = new FurnaceBlockEntity();
        furnace.inventory[0] = new ItemStack(4, 2, 0);
        furnace.inventory[1] = new ItemStack(263, 1, 0);
        for (int i = 0; i < 199; i++) furnace.tick();
        assertNull(furnace.inventory[2], "nothing before the 200th tick");
        assertTrue(furnace.isBurning());
        assertNull(furnace.inventory[1], "the coal is used up when it lights");
        furnace.tick();
        assertEquals(1, furnace.inventory[2].itemId);
        assertEquals(1, furnace.inventory[2].count);
        assertEquals(1, furnace.inventory[0].count);
        assertEquals(1600 - 199, furnace.burnTime);
        assertEquals(0, furnace.cookTime);
    }

    @Test void aVanillaFurnaceIsAWritableView() {
        var nativeFurnace = new net.minecraft.world.level.block.entity.FurnaceBlockEntity(BlockPos.ZERO, Blocks.FURNACE.defaultBlockState());
        nativeFurnace.items.set(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_ORE, 3)); // setItem(0) asks the level for the cook time
        var view = BlockEntityViewsB173.wrap(nativeFurnace);
        assertInstanceOf(FurnaceBlockEntity.class, view);
        var furnace = (FurnaceBlockEntity) view;
        assertSame(furnace, BlockEntityViewsB173.wrap(nativeFurnace));
        assertEquals(3, furnace.getStack(0).count);
        assertEquals(3, furnace.size());
        furnace.setStack(2, new ItemStack(266, 2, 0));
        assertEquals(net.minecraft.world.item.Items.GOLD_INGOT, nativeFurnace.getItem(2).getItem());
        assertEquals(2, nativeFurnace.getItem(2).getCount());
        assertEquals(3, nativeFurnace.getItem(0).getCount(), "untouched slots stay");
        furnace.cookTime = 50;
        furnace.markDirty();
        assertEquals(50, org.kylepitcock.legacyconnector.v1_7_10.bridge.VanillaOps.getInt(nativeFurnace,
                net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.class, "cookingProgress", -1));
        int before = nativeFurnace.getItem(0).getCount();
        furnace.tick();
        assertEquals(before, nativeFurnace.getItem(0).getCount(), "the modern furnace does the smelting, not the view");
        BlockEntityViewsB173.flush();
    }

    @Test void aModHoeIsOneToAStackWithItsMaterialsDurability() {
        var hoe = new legacyconnector.vb1_7_3.net.minecraft.item.HoeItem(3100, legacyconnector.vb1_7_3.net.minecraft.item.ToolMaterial.IRON);
        assertEquals(1, hoe.getMaxCount());
        assertEquals(legacyconnector.vb1_7_3.net.minecraft.item.ToolMaterial.IRON.getDurability(), hoe.getMaxDamage());
        assertTrue(hoe.isHandheld());
    }

    @Test void theInGameHudDrawsLikeAnyGui() {
        assertTrue(legacyconnector.vb1_7_3.net.minecraft.client.gui.DrawContext.class
                .isAssignableFrom(legacyconnector.vb1_7_3.net.minecraft.client.gui.hud.InGameHud.class));
    }
}
