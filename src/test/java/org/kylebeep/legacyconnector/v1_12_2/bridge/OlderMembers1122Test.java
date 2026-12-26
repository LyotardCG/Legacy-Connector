package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import java.net.InetAddress;
import java.util.UUID;
import javax.vecmath.Quat4f;
import javax.vecmath.Vector3f;
import legacyconnector.v1_12_2.net.minecraft.client.network.LanServerDetector;
import legacyconnector.v1_12_2.net.minecraft.entity.player.PlayerCapabilities;
import legacyconnector.v1_12_2.net.minecraft.network.EnumConnectionState;
import legacyconnector.v1_12_2.net.minecraft.network.EnumPacketDirection;
import legacyconnector.v1_12_2.net.minecraft.network.NettyPacketDecoder;
import legacyconnector.v1_12_2.net.minecraft.network.NettyPacketEncoder;
import legacyconnector.v1_12_2.net.minecraft.network.NetworkManager;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.login.client.CPacketLoginStart;
import legacyconnector.v1_12_2.net.minecraft.util.Mirror;
import legacyconnector.v1_12_2.net.minecraft.util.Rotation;
import legacyconnector.v1_12_2.net.minecraft.world.GameType;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.template.PlacementSettings;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.TRSRTransformation;
import legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerOpenContainerEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.ContainerKeeper;

