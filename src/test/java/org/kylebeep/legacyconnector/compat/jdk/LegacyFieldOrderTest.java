package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Shim classes list their fields in the order Forge's patched 1.12.2 and 1.7.10 classes declared them (mods take fields by position). */
class LegacyFieldOrderTest {
    private static final String P = "legacyconnector.v1_12_2.net.minecraft.";

    /** As the other 1.12.2 tests that touch modern game classes: the distribution is set before {@code FMLEnvironment} first loads. */
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static Class<?> type(String name) throws ClassNotFoundException {
        return Class.forName(P + name, false, LegacyFieldOrderTest.class.getClassLoader());
    }

    @Test
    void the1122TableIsForgesOrder() {
        assertTrue(LegacyFieldOrder.isForgeOrder("1.12.2"));
        // Forge replaced BlockColors' map with its own at index 0 (Mystcraft reads it by index)
        assertEquals("blockColorMap", LegacyFieldOrder.table("1.12.2").get("net/minecraft/client/renderer/color/BlockColors")[0]);
    }

    /** SpeedsterHeroes: {@code EntityLivingBase.class.getDeclaredFields()[49]} is {@code isJumping} on Forge 1.12.2. */
    @Test
    void entityLivingBaseField49IsIsJumping() throws Exception {
        Class<?> elb = type("entity.EntityLivingBase");
        Field[] fields = ReflectionCompat.getDeclaredFields(elb);
        assertEquals("isJumping", fields[49].getName());
        assertEquals(boolean.class, fields[49].getType());
        String[] order = LegacyFieldOrder.table("1.12.2").get("net/minecraft/entity/EntityLivingBase");
        // every table slot is filled (by the shim's field or a stand-in of the field's kind), then every field of the shim not in the table
        for (int i = 0; i < order.length; i++) {
            assertTrue(fields[i].getName().equals(order[i]) || org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodFields.isSlot(fields[i]),
                    "slot " + i + " " + order[i] + " is " + fields[i]);
        }
        for (Field f : elb.getDeclaredFields()) assertTrue(Arrays.asList(fields).contains(f), f.getName());
    }

    /** A field the shim lacks keeps its slot: a stand-in that holds its value per object, and on its class when static. */
    @Test
    void standInsHoldTheirValue() throws Exception {
        class Holder {
            int present;
        }
        var entry = LegacyFieldOrder.parse(new String[] {"absentInt:I", "present:I", "absentStatic:Ls"}, 0);
        Field[] out = LegacyFieldOrder.reorder(Holder.class, Holder.class.getDeclaredFields(), entry);
        assertTrue(org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodFields.isSlot(out[0]));
        assertEquals("present", out[1].getName());
        assertTrue(org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodFields.isSlot(out[2]));
        Holder a = new Holder();
        Holder b = new Holder();
        assertEquals(0, ReflectionCompat.getInt(out[0], a));
        ReflectionCompat.setInt(out[0], a, 7);
        assertEquals(7, ReflectionCompat.getInt(out[0], a));
        assertEquals(0, ReflectionCompat.getInt(out[0], b));
        ReflectionCompat.set(out[2], null, "kept");
        assertEquals("kept", ReflectionCompat.get(out[2], null));
    }

    /** 1.7.10's table is Forge's order too: Aether 1.7.10 sets EntityRenderer field 7, the item renderer, by index. */
    @Test
    void the1710TableIsForgesOrder() throws Exception {
        assertTrue(LegacyFieldOrder.isForgeOrder("1.7.10"));
        assertEquals("itemRenderer", LegacyFieldOrder.table("1.7.10").get("net/minecraft/client/renderer/EntityRenderer")[7]);
        // Forge put its NBT tag name first in EntityPlayer; the inventory follows the two spawn maps
        Class<?> player = Class.forName("legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer", false, LegacyFieldOrderTest.class.getClassLoader());
        Field[] fields = ReflectionCompat.getDeclaredFields(player);
        assertEquals("inventory", fields[3].getName());
        String[] order = LegacyFieldOrder.table("1.7.10").get("net/minecraft/entity/player/EntityPlayer");
        for (int i = 0; i < order.length; i++) {
            assertTrue(fields[i].getName().equals(order[i]) || org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodFields.isSlot(fields[i]),
                    "slot " + i + " " + order[i] + " is " + fields[i]);
        }
    }

    /** 1.6.4 and older mods count their own version's fields: not the logger and __OBFID 1.7 added, wherever they sit. */
    @Test
    void pre17ModsSkipTheFields17Added() {
        String[] order = LegacyFieldOrder.table("1.7.10").get("net/minecraft/client/renderer/texture/TextureMap");
        assertEquals("logger", order[1]);
        String[] old = LegacyFieldOrder.withoutAddedIn17(order);
        assertEquals("ENABLE_SKIP", old[0]);
        assertEquals("locationBlocksTexture", old[1]);
        assertTrue(Arrays.stream(old).noneMatch(n -> n.equals("logger") || n.equals("__OBFID")));
        assertEquals(order.length - 2, old.length);
    }

