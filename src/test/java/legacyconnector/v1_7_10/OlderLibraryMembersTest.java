package legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import legacyconnector.v1_7_10.codechicken.lib.inventory.InventoryUtils;
import legacyconnector.v1_7_10.codechicken.lib.raytracer.RayTracer;
import legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState;
import legacyconnector.v1_7_10.codechicken.nei.ItemRange;
import legacyconnector.v1_7_10.codechicken.nei.MultiItemRange;
import legacyconnector.v1_7_10.codechicken.nei.api.TaggedInventoryArea;
import legacyconnector.v1_7_10.forestry.api.core.ItemInterface;
import legacyconnector.v1_7_10.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Container;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.IInventory;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagList;
import legacyconnector.v1_7_10.net.minecraft.util.MovingObjectPosition;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.Test;

/**
 * Members of older library versions that 1.4.7-1.7.10 mods call on the shim's stand-ins (offline probe 2026-12-19: they were synthesized
 * placeholders). Each keeps the exact signature the mods link against and is a public static member with a body.
 */
class OlderLibraryMembersTest {
    private static Method staticMethod(Class<?> owner, String name, Class<?> ret, Class<?>... params) throws NoSuchMethodException {
        Method m = owner.getMethod(name, params);
        assertEquals(ret, m.getReturnType(), owner.getSimpleName() + "." + name + " return type");
        assertTrue(Modifier.isStatic(m.getModifiers()) && Modifier.isPublic(m.getModifiers()), owner.getSimpleName() + "." + name + " public static");
        return m;
    }

    @Test
    void forestryItemInterfaceOfTheOlderApi() throws Exception {
        // Forestry 2/3: Logistics Pipes, Thermal Expansion 2-3, DartCraft, ... ask for Forestry items by name
        staticMethod(ItemInterface.class, "getItem", ItemStack.class, String.class);
    }

    @Test
    void codeChickenLibMembers() throws Exception {
        staticMethod(RayTracer.class, "retraceBlock", MovingObjectPosition.class, World.class, EntityPlayer.class, int.class, int.class, int.class);
        staticMethod(InventoryUtils.class, "consumeItem", void.class, IInventory.class, int.class);
        staticMethod(InventoryUtils.class, "getStackInSlotOnClosing", ItemStack.class, IInventory.class, int.class);
        staticMethod(InventoryUtils.class, "readItemStacksFromTag", void.class, ItemStack[].class, NBTTagList.class);
        staticMethod(CCRenderState.class, "useNormals", void.class, boolean.class);
        staticMethod(CCRenderState.class, "useModelColours", void.class, boolean.class);
    }

    @Test
    void neiTextRangesOfTheOlderApi() throws Exception {
        MultiItemRange items = new MultiItemRange("[256-400],[2256-2267]");
        assertEquals(2, items.mcc$ranges().size());
        assertEquals(256, items.mcc$ranges().get(0).firstID);
        assertEquals(400, items.mcc$ranges().get(0).lastID);
        assertEquals(2267, items.mcc$ranges().get(1).lastID);
        ItemRange spawner = new MultiItemRange("[52]").mcc$ranges().get(0);
        assertTrue(spawner.isItemInRange(52, 3) && !spawner.isItemInRange(53, 0));
        ItemRange damaged = new MultiItemRange("[35:2-4]").mcc$ranges().get(0);
        assertTrue(damaged.isItemInRange(35, 3) && !damaged.isItemInRange(35, 5));
        assertThrows(IllegalArgumentException.class, () -> new MultiItemRange("[a-b]"));
        // NEI's item scan calls the overridable hook with (id, damage, tag)
        MultiItemRange.class.getMethod("addItemIfInRange", int.class, int.class, NBTTagCompound.class);
        TaggedInventoryArea.class.getConstructor(String.class, int.class, int.class, Container.class);
        TaggedInventoryArea.class.getConstructor(InventoryPlayer.class);
    }

    @Test
    void ccRenderStateSwitchesSetTheirFlags() {
        boolean normals = CCRenderState.useNormals, colour = CCRenderState.useColour;
        try {
            CCRenderState.useNormals(true);
            assertTrue(CCRenderState.useNormals);
            CCRenderState.useNormals(false);
            assertFalse(CCRenderState.useNormals);
            CCRenderState.useModelColours(false);
            assertFalse(CCRenderState.useColour);
            CCRenderState.useModelColours(true);
            assertTrue(CCRenderState.useColour);
        } finally {
            CCRenderState.useNormals = normals;
            CCRenderState.useColour = colour;
        }
    }
}
