package org.kylebeep.legacyconnector.v1_8_9.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.mojang.authlib.GameProfile;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.vecmath.Matrix4f;
import javax.vecmath.Point3f;
import legacyconnector.v1_12_2.net.minecraft.client.gui.spectator.SpectatorMenu;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderGlobal;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemTransformVec3f;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelBlockDefinition;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelRotation;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.Variant;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.RenderChunk;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.SetVisibility;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.VisGraph;
import legacyconnector.v1_12_2.net.minecraft.client.stream.Metadata;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketPlayerListItem;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.GameType;
import legacyconnector.v1_12_2.net.minecraftforge.client.ForgeHooksClient;
import legacyconnector.v1_12_2.org.lwjgl.opengl.PixelFormat;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Members of 1.8.9's client that 1.12.2 no longer has. */
class ClientGaps189Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aPixelFormatKeepsWhatItWasGiven() {
        PixelFormat plain = new PixelFormat();
        assertEquals("0 0 8 0 0", plain.getBitsPerPixel() + " " + plain.getAlphaBits() + " " + plain.getDepthBits() + " " + plain.getStencilBits() + " "
                + plain.getSamples());
        PixelFormat stencil = plain.withStencilBits(8).withDepthBits(24).withFloatingPoint(true);
        assertEquals(8, stencil.getStencilBits());
        assertEquals(24, stencil.getDepthBits());
        assertEquals(0, plain.getStencilBits());
        assertTrue(stencil.isFloatingPoint());
        assertFalse(stencil.withFloatingPointPacked(true).isFloatingPoint());
        assertEquals("Invalid number of stencil bits specified: -1",
                assertThrows(IllegalArgumentException.class, () -> plain.withStencilBits(-1)).getMessage());
        assertThrows(IllegalArgumentException.class, () -> plain.withCoverageSamples(4, 2));
        assertEquals(8, plain.withCoverageSamples(4, 8).getSamples());
    }

    @Test
    void aWallAcrossAChunkHidesTheSidesFromEachOther() {
        SetVisibility open = new VisGraph().computeVisibility();
        assertTrue(open.isVisible(EnumFacing.DOWN, EnumFacing.UP));
        SetVisibility halves = wall().computeVisibility();
        assertFalse(halves.isVisible(EnumFacing.DOWN, EnumFacing.UP));
        assertTrue(halves.isVisible(EnumFacing.NORTH, EnumFacing.UP));
        assertEquals(EnumSet.complementOf(EnumSet.of(EnumFacing.UP)), EnumSet.copyOf(wall().getVisibleFacings(new BlockPos(3, 2, 3))));
    }

    @Test
    void aChunksUpdateFlagTakesTheValue() {
        RenderChunk chunk = new RenderChunk(null, null, 0);
        ClientGaps189.setNeedsUpdate(chunk, true);
        assertTrue(chunk.needsUpdate());
        ClientGaps189.setNeedsUpdate(chunk, false);
        assertFalse(chunk.needsUpdate());
    }

    private static VisGraph wall() {
        VisGraph wall = new VisGraph();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) wall.setOpaqueCube(new BlockPos(x, 8, z));
        return wall;
    }

    @Test
    void theViewVectorPointsWhereTheViewerLooks() {
        var south = RenderGlobal.mcc$viewVector(0.0F, 0.0F);
        assertEquals(1.0F, south.z, 1.0E-4F);
        var west = RenderGlobal.mcc$viewVector(0.0F, 90.0F);
        assertEquals(-1.0F, west.x, 1.0E-4F);
        assertEquals(-1.0F, RenderGlobal.mcc$viewVector(90.0F, 0.0F).y, 1.0E-4F);
    }

    /** Forge took the degrees for radians. */
    @Test
    void anItemTransformsMatrixTurnsByRadians() {
        var transform = new ItemTransformVec3f(vector(0.0F, (float) Math.PI / 2, 0.0F), vector(1.0F, 2.0F, 3.0F), vector(2.0F, 2.0F, 2.0F));
        Point3f point = new Point3f(1.0F, 0.0F, 0.0F);
        ForgeHooksClient.getMatrix(transform).transform(point);
        assertEquals(1.0F, point.x, 1.0E-4F);
        assertEquals(2.0F, point.y, 1.0E-4F);
        assertEquals(1.0F, point.z, 1.0E-4F);
    }

    private static legacyconnector.v1_12_2.org.lwjgl.util.vector.Vector3f vector(float x, float y, float z) {
        return new legacyconnector.v1_12_2.org.lwjgl.util.vector.Vector3f(x, y, z);
    }

    @Test
    void aModelRotationTurnsAboutTheMiddle() {
        Matrix4f same = ForgeHooksClient.getMatrix(ModelRotation.X0_Y0), half = ForgeHooksClient.getMatrix(ModelRotation.X0_Y180);
        Point3f a = new Point3f(0.25F, 0.5F, 0.0F), b = new Point3f(a);
        same.transform(a);
        half.transform(b);
        assertTrue(a.epsilonEquals(new Point3f(0.25F, 0.5F, 0.0F), 1.0E-4F), a.toString());
        assertTrue(b.epsilonEquals(new Point3f(0.75F, 0.5F, 1.0F), 1.0E-4F), b.toString());
    }

    @Test
    void aModsGsonReadsABlockDefinition() {
        Gson gson = new GsonBuilder().registerTypeAdapter(ModelBlockDefinition.class, new ModelBlockDefinition.Deserializer())
                .registerTypeAdapter(Variant.class, new Variant.Deserializer()).create();
        ModelBlockDefinition read = gson.fromJson("{'variants':{'a=1':{'model':'mod:x','y':90},'a=2':[{'model':'mod:y'},{'model':'mod:z','weight':3}]}}",
                ModelBlockDefinition.class);
        var one = read.getVariant("a=1").getVariantList();
        assertEquals("mod:block/x", one.get(0).getModelLocation().toString());
        assertSame(ModelRotation.X0_Y90, one.get(0).getRotation());
        assertEquals(3, read.getVariant("a=2").getVariantList().get(1).getWeight());
        assertThrows(JsonParseException.class, () -> gson.fromJson("{'variants':{'a=1':{'y':90}}}", ModelBlockDefinition.class));
        assertThrows(JsonParseException.class, () -> gson.fromJson("{'variants':{'a=1':[]}}", ModelBlockDefinition.class));
    }

    @Test
    void metadataOfABroadcast() {
        Metadata m = new Metadata("death");
        assertEquals("death", m.func_152809_a());
        assertNull(m.func_152806_b());
        m.func_152807_a("a fall");
        m.func_152808_a("height", "9");
        assertEquals("a fall", m.func_152809_a());
        assertEquals("{\"height\":\"9\"}", m.func_152806_b());
        assertThrows(IllegalArgumentException.class, () -> m.func_152808_a(null, ""));
    }

    @Test
    void aSpectatorMenuWithoutAGameHasNineEmptySlots() {
        SpectatorMenu menu = new SpectatorMenu();
        assertEquals(9, menu.getItems().size());
        assertEquals(Set.of(SpectatorMenu.EMPTY_SLOT), new HashSet<>(menu.getItems()));
        assertEquals(-1, menu.getSelectedSlot());
        assertFalse(menu.getSelectedItem().isEnabled());
        assertTrue(menu.getSelectedCategory().getItems().isEmpty());
    }

    @Test
    void theTabListFollowsAPacketsEntries() {
        Map<UUID, PlayerInfo> players = new HashMap<>();
        Set<PlayerInfo> listed = new HashSet<>();
        GameProfile someone = new GameProfile(new UUID(1, 2), "someone");
        ClientPackets189.change(packet(SPacketPlayerListItem.Action.UPDATE_LATENCY, someone, 5), players, listed);
        assertTrue(players.isEmpty());
        ClientPackets189.change(packet(SPacketPlayerListItem.Action.ADD_PLAYER, someone, 40), players, listed);
        PlayerInfo info = players.get(someone.getId());
        assertEquals(40, info.getLatency());
        assertEquals(net.minecraft.world.level.GameType.CREATIVE, info.getGameMode());
        assertEquals(Set.of(info), listed);
        ClientPackets189.change(packet(SPacketPlayerListItem.Action.UPDATE_LATENCY, someone, 80), players, listed);
        assertEquals(80, info.getLatency());
        ClientPackets189.change(packet(SPacketPlayerListItem.Action.REMOVE_PLAYER, someone, 0), players, listed);
        assertTrue(players.isEmpty() && listed.isEmpty());
    }

    private static SPacketPlayerListItem packet(SPacketPlayerListItem.Action action, GameProfile profile, int ping) {
        SPacketPlayerListItem packet = new SPacketPlayerListItem(action);
        packet.getEntries().add(packet.new AddPlayerData(profile, ping, GameType.CREATIVE, null));
        return packet;
    }
}
