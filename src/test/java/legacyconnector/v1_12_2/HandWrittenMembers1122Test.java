package legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.advancements.Advancement;
import legacyconnector.v1_12_2.net.minecraft.advancements.AdvancementProgress;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.util.CryptManager;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.world.gen.FlatGeneratorInfo;
import legacyconnector.v1_12_2.net.minecraft.world.gen.FlatLayerInfo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Members the copy survey found stubbed for 1.12.2 mods and that were written by hand (the ones that run without a world). */
class HandWrittenMembers1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void anglesAreBroughtIntoTheRangeFromZero() {
        assertEquals(350, MathHelper.normalizeAngle(-10, 360));
        assertEquals(10, MathHelper.normalizeAngle(730, 360));
        assertEquals(0, MathHelper.normalizeAngle(360, 360));
    }

    @Test
    void theHandshakeKeysGoThereAndBack() {
        var pair = CryptManager.generateKeyPair();
        var secret = CryptManager.createNewSharedKey();
        assertEquals(16, secret.getEncoded().length);
        var publicKey = CryptManager.decodePublicKey(pair.getPublic().getEncoded());
        assertEquals(pair.getPublic(), publicKey);
        assertEquals(secret, CryptManager.decryptSharedKey(pair.getPrivate(), CryptManager.encryptData(publicKey, secret.getEncoded())));
        assertEquals(20, CryptManager.getServerIdHash("", publicKey, secret).length);
        assertNull(CryptManager.decodePublicKey(new byte[] {1, 2, 3}), "null for what is no key");
    }

    @Test
    void aResourceLocationIsPlainTextInJson() {
        var gson = new com.google.gson.GsonBuilder().registerTypeAdapter(ResourceLocation.class, new ResourceLocation.Serializer()).create();
        assertEquals(new ResourceLocation("mod", "thing"), gson.fromJson("\"mod:thing\"", ResourceLocation.class));
        assertThrows(com.google.gson.JsonParseException.class, () -> gson.fromJson("{}", ResourceLocation.class));
        assertEquals("\"mod:thing\"", gson.toJson(new ResourceLocation("mod", "thing")));
    }

    @Test
    void theFirstProgressIsTheEarliestCriterion() {
        var modern = new net.minecraft.advancements.AdvancementProgress();
        modern.update(net.minecraft.advancements.AdvancementRequirements.allOf(List.of("a", "b")));
        var progress = new AdvancementProgress(modern);
        assertNull(progress.getFirstProgressDate());
        assertTrue(progress.grantCriterion("b"));
        assertEquals(progress.getCriterionProgress("b").getObtained(), progress.getFirstProgressDate());
    }

    @Test
    void presetLayersAreReadInBothForms() {
        List<FlatLayerInfo> named = FlatGeneratorInfo.getLayersFromString(3, "minecraft:bedrock,2*minecraft:dirt,300*stone");
        assertEquals(3, named.size());
        assertEquals(List.of(0, 1, 3), named.stream().map(FlatLayerInfo::getMinY).toList());
        assertEquals(253, named.get(2).getLayerCount(), "cut off at the height of 256");
        List<FlatLayerInfo> numbered = FlatGeneratorInfo.getLayersFromString(2, "7,3x1:2");
        assertEquals(2, numbered.size());
        assertEquals(3, numbered.get(1).getLayerCount());
        assertNull(FlatGeneratorInfo.getLayersFromString(3, ""));
        assertNull(FlatGeneratorInfo.getLayersFromString(3, "minecraft:bedrock,minecraft:nosuchblock"));
        assertEquals(2, FlatGeneratorInfo.getLayersFromString(3, "minecraft:bedrock,5*minecraft:air").size(), "air is a layer too");
        assertNull(FlatGeneratorInfo.getLayersFromString(1, "minecraft:stone"), "a name in the numbered form");
    }

    @Test
    void anAdvancementBuilderIsReadFromItsNetworkForm() throws Exception {
        PacketBuffer buf = new PacketBuffer(io.netty.buffer.Unpooled.buffer());
        buf.writeBoolean(true);
        buf.writeResourceLocation(new ResourceLocation("mod", "root"));
        buf.writeBoolean(false);
        buf.writeVarInt(2).writeString("a").writeString("b");
        buf.writeVarInt(1);
        buf.writeVarInt(2).writeString("a").writeString("b");
        var builder = Advancement.Builder.readFrom(buf);
        assertEquals(new ResourceLocation("mod", "root"), builder.mcc$parentId());
        assertNull(builder.mcc$display());
        assertEquals(List.of("a", "b"), List.copyOf(builder.getCriteria().keySet()));
        assertNotNull(builder.getCriteria().get("a"));
        assertArrayEquals(new String[][] {{"a", "b"}}, builder.mcc$requirements());
        assertFalse(buf.isReadable(), "read to the end");
    }
}
