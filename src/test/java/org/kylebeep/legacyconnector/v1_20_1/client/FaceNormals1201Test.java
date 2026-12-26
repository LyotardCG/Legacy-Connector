package org.kylebeep.legacyconnector.v1_20_1.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonParser;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.ExtraFaceData;
import org.junit.jupiter.api.Test;

/** The face normals of Forge 1.20.1: the direction's, packed as {@code ForgeHooksClient.fillNormal} packed them. */
class FaceNormals1201Test {
    @Test
    void theNormalIsTheDirections() {
        int[] v = new int[32];
        FaceNormals1201.fill(v, Direction.NORTH);
        for (int i = 0; i < 4; i++) assertEquals(0x81 << 16, v[i * 8 + 7]);
        FaceNormals1201.fill(v, Direction.UP);
        assertEquals(0x7F << 8, v[7]);
        FaceNormals1201.fill(v, Direction.WEST);
        assertEquals(0x81, v[31]);
        assertEquals(0, v[6], "nothing else of the vertex changes");
    }

    @Test
    void aModelOfAnotherModKeepsTheTrueNormal() {
        Boolean outer = FaceNormals1201.begin("minecraft:block/cross");
        assertNull(outer);
        assertFalse(FaceNormals1201.byDirection(ExtraFaceData.DEFAULT));
        FaceNormals1201.end(outer);
        assertNull(FaceNormals1201.begin(""), "the flag is gone after the bake");
        FaceNormals1201.end(null);
    }

    @Test
    void faceDataIsStillRead() {
        ExtraFaceData data = ExtraFaceData.read(JsonParser.parseString("{\"calculate_normals\":true}"), ExtraFaceData.DEFAULT);
        FaceNormals1201.read(JsonParser.parseString("{\"calculate_normals\":true}"), data);
        assertFalse(FaceNormals1201.byDirection(data));
    }

    /** A quad turned by 45 degrees: Forge 1.20.1 calculated its normal only when told to; code of no 1.20.1 mod keeps the calculated one. */
    @Test
    void aModsOwnCallCalculatesOnlyWhenTold() {
        int[] told = turned(), not = turned(), asked = turned(), neo = turned();
        net.neoforged.neoforge.client.ClientHooks.fillNormal(neo, Direction.NORTH);
        FaceNormals1201.fillNormal(told, Direction.NORTH, true);
        FaceNormals1201.fillNormal(not, Direction.NORTH, false);
        FaceNormals1201.fillNormal(asked, Direction.NORTH);
        assertEquals(neo[7], told[7]);
        assertEquals(0x81 << 16, not[7]);
        assertEquals(neo[7], asked[7], "this test is no 1.20.1 mod");
        org.junit.jupiter.api.Assertions.assertNotEquals(not[7], told[7]);
    }

    private static int[] turned() {
        float[][] corners = {{0, 1, 0}, {0, 0, 0}, {1, 0, 1}, {1, 1, 1}};
        int[] v = new int[32];
        for (int i = 0; i < 4; i++) for (int k = 0; k < 3; k++) v[i * 8 + k] = Float.floatToRawIntBits(corners[i][k]);
        return v;
    }
}
