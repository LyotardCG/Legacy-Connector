package legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.block.BlockDoublePlant;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecartHopper;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Mods cast to what a class of 1.12.2 extends or implements. */
class OldParents1122Test {
    @BeforeAll static void boot() {
        GameForTests.boot();
    }

    private static void is(String type, String... parents) throws ClassNotFoundException {
        var loader = OldParents1122Test.class.getClassLoader();
        for (String parent : parents) {
            assertTrue(Class.forName("legacyconnector.v1_12_2." + parent, false, loader).isAssignableFrom(Class.forName("legacyconnector.v1_12_2." + type, false, loader)),
                    type + " is a " + parent);
        }
    }

    @Test void theGamesClassesKeepTheirParents() throws ClassNotFoundException {
        String saved = "net.minecraftforge.common.capabilities.ICapabilitySerializable";
        is("net.minecraft.entity.Entity", saved);
        is("net.minecraft.item.ItemStack", saved);
        is("net.minecraft.tileentity.TileEntity", saved);
        String shearable = "net.minecraftforge.common.IShearable", named = "net.minecraft.world.IWorldNameable";
        is("net.minecraft.block.BlockVine", shearable);
        is("net.minecraft.block.BlockWeb", shearable);
        is("net.minecraft.block.BlockDoublePlant", shearable);
        is("net.minecraft.entity.monster.EntitySnowman", shearable);
        is("net.minecraft.entity.passive.EntityLlama", "net.minecraft.entity.IRangedAttackMob");
        is("net.minecraft.entity.item.EntityMinecart", named);
        is("net.minecraft.entity.item.EntityMinecartContainer", "net.minecraft.world.ILockableContainer", "net.minecraft.world.storage.loot.ILootContainer");
        is("net.minecraft.entity.item.EntityMinecartHopper", "net.minecraft.tileentity.IHopper");
        is("net.minecraft.tileentity.TileEntityBanner", named);
        is("net.minecraft.tileentity.TileEntityLockableLoot", "net.minecraft.world.storage.loot.ILootContainer");
        is("net.minecraft.tileentity.TileEntityEnchantmentTable", "net.minecraft.world.IInteractionObject");
        is("net.minecraft.world.IInteractionObject", named);
        is("net.minecraft.village.VillageCollection", "net.minecraft.world.storage.WorldSavedData");
        is("net.minecraftforge.fml.common.ICrashCallable", "net.minecraft.crash.ICrashReportDetail");
    }

    /** Only getBlockState is asked. */
    private static IBlockAccess holding(IBlockState state) {
        return (IBlockAccess) java.lang.reflect.Proxy.newProxyInstance(IBlockAccess.class.getClassLoader(), new Class<?>[] {IBlockAccess.class},
                (p, method, args) -> method.getName().equals("getBlockState") ? state : null);
    }

    @Test void shearsTakeTwoGrassesFromTheLowerHalfOfATallFern() {
        BlockDoublePlant plant = Blocks.DOUBLE_PLANT;
        var lower = plant.getDefaultState().withProperty(BlockDoublePlant.HALF, BlockDoublePlant.EnumBlockHalf.LOWER);
        var fern = holding(lower.withProperty(BlockDoublePlant.VARIANT, BlockDoublePlant.EnumPlantType.FERN));
        assertTrue(plant.isShearable(ItemStack.EMPTY, fern, BlockPos.ORIGIN));
        var sheared = plant.onSheared(ItemStack.EMPTY, fern, BlockPos.ORIGIN, 0);
        assertEquals(1, sheared.size());
        assertSame(Item.getItemFromBlock(Blocks.TALLGRASS), sheared.get(0).getItem());
        assertEquals(2, sheared.get(0).getCount());
        assertEquals(2, sheared.get(0).getMetadata());
        assertFalse(plant.isShearable(ItemStack.EMPTY, holding(lower.withProperty(BlockDoublePlant.VARIANT, BlockDoublePlant.EnumPlantType.ROSE)), BlockPos.ORIGIN));
        assertFalse(plant.isShearable(ItemStack.EMPTY, holding(plant.getDefaultState().withProperty(BlockDoublePlant.VARIANT, BlockDoublePlant.EnumPlantType.FERN)
                .withProperty(BlockDoublePlant.HALF, BlockDoublePlant.EnumBlockHalf.UPPER)), BlockPos.ORIGIN));
    }

    @Test void aHopperCartsBlockedMeansThatItWorks() {
        var cart = new EntityMinecartHopper((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        assertTrue(cart.getBlocked(), "a new cart collects");
        cart.setBlocked(false);
        assertFalse(cart.getBlocked());
        assertEquals("minecraft:hopper", cart.getGuiID());
        assertFalse(cart.isLocked());
    }
}