/** Members that 1.9.4 to 1.11.2 mods use and the 1.12.2 shim did not have. */
class OlderMembers1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void placementSettingsInOneCall() {
        var settings = new PlacementSettings(Mirror.LEFT_RIGHT, Rotation.CLOCKWISE_90, true, null, null);
        assertSame(Mirror.LEFT_RIGHT, settings.getMirror());
        assertSame(Rotation.CLOCKWISE_90, settings.getRotation());
        assertTrue(settings.getIgnoreEntities());
        assertEquals(1.0F, settings.getIntegrity());
    }

    @Test
    void transformationsAreBlended() {
        assertEquals(new Vector3f(1.0F, 2.0F, 3.0F), TRSRTransformation.lerp(new Vector3f(), new Vector3f(2.0F, 4.0F, 6.0F), 0.5F));
        var from = new TRSRTransformation(new Vector3f(), new Quat4f(0, 0, 0, 1), new Vector3f(1, 1, 1), new Quat4f(0, 0, 0, 1));
        var to = new TRSRTransformation(new Vector3f(4, 0, 0), new Quat4f(0, 0, 0, 1), new Vector3f(3, 3, 3), new Quat4f(0, 0, 0, 1));
        var half = from.slerp(to, 0.5F);
        assertEquals(2.0F, half.getTranslation().x, 1.0E-4F);
        assertEquals(2.0F, half.getScale().y, 1.0E-4F);
    }

    @Test
    void gameModesSetTheCapabilities() {
        var c = new PlayerCapabilities();
        GameType.CREATIVE.configurePlayerCapabilities(c);
        assertEquals("fly creative safe edit", flags(c));
        PlayerCapabilities.mcc$set$isFlying(c, true);
        GameType.CREATIVE.configurePlayerCapabilities(c);
        assertEquals("flying fly creative safe edit", flags(c), "a flying player stays in the air");
        GameType.ADVENTURE.configurePlayerCapabilities(c);
        assertEquals("", flags(c));
        GameType.SPECTATOR.configurePlayerCapabilities(c);
        assertEquals("flying fly safe", flags(c));
    }

    private static String flags(PlayerCapabilities c) {
        return ((PlayerCapabilities.mcc$get$isFlying(c) ? "flying " : "") + (PlayerCapabilities.mcc$get$allowFlying(c) ? "fly " : "")
                + (PlayerCapabilities.mcc$get$isCreativeMode(c) ? "creative " : "") + (PlayerCapabilities.mcc$get$disableDamage(c) ? "safe " : "")
                + (PlayerCapabilities.mcc$get$allowEdit(c) ? "edit" : "")).trim();
    }

    @Test
    void lanWorldsAreListedOnce() throws Exception {
        var list = new LanServerDetector.LanServerList();
        InetAddress from = InetAddress.getByAddress(new byte[] {10, 0, 0, 7});
        list.addServer("[MOTD]A world[/MOTD][AD]50123[/AD]", from);
        assertTrue(list.getWasUpdated());
        assertEquals("A world", list.getLanServers().get(0).getServerMotd());
        assertEquals("10.0.0.7:50123", list.getLanServers().get(0).getServerIpPort());
        list.setWasNotUpdated();
        list.addServer("[MOTD]A world[/MOTD][AD]50123[/AD]", from);
        assertFalse(list.getWasUpdated());
        assertEquals(1, list.getLanServers().size());
    }

    @Test
    void theContainerEventDecides() {
        var keeper = new ContainerKeeper();
        legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(keeper);
        try {
            assertTrue(OpenContainers1122.ask(new PlayerOpenContainerEvent(null, true), true));
            assertFalse(OpenContainers1122.ask(new PlayerOpenContainerEvent(null, false), false));
            keeper.answer = Event.Result.ALLOW;
            assertTrue(OpenContainers1122.ask(new PlayerOpenContainerEvent(null, false), false));
            keeper.answer = Event.Result.DENY;
            assertFalse(OpenContainers1122.ask(new PlayerOpenContainerEvent(null, true), true));
        } finally {
            legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(keeper);
        }
    }

    @Test
    void theLoginStartIsTheName() throws Exception {
        var buffer = new PacketBuffer(Unpooled.buffer());
        new CPacketLoginStart(new GameProfile(new UUID(1, 2), "Player1")).writePacketData(buffer);
        assertEquals(8, buffer.readableBytes(), "length and seven letters");
        var read = new CPacketLoginStart();
        read.readPacketData(buffer);
        assertEquals("Player1", read.getProfile().getName());
    }

    @Test
    void thePipelineHandlersKeepTheOldErrors() {
        var channel = new EmbeddedChannel(new NettyPacketDecoder(EnumPacketDirection.CLIENTBOUND));
        channel.attr(NetworkManager.PROTOCOL_ATTRIBUTE_KEY).set(EnumConnectionState.LOGIN);
        var bad = assertThrows(io.netty.handler.codec.DecoderException.class, () -> channel.writeInbound(Unpooled.wrappedBuffer(new byte[] {5})));
        assertEquals("Bad packet id 5", bad.getCause().getMessage());
        var out = new EmbeddedChannel(new NettyPacketEncoder(EnumPacketDirection.SERVERBOUND));
        var unknown = assertThrows(io.netty.handler.codec.EncoderException.class,
                () -> out.writeOutbound(new CPacketLoginStart(new GameProfile(new UUID(1, 2), "Player1"))));
        assertTrue(unknown.getCause().getMessage().startsWith("ConnectionProtocol unknown: "));
        out.attr(NetworkManager.PROTOCOL_ATTRIBUTE_KEY).set(EnumConnectionState.LOGIN);
        out.writeOutbound(new CPacketLoginStart(new GameProfile(new UUID(1, 2), "Player1")));
        io.netty.buffer.ByteBuf bytes = out.readOutbound();
        assertTrue(bytes.readableBytes() > 8, "an id, then the name");
        bytes.release();
    }

    private static java.util.List<legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.Variant> variants(String json, String name) {
        return legacyconnector.v1_12_2.net.minecraftforge.client.model.BlockStateLoader.load(new java.io.StringReader(json), new com.google.gson.Gson()).getVariant(name).getVariantList();
    }

    @Test
    void forgeBlockStatesAreRead() {
        String json = """
                {"forge_marker": 1, "defaults": {"model": "mod:machine", "textures": {"all": "#side", "side": "mod:blocks/side"}},
                 "variants": {"lit": {"true": {"model": "mod:lit"}, "false": {}}, "facing": {"north": {"y": 90}},
                  "facing=north,lit=true": [{"weight": 3}, {}], "part": {"submodel": "mod:pipe", "y": 180, "model": "mod:own"}}}""";
        var off = variants(json, "facing=north,lit=false");
        assertEquals(1, off.size());
        assertEquals("mod:block/machine", off.get(0).getModelLocation().toString());
        assertSame(legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelRotation.X0_Y90, off.get(0).getState());
        assertEquals("TexturedVariant: all = mod:blocks/side side = mod:blocks/side", off.get(0).toString());
        var on = variants(json, "facing=north,lit=true");
        assertEquals(2, on.size());
        assertEquals(3, on.get(0).getWeight());
        assertEquals("mod:block/lit", on.get(1).getModelLocation().toString());
        // what stands beside a simple submodel belongs to the part
        assertEquals("mod:block/machine", variants(json, "part").get(0).getModelLocation().toString());
        assertThrows(com.google.gson.JsonSyntaxException.class, () -> variants("{\"forge_marker\": 1}", "normal"));
    }
}
