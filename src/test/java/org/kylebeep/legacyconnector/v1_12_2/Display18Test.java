package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/**
 * 1.8 model camera transforms in the 1.9+ form (Assets1122.convertDisplay18). The expected numbers are Mojang's own: the 1.8.9 client jar's
 * models (stone, apple, iron_sword items; no gui or first person = identity) and what 1.9+ ships for them (block/block.json,
 * item/generated.json, item/handheld.json of 1.21.1).
 */
class Display18Test {
    private static double[] arr(JsonObject o, String key) {
        var a = o.getAsJsonArray(key);
        return new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
    }

    private static double[][] rot(char axis, double degrees) {
        double c = Math.cos(Math.toRadians(degrees)), s = Math.sin(Math.toRadians(degrees));
        return switch (axis) {
            case 'x' -> new double[][] {{1, 0, 0}, {0, c, -s}, {0, s, c}};
            case 'y' -> new double[][] {{c, 0, s}, {0, 1, 0}, {-s, 0, c}};
            default -> new double[][] {{c, -s, 0}, {s, c, 0}, {0, 0, 1}};
        };
    }

    private static double[][] mul(double[][] a, double[][] b) {
        double[][] r = new double[3][3];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) for (int k = 0; k < 3; k++) r[i][j] += a[i][k] * b[k][j];
        return r;
    }

    /** The matrix of a 1.9+ rotation entry (x, then y, then z). */
    private static double[][] matrix(double[] r) {
        return mul(mul(rot('x', r[0]), rot('y', r[1])), rot('z', r[2]));
    }

    private static void assertRotation(double[] expectedAngles, double[] angles, double tolerance) {
        double[][] e = matrix(expectedAngles), m = matrix(angles);
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) assertEquals(e[i][j], m[i][j], tolerance, "rotation " + java.util.Arrays.toString(angles));
    }

    private static JsonObject json(String s) {
        return JsonParser.parseString(s).getAsJsonObject();
    }

    private static JsonObject convert(String model) {
        JsonObject m = json(model);
        assertTrue(Assets1122.convertDisplay18(m, true, p -> null));
        return m.getAsJsonObject("display");
    }

    @Test void stoneThirdPersonIsBlockJsons() {
        // 1.8.9 item/stone.json -> 1.9+ block/block.json thirdperson_righthand [75, 45, 0], [0, 2.5, 0], 0.375 (Mojang rounded the angles)
        var d = convert("{\"parent\":\"block/stone\",\"display\":{\"thirdperson\":{\"rotation\":[10,-45,170],\"translation\":[0,1.5,-2.75],\"scale\":[0.375,0.375,0.375]}}}");
        var third = d.getAsJsonObject("thirdperson_righthand");
        assertRotation(new double[] {75, 45, 0}, arr(third, "rotation"), 0.03);
        assertArrayEquals(new double[] {0, 2.5, 0}, arr(third, "translation"), 0.001);
        assertArrayEquals(new double[] {0.375, 0.375, 0.375}, arr(third, "scale"), 0.001);
        assertEquals(third, d.getAsJsonObject("thirdperson_lefthand"), "the game mirrors the left hand itself");
    }

    @Test void identityFirstPersonOfABlockIsBlockJsons() {
        var d = convert("{\"parent\":\"block/cube_all\",\"display\":{\"firstperson\":{\"rotation\":[0,0,0],\"translation\":[0,0,0],\"scale\":[1,1,1]}}}");
        var first = d.getAsJsonObject("firstperson_righthand");
        assertRotation(new double[] {0, 45, 0}, arr(first, "rotation"), 0.001);
        assertArrayEquals(new double[] {0, 0, 0}, arr(first, "translation"), 0.001);
        assertArrayEquals(new double[] {0.4, 0.4, 0.4}, arr(first, "scale"), 0.001);
    }

    @Test void identityGuiIsBlockJsons() {
        JsonObject out = Assets1122.guiTransform18(json("{\"rotation\":[0,0,0],\"translation\":[0,0,0],\"scale\":[1,1,1]}"));
        assertRotation(new double[] {30, 225, 0}, arr(out, "rotation"), 0.001);
        assertArrayEquals(new double[] {0, 0, 0}, arr(out, "translation"), 0.001);
        assertArrayEquals(new double[] {0.625, 0.625, 0.625}, arr(out, "scale"), 0.001);
    }

    @Test void guiTransformComposesUnderTheBase() {
        JsonObject out = Assets1122.guiTransform18(json("{\"rotation\":[0,-90,0],\"translation\":[0,2,0],\"scale\":[1.4,1.4,1.4]}"));
        assertEquals(0.875, arr(out, "scale")[0], 0.001);
        double[][] expected = mul(mul(rot('x', 30), rot('y', 225)), rot('y', -90));
        double[][] m = matrix(arr(out, "rotation"));
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) assertEquals(expected[i][j], m[i][j], 0.001);
        // translation 1.25 Rx(30) Ry(225) (0, 2, 0): Ry leaves it, Rx(30) turns it to (0, 2 cos 30, 2 sin 30)
        assertArrayEquals(new double[] {0, 2.5 * Math.cos(Math.toRadians(30)), 2.5 * Math.sin(Math.toRadians(30))}, arr(out, "translation"), 0.002);
    }

    @Test void appleHandsAreItemGeneratedsExceptTheFacing() {
        var d = convert("{\"parent\":\"builtin/generated\",\"textures\":{\"layer0\":\"items/apple\"},\"display\":{"
                + "\"thirdperson\":{\"rotation\":[-90,0,0],\"translation\":[0,1,-3],\"scale\":[0.55,0.55,0.55]},"
                + "\"firstperson\":{\"rotation\":[0,-135,25],\"translation\":[0,4,2],\"scale\":[1.7,1.7,1.7]}}}");
        var third = d.getAsJsonObject("thirdperson_righthand");
        // item/generated: [0, 0, 0]; 1.8's own facing is that turned half round about y (the thin slab from behind)
        assertRotation(new double[] {0, 180, 0}, arr(third, "rotation"), 0.001);
        assertArrayEquals(new double[] {0, 3, 1}, arr(third, "translation"), 0.001);
        assertArrayEquals(new double[] {0.55, 0.55, 0.55}, arr(third, "scale"), 0.001);
        var first = d.getAsJsonObject("firstperson_righthand");
        assertRotation(new double[] {0, -90, 25}, arr(first, "rotation"), 0.001);
        assertArrayEquals(new double[] {1.131, 3.2, 1.131}, arr(first, "translation"), 0.002);
        assertArrayEquals(new double[] {0.68, 0.68, 0.68}, arr(first, "scale"), 0.001);
    }

    @Test void swordHandsAreItemHandhelds() {
        var d = convert("{\"parent\":\"builtin/generated\",\"display\":{"
                + "\"thirdperson\":{\"rotation\":[0,90,-35],\"translation\":[0,1.25,-3.5],\"scale\":[0.85,0.85,0.85]},"
                + "\"firstperson\":{\"rotation\":[0,-135,25],\"translation\":[0,4,2],\"scale\":[1.7,1.7,1.7]}}}");
        var third = d.getAsJsonObject("thirdperson_righthand");
        assertRotation(new double[] {0, -90, 55}, arr(third, "rotation"), 0.001);
        assertArrayEquals(new double[] {0, 4, 0.5}, arr(third, "translation"), 0.001);
        assertArrayEquals(new double[] {0.85, 0.85, 0.85}, arr(third, "scale"), 0.001);
    }

    @Test void flatGuiKeepsItsTurnAndScaleAndDoublesItsShift() {
        JsonObject m = json("{\"parent\":\"builtin/generated\",\"display\":{\"gui\":{\"rotation\":[0,0,10],\"translation\":[1,0,0],\"scale\":[2,2,2]}}}");
        assertTrue(Assets1122.convertDisplay18(m, true, p -> null));
        var gui = m.getAsJsonObject("display").getAsJsonObject("gui");
        assertRotation(new double[] {0, 0, 10}, arr(gui, "rotation"), 0.001);
        assertArrayEquals(new double[] {2, 0, 0}, arr(gui, "translation"), 0.001);
        assertArrayEquals(new double[] {2, 2, 2}, arr(gui, "scale"), 0.001);
    }

    @Test void flatnessFollowsTheParentChain() {
        JsonObject base = json("{\"parent\":\"builtin/generated\"}");
        JsonObject child = json("{\"parent\":\"mymod:item/base\"}");
        assertTrue(Assets1122.flat18(child, p -> p.equals("mymod:item/base") ? base : null));
        assertFalse(Assets1122.flat18(json("{\"parent\":\"mymod:block/x\"}"), p -> json("{\"parent\":\"block/cube_all\"}")));
    }

    @Test void elementsWithoutGuiGetTheBase() {
        JsonObject m = json("{\"elements\":[],\"display\":{\"thirdperson\":{\"scale\":[0.375,0.375,0.375]}}}");
        assertTrue(Assets1122.convertDisplay18(m, true, p -> null));
        assertRotation(new double[] {30, 225, 0}, arr(m.getAsJsonObject("display").getAsJsonObject("gui"), "rotation"), 0.001);
    }

    private static void assertTransform(JsonObject t, double[] rotation, double[] translation, double scale) {
        assertRotation(rotation, arr(t, "rotation"), 0.001);
        assertArrayEquals(translation, arr(t, "translation"), 0.001);
        assertArrayEquals(new double[] {scale, scale, scale}, arr(t, "scale"), 0.001);
    }

    @Test void aBlockModelWithoutTransformsIsBlockJson() {
        // 1.8's block models had none; 1.9+ wrote the same look out in block/block.json
        var d = convert("{\"elements\":[]}");
        assertTransform(d.getAsJsonObject("gui"), new double[] {30, 225, 0}, new double[] {0, 0, 0}, 0.625);
        assertTransform(d.getAsJsonObject("ground"), new double[] {0, 0, 0}, new double[] {0, 3, 0}, 0.25);
        assertTransform(d.getAsJsonObject("fixed"), new double[] {0, 0, 0}, new double[] {0, 0, 0}, 0.5);
        assertTransform(d.getAsJsonObject("firstperson_righthand"), new double[] {0, 45, 0}, new double[] {0, 0, 0}, 0.4);
    }

    @Test void aFlatItemWithoutTransformsIsItemGenerated() {
        var d = convert("{\"parent\":\"builtin/generated\"}");
        assertTransform(d.getAsJsonObject("ground"), new double[] {0, 0, 0}, new double[] {0, 2, 0}, 0.5);
        assertTransform(d.getAsJsonObject("fixed"), new double[] {0, 180, 0}, new double[] {0, 0, 0}, 1);
        assertTransform(d.getAsJsonObject("gui"), new double[] {0, 0, 0}, new double[] {0, 0, 0}, 1);
    }

    @Test void aTileEntityItemIsTurnedHalfRound() {
        // chest.json of 1.9+: gui [30, 45, 0], fixed and head [0, 180, 0]
        var d = convert("{\"parent\":\"builtin/entity\"}");
        assertTransform(d.getAsJsonObject("gui"), new double[] {30, 45, 0}, new double[] {0, 0, 0}, 0.625);
        assertTransform(d.getAsJsonObject("fixed"), new double[] {0, 180, 0}, new double[] {0, 0, 0}, 0.5);
        assertTransform(d.getAsJsonObject("head"), new double[] {0, 180, 0}, new double[] {0, 0, 0}, 1);
    }

    @Test void aChildModelInheritsWhatItDoesNotSet() {
        assertFalse(Assets1122.convertDisplay18(json("{\"parent\":\"mymod:block/base\"}"), true, p -> json("{\"elements\":[]}")));
    }

    @Test void otherSourceVersionsOnlyCopyTheOldKeys() {
        JsonObject m = json("{\"parent\":\"block/cube_all\",\"display\":{\"thirdperson\":{\"rotation\":[10,-45,170]}}}");
        assertTrue(Assets1122.convertDisplay18(m, false, p -> null));
        assertArrayEquals(new double[] {10, -45, 170}, arr(m.getAsJsonObject("display").getAsJsonObject("thirdperson_righthand"), "rotation"), 0.001);
    }
}