    /** Thermal Expansion 1.5.2 reads FurnaceRecipes field 3, Forge's metaSmeltingList, by index: Forge 1.6.4's order, not 1.7.10's. */
    @Test
    void pre17ModsGetForge164sOrder() throws Exception {
        assertTrue(LegacyFieldOrder.isForgeOrder("1.6.4"));
        Class<?> furnace = Class.forName("legacyconnector.v1_7_10.net.minecraft.item.crafting.FurnaceRecipes", false, LegacyFieldOrderTest.class.getClassLoader());
        Field[] fields = LegacyFieldOrder.declaredFieldsPre17(furnace);
        assertEquals("smeltingList", fields[1].getName());
        assertEquals("metaSmeltingList", fields[3].getName());
        // without a 1.6.4 mod on the stack, the 1.7.10 order (Forge 1.7.10 has no metaSmeltingList: the shim's extra comes last)
        assertEquals(LegacyFieldOrder.table("1.7.10").get("net/minecraft/item/crafting/FurnaceRecipes").length,
                Arrays.asList(ReflectionCompat.getDeclaredFields(furnace)).indexOf(furnace.getDeclaredField("metaSmeltingList")));
    }

    /**
     * RedPower 2 (1.2.5 and 1.4.7) takes StringTranslate.getDeclaredFields()[1] as the translation Properties. Forge 1.6.4's StringTranslate
     * has no translateTable (its field 1 is equalSignSplitter): 1.4.7 and 1.5.2 mods count their own version's fields.
     */
    @Test
    void pre16ModsGetTheirOwnVersionsOrder() throws Exception {
        assertTrue(LegacyFieldOrder.isForgeOrder("1.4.7"));
        assertTrue(LegacyFieldOrder.isForgeOrder("1.5.2"));
        Class<?> translate = Class.forName("legacyconnector.v1_7_10.net.minecraft.util.StringTranslate", false, LegacyFieldOrderTest.class.getClassLoader());
        for (String version : new String[] {"1.4.7", "1.2.5", "1.5.2"}) {
            Field[] fields = LegacyFieldOrder.declaredFieldsAs(translate, version);
            assertEquals("instance", fields[0].getName(), version);
            assertEquals("translateTable", fields[1].getName(), version);
        }
        assertEquals("equalSignSplitter", LegacyFieldOrder.declaredFieldsAs(translate, "1.6.4")[1].getName());
        // Thermal Expansion 1.5.2's FurnaceRecipes #3 (Forge's metaSmeltingList) holds in 1.5.2's own table too
        Class<?> furnace = Class.forName("legacyconnector.v1_7_10.net.minecraft.item.crafting.FurnaceRecipes", false, LegacyFieldOrderTest.class.getClassLoader());
        assertEquals("metaSmeltingList", LegacyFieldOrder.declaredFieldsAs(furnace, "1.5.2")[3].getName());
        assertEquals("metaSmeltingList", LegacyFieldOrder.declaredFieldsAs(furnace, "1.4.7")[3].getName());
    }

    /**
     * 1.2.5 mods count Forge 1.2.5's fields: 1.3 to 1.4.7 rewrote InventoryPlayer (SDK's mods read and write field 4, the cursor stack),
     * Minecraft (field 1, the static instance 1.2.5's ModLoader.getMinecraftInstance read) and EntityLiving (ThaumCraft 2 field 78,
     * jumpTicks); the shim declares those fields, so the position names a real one.
     */
    @Test
    void mods125GetForge125sOrder() throws Exception {
        assertTrue(LegacyFieldOrder.isForgeOrder("1.2.5"));
        ClassLoader cl = LegacyFieldOrderTest.class.getClassLoader();
        Class<?> inventory = Class.forName("legacyconnector.v1_7_10.net.minecraft.entity.player.InventoryPlayer", false, cl);
        assertEquals("itemStack", LegacyFieldOrder.declaredFieldsAs(inventory, "1.2.5")[4].getName());
        assertEquals("player", LegacyFieldOrder.declaredFieldsAs(inventory, "1.4.7")[4].getName());
        Class<?> minecraft = Class.forName("legacyconnector.v1_7_10.net.minecraft.client.Minecraft", false, cl);
        assertEquals("theMinecraft", LegacyFieldOrder.declaredFieldsAs(minecraft, "1.2.5")[1].getName());
        Class<?> living = Class.forName("legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase", false, cl);
        assertEquals("jumpTicks", LegacyFieldOrder.declaredFieldsAs(living, "1.2.5")[78].getName());
    }

    @Test
    void otherClassesKeepTheJvmOrder() {
        assertArrayEquals(String.class.getDeclaredFields(), ReflectionCompat.getDeclaredFields(String.class));
    }

    @Test
    void reorderPutsExtrasLast() {
        class Sample {
            int extra;
            int b;
            int a;
        }
        Field[] out = LegacyFieldOrder.reorder(Sample.class, Sample.class.getDeclaredFields(), LegacyFieldOrder.parse(new String[] {"a:I", "b:I"}, 0));
        assertEquals("a", out[0].getName());
        assertEquals("b", out[1].getName());
        assertTrue(Arrays.stream(out).skip(2).anyMatch(f -> f.getName().equals("extra")));
    }
}
