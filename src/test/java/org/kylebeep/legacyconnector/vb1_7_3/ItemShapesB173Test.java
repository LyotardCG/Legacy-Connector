package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.client.render.Tessellator;
import legacyconnector.vb1_7_3.net.minecraft.client.render.block.BlockRenderManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** BlockRenderManager.render(Block, int, float) against the values read from Beta 1.7.3's own class (cv.a(uu, int, float) in the client jar). */
class ItemShapesB173Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** Tile 64 + side without the metadata, side + 8 * metadata with it. */
    static class Shaped extends Block {
        int type;

        Shaped() {
            super(254, null);
        }

        @Override
        public int getRenderType() {
            return type;
        }

        @Override
        public int getTexture(int side) {
            return 64 + side;
        }

        @Override
        public int getTexture(int side, int meta) {
            return side + meta * 8;
        }
    }

    private static List<Tessellator.Vertex> drawn(int type, int meta) throws Exception {
        Shaped block = Allocated.of(Shaped.class);
        block.type = type;
        block.setBoundingBox(0, 0, 0, 1, 1, 1);
        BlockRenderManager renderer = new BlockRenderManager();
        renderer.inventoryColorEnabled = false;
        Tessellator.beginListCapture();
        List<Tessellator.Vertex> vertices = List.of();
        try {
            renderer.render(block, meta, 1.0F);
        } finally {
            vertices = Tessellator.endListCapture();
        }
        return vertices;
    }

    private static int tile(Tessellator.Vertex v) {
        return (int) (v.v() * 16) * 16 + (int) (v.u() * 16);
    }

    private static void boxes(int type, double[]... expected) throws Exception {
        List<Tessellator.Vertex> vertices = drawn(type, 3);
        assertEquals(expected.length * 24, vertices.size());
        for (int i = 0; i < expected.length; i++) {
            double[] box = {9, 9, 9, -9, -9, -9};
            for (Tessellator.Vertex v : vertices.subList(i * 24, i * 24 + 24)) {
                double[] at = {v.x(), v.y(), v.z()};
                for (int axis = 0; axis < 3; axis++) {
                    box[axis] = Math.min(box[axis], at[axis]);
                    box[axis + 3] = Math.max(box[axis + 3], at[axis]);
                }
            }
            assertArrayEquals(expected[i], box, 1.0E-6, "box " + i);
        }
    }

    private static List<Integer> tiles(int type, int meta) throws Exception {
        List<Tessellator.Vertex> vertices = drawn(type, meta);
        List<Integer> tiles = new ArrayList<>();
        for (int side = 0; side < 6; side++) {
            // the smallest corner of a face lies in its own tile, the largest may touch the next one
            tiles.add(vertices.subList(side * 4, side * 4 + 4).stream().mapToInt(ItemShapesB173Test::tile).min().orElseThrow());
        }
        return tiles;
    }

    @Test
    void stairsAreATallFrontAndALowBack() throws Exception {
        boxes(10, new double[] {0, 0, 0, 1, 1, 0.5}, new double[] {0, 0, 0.5, 1, 0.5, 1});
    }

    @Test
    void aFenceIsTwoPostsAndTwoRails() throws Exception {
        boxes(11, new double[] {0.375, 0, 0, 0.625, 1, 0.25}, new double[] {0.375, 0, 0.75, 0.625, 1, 1},
                new double[] {0.4375, 0.8125, -0.125, 0.5625, 0.9375, 1.125}, new double[] {0.4375, 0.3125, -0.125, 0.5625, 0.4375, 1.125});
    }

    @Test
    void aCactusHasItsSidesAPixelInside() throws Exception {
        List<Tessellator.Vertex> v = drawn(13, 0);
        assertEquals(24, v.size());
        for (int corner = 0; corner < 4; corner++) {
            assertEquals(0, v.get(corner).y(), 1.0E-6);
            assertEquals(1, v.get(4 + corner).y(), 1.0E-6);
            assertEquals(0.0625, v.get(8 + corner).z(), 1.0E-6);
            assertEquals(0.9375, v.get(12 + corner).z(), 1.0E-6);
            assertEquals(0.0625, v.get(16 + corner).x(), 1.0E-6);
            assertEquals(0.9375, v.get(20 + corner).x(), 1.0E-6);
        }
    }

    @Test
    void stairsFencesAndCactiAskForTheSideAlone() throws Exception {
        for (int type : new int[] {10, 11, 13}) assertEquals(List.of(64, 65, 66, 67, 68, 69), tiles(type, 3), "type " + type);
        assertEquals(List.of(24, 25, 26, 27, 28, 29), tiles(0, 3));
        assertEquals(List.of(8, 9, 10, 11, 12, 13), tiles(16, 3), "a piston is drawn with metadata 1");
    }

    private static void corner(Tessellator.Vertex v, double x, double y, double z, double u, double t) {
        // u and t in texels of the sheet, as recorded from the original
        assertArrayEquals(new double[] {x, y, z, u, t}, new double[] {v.x(), v.y(), v.z(), v.u() * 256, v.v() * 256}, 1.0E-3);
    }

    @Test
    void plantsTorchesAndCropsAreDrawnAsBetaDrewThem() throws Exception {
        List<Tessellator.Vertex> cross = drawn(1, 0);
        assertEquals(16, cross.size());
        corner(cross.get(0), -0.45, 0.5, -0.45, 0, 0);
        corner(cross.get(6), -0.45, -0.5, -0.45, 15.99, 15.99);
        List<Tessellator.Vertex> torch = drawn(2, 0);
        assertEquals(20, torch.size());
        corner(torch.get(0), -0.0625, 0.125, -0.0625, 7, 70);
        corner(torch.get(6), -0.0625, -0.5, 0.5, 15.99, 79.99);
        assertEquals(32, drawn(6, 0).size());
    }

    @Test
    void whatHadNoItemShapeDrawsNothing() throws Exception {
        for (int type : new int[] {3, 4, 5, 7, 8, 9, 12, 14, 15, 17, 18}) assertEquals(0, drawn(type, 0).size(), "type " + type);
    }

    /** One face at the origin with tile 0, its corners as {u, v} in texels. */
    private static double[][] face(int side, double... box) throws Exception {
        Shaped block = Allocated.of(Shaped.class);
        block.setBoundingBox((float) box[0], (float) box[1], (float) box[2], (float) box[3], (float) box[4], (float) box[5]);
        BlockRenderManager r = new BlockRenderManager();
        Tessellator.beginListCapture();
        List<Tessellator.Vertex> v;
        try {
            switch (side) {
                case 0 -> r.renderBottomFace(block, 0, 0, 0, 0);
                case 2 -> r.renderEastFace(block, 0, 0, 0, 0);
                case 3 -> r.renderWestFace(block, 0, 0, 0, 0);
                case 5 -> r.renderSouthFace(block, 0, 0, 0, 0);
                default -> throw new IllegalArgumentException();
            }
        } finally {
            v = Tessellator.endListCapture();
        }
        assertEquals(4, v.size());
        int axis = side == 5 ? 2 : 0;
        double[][] ends = {{9, 0}, {-9, 0}};
        for (Tessellator.Vertex at : v) {
            double pos = axis == 2 ? at.z() : at.x();
            if (pos < ends[0][0]) ends[0] = new double[] {pos, at.u() * 256};
            if (pos > ends[1][0]) ends[1] = new double[] {pos, at.u() * 256};
        }
        return ends;
    }

    @Test
    void sidesTwoAndFiveAreMirroredWithinTheirOwnBounds() throws Exception {
        for (int side : new int[] {2, 5}) {
            double[][] ends = face(side, 0.25, 0, 0.25, 0.5, 1, 0.5);
            assertEquals(7.99, ends[0][1], 1.0E-3, "low end of side " + side);
            assertEquals(4, ends[1][1], 1.0E-3, "high end of side " + side);
        }
        double[][] plain = face(3, 0.25, 0, 0.25, 0.5, 1, 0.5);
        assertEquals(4, plain[0][1], 1.0E-3);
        assertEquals(7.99, plain[1][1], 1.0E-3);
    }

    @Test
    void aBoxLeavingTheCellTakesTheWholeTile() throws Exception {
        double[][] ends = face(3, -0.125, 0, 0, 0.5, 1, 1);
        assertEquals(0, ends[0][1], 1.0E-3);
        assertEquals(15.99, ends[1][1], 1.0E-3);
    }

    @SuppressWarnings("unchecked")
    @Test
    void anItemWithoutSubtypesShowsItsItemShape() throws Exception {
        AssetsB173 assets = new AssetsB173();
        var files = new java.util.HashMap<String, java.util.function.Supplier<byte[]>>();
        set(assets, "out", files);
        var sprites = new java.util.HashMap<String, String>();
        for (int side = 0; side < 6; side++) sprites.put("sheet#" + side, "minecraft:block/stone");
        ((java.util.Map<String, String>) get(assets, "sprites")).putAll(sprites);
        Shaped block = Allocated.of(Shaped.class);
        block.setBoundingBox(0, 0, 0, 1, 1, 1);
        String[] world = new String[16];
        java.util.Arrays.fill(world, "fixture:block/world");
        var method = AssetsB173.class.getDeclaredMethod("itemModels", Block.class, org.kylebeep.legacyconnector.core.LegacyModRecord.class, String.class, int.class,
                boolean.class, int.class, String[].class, net.minecraft.world.item.Item.class);
        method.setAccessible(true);
        method.invoke(assets, block, null, "sheet", 0, true, 0, world, net.minecraft.world.item.Items.STONE);
        assertEquals("minecraft:item/b173/stone_s0", json(files, "assets/minecraft/models/item/stone.json").get("parent").getAsString());
        assertEquals("[30,315,0]", json(files, "assets/minecraft/models/item/b173/stone_s0.json").getAsJsonObject("display").getAsJsonObject("gui").get("rotation").toString());
    }

    private static com.google.gson.JsonObject json(java.util.Map<String, java.util.function.Supplier<byte[]>> files, String path) {
        return com.google.gson.JsonParser.parseString(new String(files.get(path).get(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static Object get(Object owner, String name) throws Exception {
        var field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(owner);
    }

    private static void set(Object owner, String name, Object value) throws Exception {
        var field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(owner, value);
    }

    @Test
    void theModelsFacesTakeTheSameTexels() {
        var faces = AssetsB173.boxElement(new double[] {0.25, 0, 0.125, 0.5, 1, 0.75}, false).getAsJsonObject("faces");
        // u1 v1 u2 v2; sides 2 and 5 run against the axis, the modern bottom starts at the high z
        assertEquals("[4.0,0.0,8.0,16.0]", faces.getAsJsonObject("north").getAsJsonArray("uv").toString());
        assertEquals("[2.0,0.0,12.0,16.0]", faces.getAsJsonObject("east").getAsJsonArray("uv").toString());
        assertEquals("[4.0,12.0,8.0,2.0]", faces.getAsJsonObject("down").getAsJsonArray("uv").toString());
        assertEquals("[4.0,2.0,8.0,12.0]", faces.getAsJsonObject("up").getAsJsonArray("uv").toString());
    }

    @Test
    void theOffsetOutlivesABatchButNotACapture() {
        Tessellator t = Tessellator.INSTANCE;
        Tessellator.beginListCapture();
        t.setOffset(1, 2, 3);
        t.startQuads();
        for (int i = 0; i < 4; i++) t.vertex(0, 0, 0, 0, 0);
        t.draw();
        t.startQuads();
        for (int i = 0; i < 4; i++) t.vertex(0, 0, 0, 0, 0);
        t.draw();
        var v = Tessellator.endListCapture();
        assertEquals(1, v.get(4).x());
        Tessellator.beginCapture();
        t.vertex(0, 0, 0, 0, 0);
        assertEquals(0, Tessellator.endCapture().get(0).x());
    }
}
