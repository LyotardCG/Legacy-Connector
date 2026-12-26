package org.kylebeep.legacyconnector.v1_6_4;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.reflect.Modifier;
import legacyconnector.v1_7_10.net.minecraft.client.gui.ChatLine;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiButtonMerchant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Client members only 1.2.5 to 1.6.4 had: they exist under the names and shapes the loader emits, and the ones that need no game behave. */
class OldClientMembersTest {
    private static final String S = "legacyconnector.v1_7_10.", F = "legacyconnector.v1_6_4.facade.", O = "legacyconnector.v1_6_4.";
    private static final String M = S + "net.minecraft.";

    /** class, member, parameter classes (comma separated); members of facades are static and take the object first. */
    private static final String[][] MEMBERS = {
        {F + "net.minecraft.client.Minecraft", "usePortal", M + "client.Minecraft,int," + M + "world.Teleporter"},
        {F + "net.minecraft.entity.EntityLivingBase", "getEntitySenses", M + "entity.EntityLivingBase"},
        {F + "net.minecraft.client.entity.EntityPlayerSP", "setIsInWebField", M + "client.entity.EntityPlayerSP,boolean"},
        {F + "net.minecraft.client.gui.ChatLine", "mcc$get$mcc125$age", M + "client.gui.ChatLine"},
        {F + "net.minecraft.client.gui.ChatLine", "mcc$set$mcc125$age", M + "client.gui.ChatLine,int"},
        {F + "net.minecraft.client.gui.GuiFlatPresets", "addPresetNoFeatures",
                "java.lang.String,int," + M + "world.biome.BiomeGenBase,[L" + M + "world.gen.FlatLayerInfo;"},
        {F + "net.minecraft.client.gui.GuiSelectWorld", "getDeleteWorldScreen", M + "client.gui.GuiScreen,java.lang.String,int"},
        {F + "net.minecraft.client.renderer.texture.TextureManager", "updateDynamicTexture",
                M + "client.renderer.texture.TextureManager," + O + "net.minecraft.client.renderer.texturefx.TextureFX,int"},
        {F + "net.minecraft.util.ScreenShotHelper", "saveScreenshot", "java.io.File,int,int"},
        {F + "net.minecraftforge.client.MinecraftForgeClient", "registerRenderContextHandler",
                "java.lang.String,int," + O + "net.minecraftforge.client.IRenderContextHandler"},
        {F + "net.minecraftforge.client.ForgeHooksClient", "renderEquippedItem", S + "net.minecraftforge.client.IItemRenderer," + M + "client.renderer.RenderBlocks,"
                + M + "entity.EntityLivingBase," + M + "item.ItemStack"},
        {O + "net.minecraft.src.ModLoader", "serverSendPacket", M + "network.NetHandlerPlayServer," + M + "network.Packet"},
        {S + "net.minecraftforge.client.ForgeHooksClient", "onDrawBlockHighlight", M + "client.renderer.RenderGlobal," + M + "entity.player.EntityPlayer,"
                + M + "util.MovingObjectPosition,int," + M + "item.ItemStack,float"},
        {M + "client.gui.GuiButtonMerchant", "<init>", "int,int,int,boolean"},
        {M + "client.gui.GuiScreenOnlineServers", "<init>", M + "client.gui.GuiScreen"},
        {M + "client.gui.inventory.ContainerCreative", "<init>", M + "entity.player.EntityPlayer"},
        {M + "client.gui.inventory.GuiDispenser", "<init>", M + "entity.player.InventoryPlayer," + M + "tileentity.TileEntityDispenser"},
        {M + "client.gui.inventory.GuiFurnace", "<init>", M + "entity.player.InventoryPlayer," + M + "tileentity.TileEntityFurnace"},
        {M + "client.multiplayer.PlayerControllerMP", "sameToolAndBlock", "int,int,int"},
        {M + "client.multiplayer.WorldClient", "mcc125$removeEntities", ""},
        {M + "client.particle.EntityFireworkStarterFX", "<init>", M + "world.World,double,double,double,double,double,double," + M + "client.particle.EffectRenderer,"
                + M + "nbt.NBTTagCompound"},
        {M + "client.renderer.entity.RenderDragon", "mcc$get$mcc125$dragon", ""},
        {M + "client.renderer.entity.RenderDragon", "mcc$set$mcc125$dragon", M + "entity.boss.EntityDragon"},
        {S + "org.lwjgl.opengl.GL11", "glColorPointer", "int,int,java.nio.DoubleBuffer"},
        {S + "org.lwjgl.opengl.GL11", "glNormalPointer", "int,java.nio.ByteBuffer"},
        {S + "org.lwjgl.opengl.GL11", "glTexCoordPointer", "int,int,java.nio.ShortBuffer"},
        {S + "org.lwjgl.opengl.GL11", "glVertexPointer", "int,int,java.nio.DoubleBuffer"},
    };

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static Class<?> cls(String name) throws ClassNotFoundException {
        return switch (name) {
            case "int" -> int.class;
            case "float" -> float.class;
            case "double" -> double.class;
            case "boolean" -> boolean.class;
            default -> Class.forName(name, false, OldClientMembersTest.class.getClassLoader());
        };
    }

    @Test
    void everyMemberExistsWithTheShapeTheLoaderEmits() throws Exception {
        for (String[] row : MEMBERS) {
            Class<?> owner = cls(row[0]);
            String[] names = row[2].isEmpty() ? new String[0] : row[2].split(",");
            Class<?>[] params = new Class<?>[names.length];
            for (int i = 0; i < names.length; i++) params[i] = cls(names[i]);
            if (row[1].equals("<init>")) {
                assertNotNull(owner.getConstructor(params), row[0]);
                continue;
            }
            var method = owner.getMethod(row[1], params);
            if (row[0].startsWith(F)) assertEquals(true, Modifier.isStatic(method.getModifiers()), row[0] + "." + row[1]);
        }
    }

    @Test
    void aChatLineStartsAtAgeZeroAndKeepsWhatIsSet() {
        ChatLine line = new ChatLine("hello");
        assertEquals("hello", line.getChatComponent().getUnformattedText());
        assertEquals(0, legacyconnector.v1_6_4.facade.net.minecraft.client.gui.ChatLine.mcc$get$mcc125$age(line));
        legacyconnector.v1_6_4.facade.net.minecraft.client.gui.ChatLine.mcc$set$mcc125$age(line, 200);
        assertEquals(200, legacyconnector.v1_6_4.facade.net.minecraft.client.gui.ChatLine.mcc$get$mcc125$age(line));
    }

    @Test
    void theBlendRangesAreEachVersionsOwn() {
        assertArrayEquals(new int[] {20, 15, 10, 5}, legacyconnector.v1_6_4.net.minecraftforge.common.ForgeDummyContainer.blendRanges);
        int[] newer = legacyconnector.v1_7_10.net.minecraftforge.common.ForgeModContainer.blendRanges;
        assertEquals(17, newer.length);
        assertEquals(34, newer[16]);
    }

    @Test
    void theMerchantButtonHasItsOwnSize() {
        GuiButtonMerchant button = new GuiButtonMerchant(7, 30, 40, true);
        assertEquals(7, button.id);
        assertEquals(12, button.width);
        assertEquals(19, button.height);
    }

    @Test
    void thingsThatAreNotThereAreNoError() {
        assertDoesNotThrow(() -> legacyconnector.v1_6_4.net.minecraft.src.ModLoader.serverSendPacket(null, null));
        assertFalse(new legacyconnector.v1_7_10.net.minecraft.entity.ai.EntitySenses((legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase) null).canSee(null));
    }
}
