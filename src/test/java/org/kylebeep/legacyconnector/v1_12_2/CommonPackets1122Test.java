package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import legacyconnector.v1_12_2.net.minecraft.network.NettyEncryptingDecoder;
import legacyconnector.v1_12_2.net.minecraft.network.NettyEncryptingEncoder;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.login.server.SPacketLoginSuccess;
import legacyconnector.v1_12_2.net.minecraft.network.play.client.CPacketAnimation;
import legacyconnector.v1_12_2.net.minecraft.network.play.client.CPacketConfirmTransaction;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketDestroyEntities;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketOpenWindow;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketSetExperience;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketTeams;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketUpdateScore;
import legacyconnector.v1_12_2.net.minecraft.scoreboard.ScorePlayerTeam;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundResetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataSerializers;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketEntityMetadata;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Packets 1.12.2 mods build themselves: their own bytes read back, and the modern packet they become. */
class CommonPackets1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static <T extends Packet<?>> T copy(Packet<?> from, T to) throws Exception {
        PacketBuffer buf = new PacketBuffer(Unpooled.buffer());
        from.writePacketData(buf);
        to.readPacketData(buf);
        assertEquals(0, buf.readableBytes(), "everything written is read");
        return to;
    }

    private static ScorePlayerTeam team() {
        PlayerTeam team = new PlayerTeam(new Scoreboard(), "red");
        team.getPlayers().add("Alex");
        ScorePlayerTeam legacy = new ScorePlayerTeam(team);
        legacy.setDisplayName("Red team");
        legacy.setPrefix("[R] ");
        return legacy;
    }

    @Test
    void aTeamKeepsItsSettingsAndPlayers() throws Exception {
        SPacketTeams read = copy(new SPacketTeams(team(), 0), new SPacketTeams());
        assertEquals("red", read.getName());
        assertEquals("Red team", read.getDisplayName());
        assertEquals("[R] ", read.getPrefix());
        assertEquals(List.of("Alex"), List.copyOf(read.getPlayers()));
        var modern = assertInstanceOf(ClientboundSetPlayerTeamPacket.class, read.mcc$modern());
        assertEquals("red", modern.getName());
        assertEquals("Red team", modern.getParameters().orElseThrow().getDisplayName().getString());
        assertEquals(List.of("Alex"), List.copyOf(modern.getPlayers()));
    }

    @Test
    void playersJoinATeamWithoutItsSettings() {
        var modern = assertInstanceOf(ClientboundSetPlayerTeamPacket.class, new SPacketTeams(team(), List.of("Sam", "Kim"), 3).mcc$modern());
        assertEquals(ClientboundSetPlayerTeamPacket.Action.ADD, modern.getPlayerAction());
        assertEquals(List.of("Sam", "Kim"), List.copyOf(modern.getPlayers()));
        assertThrows(IllegalArgumentException.class, () -> new SPacketTeams(team(), List.of("Sam"), 0));
        assertThrows(IllegalArgumentException.class, () -> new SPacketTeams(team(), List.of(), 4));
    }

    @Test
    void smallPacketsBecomeTheModernOnes() throws Exception {
        var gone = assertInstanceOf(ClientboundRemoveEntitiesPacket.class, copy(new SPacketDestroyEntities(3, 9), new SPacketDestroyEntities()).mcc$modern());
        assertEquals(List.of(3, 9), List.copyOf(gone.getEntityIds()));
        var score = assertInstanceOf(ClientboundResetScorePacket.class, copy(new SPacketUpdateScore("Alex"), new SPacketUpdateScore()).mcc$modern());
        assertEquals("Alex", score.owner());
        assertNull(score.objectiveName(), "of every objective");
        var experience = assertInstanceOf(ClientboundSetExperiencePacket.class, copy(new SPacketSetExperience(0.5F, 70, 4), new SPacketSetExperience()).mcc$modern());
        assertEquals(0.5F, experience.getExperienceProgress());
        assertEquals(70, experience.getTotalExperience());
        assertEquals(4, experience.getExperienceLevel());
        var swing = assertInstanceOf(ServerboundSwingPacket.class, copy(new CPacketAnimation(EnumHand.OFF_HAND), new CPacketAnimation()).mcc$modern());
        assertEquals(InteractionHand.OFF_HAND, swing.getHand());
        CPacketConfirmTransaction confirm = copy(new CPacketConfirmTransaction(7, (short) 12, true), new CPacketConfirmTransaction());
        assertEquals(7, confirm.getWindowId());
        assertEquals(12, confirm.getUid());
    }

    @Test
    void aChestWindowHasAsManyRowsAsItsSlots() throws Exception {
        SPacketOpenWindow window = copy(new SPacketOpenWindow(5, "minecraft:chest", new TextComponentString("Loot"), 27), new SPacketOpenWindow());
        assertEquals(27, window.getSlotCount());
        assertTrue(window.hasSlots());
        var modern = assertInstanceOf(ClientboundOpenScreenPacket.class, window.mcc$modern());
        assertEquals(5, modern.getContainerId());
        assertSame(MenuType.GENERIC_9x3, modern.getType());
        assertEquals("Loot", modern.getTitle().getString());
    }

    @Test
    void aLoginAnswerKeepsTheProfile() throws Exception {
        UUID id = new UUID(1, 2);
        GameProfile read = copy(new SPacketLoginSuccess(new GameProfile(id, "Alex")), new SPacketLoginSuccess()).getProfile();
        assertEquals(id, read.getId());
        assertEquals("Alex", read.getName());
    }

    private static Cipher cipher(int mode) throws Exception {
        byte[] key = "0123456789abcdef".getBytes(StandardCharsets.US_ASCII);
        Cipher cipher = Cipher.getInstance("AES/CFB8/NoPadding");
        cipher.init(mode, new SecretKeySpec(key, "AES"), new IvParameterSpec(key));
        return cipher;
    }

    /** The key stream goes on from one message to the next. */
    @Test
    void encryptedBytesAreReadBack() throws Exception {
        EmbeddedChannel out = new EmbeddedChannel(new NettyEncryptingEncoder(cipher(Cipher.ENCRYPT_MODE)));
        EmbeddedChannel in = new EmbeddedChannel(new NettyEncryptingDecoder(cipher(Cipher.DECRYPT_MODE)));
        for (String text : new String[] {"a longer first message", "second"}) {
            assertTrue(out.writeOutbound(Unpooled.copiedBuffer(text, StandardCharsets.UTF_8)));
            io.netty.buffer.ByteBuf secret = out.readOutbound();
            assertNotEquals(text, secret.toString(StandardCharsets.UTF_8));
            assertTrue(in.writeInbound(secret));
            io.netty.buffer.ByteBuf plain = in.readInbound();
            assertEquals(text, plain.toString(StandardCharsets.UTF_8));
            plain.release();
        }
    }

    /** The layer sends a mod's changed values by these marks: a packet a mod makes must not take them. */
    @Test
    void aMetadataPacketLeavesTheChangesToBeSent() {
        EntityDataManager data = new EntityDataManager(null);
        var key = EntityDataManager.createKey(Entity.class, DataSerializers.VARINT);
        data.register(key, 1);
        data.setClean();
        data.set(key, 2);
        assertEquals(1, new SPacketEntityMetadata(3, data, false).getDataManagerEntries().size());
        assertTrue(data.isDirty());
        assertEquals(1, new SPacketEntityMetadata(3, data, true).getDataManagerEntries().size());
        assertTrue(data.isDirty());
        assertEquals(2, data.getDirty().get(0).getValue());
    }
}
