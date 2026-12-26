package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** Forge 1.12 blockstate item transforms (ForgeBlockStateV1) as modern display sections. */
class ForgeItemTransform1122Test {
    private static JsonObject display(String transform) {
        return Assets1122.forgeTransformDisplay(JsonParser.parseString(transform).getAsJsonObject());
    }

    private static void near(double expected, JsonArray a, int i) {
        assertEquals(expected, a.get(i).getAsDouble(), 1e-3, a.toString());
    }

    @Test
    void theBaseScaleAppliesUnderEveryPerspectiveAndArrayScalesAreRead() {
        // the shape of an OBJ water wheel's inventory variant: a base scale for the model, a gui section with an array scale and a rotation
        JsonObject d = display("{\"scale\":[0.125,0.125,0.125],\"gui\":{\"scale\":[1.5,1.5,1.5],\"rotation\":[{\"y\":215}]},"
                + "\"fixed\":{\"scale\":[1.6,1.6,1.6]}}");
        JsonArray gui = d.getAsJsonObject("gui").getAsJsonArray("scale");
        for (int i = 0; i < 3; i++) near(0.1875, gui, i);
        // 215 degrees about y comes back as the same rotation
        JsonArray rot = d.getAsJsonObject("gui").getAsJsonArray("rotation");
        org.joml.Quaternionf q = new org.joml.Quaternionf().rotationXYZ((float) Math.toRadians(rot.get(0).getAsDouble()),
                (float) Math.toRadians(rot.get(1).getAsDouble()), (float) Math.toRadians(rot.get(2).getAsDouble()));
        org.joml.Quaternionf want = new org.joml.Quaternionf().rotationY((float) Math.toRadians(215));
        assertTrue(Math.abs(Math.abs(q.dot(want)) - 1) < 1e-4, rot.toString());
        for (int i = 0; i < 3; i++) near(0.2, d.getAsJsonObject("fixed").getAsJsonArray("scale"), i);
        // a perspective the file leaves out gets the base alone
        for (int i = 0; i < 3; i++) near(0.125, d.getAsJsonObject("ground").getAsJsonArray("scale"), i);
        assertEquals(8, d.size());
    }

    @Test
    void translationIsInSixteenthsAndScaledByTheView() {
        JsonObject d = display("{\"gui\":{\"translation\":[0.125,-0.375,0],\"scale\":2}}");
        JsonObject gui = d.getAsJsonObject("gui");
        near(2, gui.getAsJsonArray("translation"), 0);
        near(-6, gui.getAsJsonArray("translation"), 1);
        near(2, gui.getAsJsonArray("scale"), 1);
        assertFalse(d.has("ground"), "without a base, only the listed perspectives are written");
    }

    @Test
    void theOlderThirdpersonKeyCoversBothHandsTheLeftMirrored() {
        JsonObject d = display("{\"thirdperson\":{\"translation\":[0.25,0,0],\"scale\":0.5}}");
        near(4, d.getAsJsonObject("thirdperson_righthand").getAsJsonArray("translation"), 0);
        near(-4, d.getAsJsonObject("thirdperson_lefthand").getAsJsonArray("translation"), 0);
        assertFalse(d.has("thirdperson"));
    }

    @Test
    void aBaseOnlyTransformKeepsTheModelsOwnViews() {
        // a cube item model whose gui view turns it 30/225 at 0.625, under a variant transform of base scale 0.33 alone (a coke oven item):
        // Forge drew the model's own view of the scaled model, not the model face on
        var own = java.util.Map.of("gui", Assets1122.displayMatrix(JsonParser.parseString(
                "{\"rotation\":[30,225,0],\"scale\":[0.625,0.625,0.625]}").getAsJsonObject()));
        JsonObject d = Assets1122.forgeTransformDisplay(JsonParser.parseString("{\"scale\":0.33}").getAsJsonObject(), own);
        for (int i = 0; i < 3; i++) near(0.625 * 0.33, d.getAsJsonObject("gui").getAsJsonArray("scale"), i);
        JsonArray rot = d.getAsJsonObject("gui").getAsJsonArray("rotation");
        org.joml.Quaternionf q = new org.joml.Quaternionf().rotationXYZ((float) Math.toRadians(rot.get(0).getAsDouble()),
                (float) Math.toRadians(rot.get(1).getAsDouble()), (float) Math.toRadians(rot.get(2).getAsDouble()));
        org.joml.Quaternionf want = new org.joml.Quaternionf().rotationXYZ((float) Math.toRadians(30), (float) Math.toRadians(225), 0);
        assertTrue(Math.abs(Math.abs(q.dot(want)) - 1) < 1e-4, rot.toString());
        // a view the model does not have gets the base alone
        for (int i = 0; i < 3; i++) near(0.33, d.getAsJsonObject("ground").getAsJsonArray("scale"), i);
    }

    /** The display section, read back the way vanilla applies it, gives the same matrix as the Forge transform. */
    private static void sameMatrix(String forgeView, JsonObject section) {
        org.joml.Matrix4f want = Assets1122.trsr(JsonParser.parseString(forgeView).getAsJsonObject());
        org.joml.Matrix4f got = Assets1122.displayMatrix(section);
        for (int c = 0; c < 4; c++) {
            for (int r = 0; r < 4; r++) assertEquals(want.get(c, r), got.get(c, r), 2e-3, forgeView + " -> " + section);
        }
    }

    @Test
    void rotationsAtNinetyDegreesAboutYKeepTheirOtherTurn() {
        // Thermal Innovation's Fluxbore: y -90 then z 25 in first person, x 90, y -90, z 45 in third person. At y = +-90 the XYZ angles are in
        // gimbal lock; the decomposition gave z 180 instead of 25 and the drill was drawn turned towards the camera, filling half the screen.
        String first = "{\"rotation\":[{\"y\":-90},{\"z\":25}],\"translation\":[0,0.15,0.12],\"scale\":[0.68,0.68,0.68]}";
        String third = "{\"rotation\":[{\"x\":90},{\"y\":-90},{\"z\":45}],\"translation\":[0,0.35,0.1],\"scale\":[0.85,0.85,0.85]}";
        JsonObject d = display("{\"firstperson_righthand\":" + first + ",\"thirdperson_righthand\":" + third + "}");
        sameMatrix(first, d.getAsJsonObject("firstperson_righthand"));
        sameMatrix(third, d.getAsJsonObject("thirdperson_righthand"));
        JsonArray rot = d.getAsJsonObject("firstperson_righthand").getAsJsonArray("rotation");
        near(0, rot, 0);
        near(-90, rot, 1);
        near(25, rot, 2);
        // the other gimbal pole and ordinary rotations round-trip too
        for (String view : new String[] {"{\"rotation\":[{\"y\":90},{\"x\":30}]}", "{\"rotation\":[{\"z\":-40},{\"y\":90},{\"x\":10}],\"scale\":0.5}",
                "{\"rotation\":[{\"x\":75},{\"y\":45}],\"translation\":[0,0.15,0]}", "{\"rotation\":[{\"x\":-20},{\"y\":200},{\"z\":-35}]}",
                "{\"rotation\":[{\"y\":-89.9995},{\"z\":60}]}"}) {
            sameMatrix(view, display("{\"gui\":" + view + "}").getAsJsonObject("gui"));
        }
    }

    @Test
    void aFullyNamedInventoryVariantDrawsTheItem() {
        // a machine block of three cubes whose defaults name a block preset and whose inventory variant scales it to one block (as Forge drew it)
        JsonObject file = JsonParser.parseString("{\"forge_marker\":1,\"defaults\":{\"transform\":\"forge:default-block\",\"model\":\"test:three_cubed\","
                + "\"textures\":{\"side\":\"test:blocks/oven\"}},\"variants\":{\"type\":{\"oven\":{},\"furnace\":{\"textures\":{\"side\":\"test:blocks/furnace\"}}},"
                + "\"inventory,type=furnace\":[{\"textures\":{\"front\":\"test:blocks/furnace_front\"},\"transform\":{\"scale\":0.33}}]}}").getAsJsonObject();
        JsonObject model = Assets1122.itemModelOfVariant(file, "test:device", "inventory,type=furnace");
        JsonObject textures = model.getAsJsonObject("textures");
        assertEquals("test:blocks/furnace", textures.get("side").getAsString());
        assertEquals("test:blocks/furnace_front", textures.get("front").getAsString());
        for (int i = 0; i < 3; i++) near(0.33, model.getAsJsonObject("display").getAsJsonObject("ground").getAsJsonArray("scale"), i);
        // a block state of the same file never takes the inventory variant
        JsonObject oven = Assets1122.itemModelOfVariant(file, "test:device", "type=furnace");
        assertFalse(oven.getAsJsonObject("textures").has("front"));
    }

    @Test
    void aVariantNamingOnlyAModelDrawsThatModel() {
        // IC2's ic2:te: each type names a model whose file holds the textures; its items' mesh definition names these variants (#504)
        JsonObject file = JsonParser.parseString("{\"forge_marker\":1,\"variants\":{\"type\":{\"itnt\":{\"model\":\"test:explosive/itnt\"},"
                + "\"flat\":{\"model\":\"forge:item-layer\"}},\"facing\":{\"north\":{},\"south\":{\"y\":180}}}}").getAsJsonObject();
        JsonObject model = Assets1122.itemModelOfVariant(file, "test:te", "facing=north,type=itnt");
        assertEquals("test:block/explosive/itnt", model.get("parent").getAsString());
        assertFalse(model.has("textures"));
        // a layered item still needs the sprites its variant names
        assertNull(Assets1122.itemModelOfVariant(file, "test:te", "facing=north,type=flat"));
    }

    @Test
    void aVariantNamingALoadersModelIsLeftToTheLoader() {
        // The Betweenlands' barrel: "internal/" models have no file, the mod's model loader makes them (#316)
        JsonObject file = JsonParser.parseString("{\"forge_marker\":1,\"defaults\":{\"model\":\"test:internal/barrel\"},\"variants\":{\"facing\":{\"north\":{}},"
                + "\"inventory\":{\"model\":\"test:internal/barrel\",\"transform\":{\"scale\":0.5}}}}").getAsJsonObject();
        assertNull(Assets1122.itemModelOfVariant(file, "test:barrel", "inventory"));
    }

    @Test
    void aFluidVariantNamesItsFluid() {
        // IC2's fluid.json: defaults forge:fluid, each type names its fluid in "custom" (#504)
        JsonObject file = JsonParser.parseString("{\"forge_marker\":1,\"defaults\":{\"model\":\"forge:fluid\",\"transform\":\"forge:default-item\"},"
                + "\"variants\":{\"type\":{\"coolant\":{\"custom\":{\"fluid\":\"ic2coolant\"}},\"air\":{\"custom\":{\"fluid\":\"ic2air\"}}}}}").getAsJsonObject();
        assertEquals("ic2coolant", Assets1122.fluidOfVariant(file, "type=coolant"));
        assertEquals("ic2air", Assets1122.fluidOfVariant(file, "type=air"));
        JsonObject cube = JsonParser.parseString("{\"variants\":{\"normal\":{\"model\":\"test:cube\"}}}").getAsJsonObject();
        assertNull(Assets1122.fluidOfVariant(cube, "normal"));
    }
}
