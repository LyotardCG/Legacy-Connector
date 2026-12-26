package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderBlocks;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.GameForTests;

/** RenderBlocks.renderBlockAsItem draws each render type's own item shape; every type was one cube (Ender IO's painted wall and gate, #168). */
class BlockItemShapes1710Test {
    @BeforeAll
    static void boot(@TempDir Path dir) {
        // the renderer holds the game object, which asks for the game folder
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(dir);
        GameForTests.boot();
    }

    private static final IIcon ICON = (IIcon) Proxy.newProxyInstance(IIcon.class.getClassLoader(), new Class<?>[] {IIcon.class}, (p, m, a) -> switch (m.getName()) {
        case "getMinU", "getMinV" -> 0.0F;
        case "getMaxU", "getMaxV" -> 1.0F;
        case "getInterpolatedU", "getInterpolatedV" -> (float) ((Double) a[0] / 16.0D);
        case "getIconName", "mcc$modernName", "toString" -> "test:icon";
        case "hashCode" -> 1;
        case "equals" -> p == a[0];
        default -> 16;
    });

    private static final class Shaped extends Block {
        private final int type;
        final List<Integer> asked = new ArrayList<>();

        Shaped(int type) {
            super(Material.rock);
            this.type = type;
        }

        @Override
        public int getRenderType() {
            return type;
        }

        @Override
        public IIcon getIcon(int side, int meta) {
            asked.add(meta);
            return ICON;
        }
    }

    /** Its head is where the metadata points: up, whatever the stack's damage. */
    @Test
    void aPistonFacesUp() {
        Shaped piston = new Shaped(16), cube = new Shaped(0);
        RenderContext.beginCapture();
        try {
            new RenderBlocks().renderBlockAsItem(piston, 0, 1.0F);
            new RenderBlocks().renderBlockAsItem(cube, 5, 1.0F);
        } finally {
            Tessellator.mcc$get$instance().mcc$reset();
            RenderContext.endCapture();
        }
        assertEquals(java.util.Set.of(1), java.util.Set.copyOf(piston.asked));
        assertEquals(java.util.Set.of(5), java.util.Set.copyOf(cube.asked));
    }

    /** The box around every six quads the type draws, x1 y1 z1 x2 y2 z2. */
    private static List<double[]> boxes(int type) {
        RenderContext.Capture capture = RenderContext.beginCapture();
        try {
            new RenderBlocks().renderBlockAsItem(new Shaped(type), 0, 1.0F);
            List<double[]> boxes = new ArrayList<>();
            for (int q = 0; q < capture.size(); q++) {
                if (q % 6 == 0) boxes.add(new double[] {9, 9, 9, -9, -9, -9});
                double[] box = boxes.getLast();
                for (int corner = 0; corner < 4; corner++) {
                    for (int axis = 0; axis < 3; axis++) {
                        double at = capture.get(q, corner, axis);
                        box[axis] = Math.min(box[axis], at);
                        box[axis + 3] = Math.max(box[axis + 3], at);
                    }
                }
            }
            return boxes;
        } finally {
            Tessellator.mcc$get$instance().mcc$reset();
            RenderContext.endCapture();
        }
    }

    private static void drawn(int type, double[]... expected) {
        List<double[]> boxes = boxes(type);
        assertEquals(expected.length, boxes.size(), "boxes of type " + type);
        for (int i = 0; i < expected.length; i++) assertArrayEquals(expected[i], boxes.get(i), 1.0E-5D, "type " + type + " box " + i);
    }

    private static double[] box(double... b) {
        return b;
    }

    @Test
    void aWallIsABarAndAPost() {
        drawn(32, box(-0.5, -0.5, -0.1875, 0.5, 0.3125, 0.1875), box(-0.25, -0.5, -0.25, 0.25, 0.5, 0.25));
    }

    @Test
    void aFenceGateIsTwoPostsAndABoard() {
        drawn(21, box(-0.0625, -0.2, -0.5, 0.0625, 0.5, -0.375), box(-0.0625, -0.2, 0.375, 0.0625, 0.5, 0.5), box(-0.0625, 0, -0.5, 0.0625, 0.4375, 0.5));
    }

    @Test
    void aFenceIsTwoPostsAndTwoRails() {
        drawn(11, box(-0.125, -0.5, -0.5, 0.125, 0.5, -0.25), box(-0.125, -0.5, 0.25, 0.125, 0.5, 0.5),
                box(-0.0625, 0.3125, -0.625, 0.0625, 0.4375, 0.625), box(-0.0625, -0.1875, -0.625, 0.0625, -0.0625, 0.625));
    }

    @Test
    void stairsAreAHighAndALowHalf() {
        drawn(10, box(-0.5, -0.5, -0.5, 0.5, 0.5, 0), box(-0.5, -0.5, 0, 0.5, 0, 0.5));
    }

    @Test
    void aCubeStaysACube() {
        for (int type : new int[] {0, 16, 26, 31, 39}) drawn(type, box(-0.5, -0.5, -0.5, 0.5, 0.5, 0.5));
    }

    @Test
    void aCactusHasItsSidesAPixelInside() {
        RenderContext.Capture capture = RenderContext.beginCapture();
        try {
            new RenderBlocks().renderBlockAsItem(new Shaped(13), 0, 1.0F);
            assertEquals(6, capture.size());
            assertEquals(-0.4375D, capture.get(2, 0, 2), 1.0E-5D);
            assertEquals(0.4375D, capture.get(3, 0, 2), 1.0E-5D);
            assertEquals(-0.4375D, capture.get(4, 0, 0), 1.0E-5D);
            assertEquals(0.4375D, capture.get(5, 0, 0), 1.0E-5D);
        } finally {
            Tessellator.mcc$get$instance().mcc$reset();
            RenderContext.endCapture();
        }
    }

    @Test
    void plantsAreCrossedAndWhatHadNoItemShapeDrawsNothing() {
        RenderContext.Capture capture = RenderContext.beginCapture();
        try {
            new RenderBlocks().renderBlockAsItem(new Shaped(1), 0, 1.0F);
            assertEquals(4, capture.size());
        } finally {
            Tessellator.mcc$get$instance().mcc$reset();
            RenderContext.endCapture();
        }
        for (int type : new int[] {7, 9, 18, 20}) drawn(type);
    }

    /** Per face: the side and metadata its icon was asked with, and its colour as 0xAARRGGBB. */
    private static List<String> facesOf(Block block, int meta, float brightness) {
        List<String> asked = new ArrayList<>();
        RenderContext.Capture capture = RenderContext.beginCapture();
        try {
            new RenderBlocks() {
                @Override
                public IIcon getBlockIconFromSideAndMetadata(Block b, int side, int m) {
                    asked.add(side + ":" + m);
                    return ICON;
                }
            }.renderBlockAsItem(block, meta, brightness);
            assertEquals(6, capture.size());
            for (int side = 0; side < 6; side++) asked.set(side, asked.get(side) + ":" + Long.toHexString((long) capture.get(side, 0, 5)));
            return asked;
        } finally {
            Tessellator.mcc$get$instance().mcc$reset();
            RenderContext.endCapture();
            RenderContext.color(1, 1, 1, 1);
        }
    }

    @Test
    void onlyTheTopOfAGrassBlockIsTinted() {
        Block grass = legacyconnector.v1_7_10.net.minecraft.init.Blocks.grass;
        String top = Integer.toHexString(0xFF000000 | grass.getRenderColor(0));
        assertEquals(List.of("0:0:ffffffff", "1:0:" + top, "2:0:ffffffff", "3:0:ffffffff", "4:0:ffffffff", "5:0:ffffffff"), facesOf(grass, 0, 1.0F));
    }

    @Test
    void theseThreeFaceSouthWhateverTheirDamage() {
        for (Block block : new Block[] {legacyconnector.v1_7_10.net.minecraft.init.Blocks.dispenser, legacyconnector.v1_7_10.net.minecraft.init.Blocks.dropper,
                legacyconnector.v1_7_10.net.minecraft.init.Blocks.furnace})
            assertEquals(List.of("0:3:ffffffff", "1:3:ffffffff", "2:3:ffffffff", "3:3:ffffffff", "4:3:ffffffff", "5:3:ffffffff"), facesOf(block, 0, 1.0F));
        assertEquals("0:2:ffffffff", facesOf(legacyconnector.v1_7_10.net.minecraft.init.Blocks.lit_furnace, 2, 1.0F).getFirst());
    }

    @Test
    void vanillaBlocksShowTheirFrontsByMetadata() {
        assertIcons("crafting_table", 0, "planks_oak", "crafting_table_top", "crafting_table_front", "crafting_table_side", "crafting_table_front", "crafting_table_side");
        assertIcons("furnace", 3, "furnace_top", "furnace_top", "furnace_side", "furnace_front_off", "furnace_side", "furnace_side");
        assertIcons("lit_furnace", 2, "furnace_top", "furnace_top", "furnace_front_on", "furnace_side", "furnace_side", "furnace_side");
        assertIcons("pumpkin", 0, "pumpkin_top", "pumpkin_top", "pumpkin_side", "pumpkin_face_off", "pumpkin_side", "pumpkin_side");
        assertIcons("lit_pumpkin", 3, "pumpkin_top", "pumpkin_top", "pumpkin_side", "pumpkin_side", "pumpkin_side", "pumpkin_face_on");
        assertIcons("sandstone", 1, "sandstone_top", "sandstone_top", "sandstone_carved", "sandstone_carved", "sandstone_carved", "sandstone_carved");
        assertIcons("quartz_block", 1, "quartz_block_chiseled_top", "quartz_block_chiseled_top", "quartz_block_chiseled", "quartz_block_chiseled", "quartz_block_chiseled",
                "quartz_block_chiseled");
        assertIcons("quartz_block", 3, "quartz_block_lines", "quartz_block_lines", "quartz_block_lines", "quartz_block_lines", "quartz_block_lines_top", "quartz_block_lines_top");
    }

    /** 1.4.7's BlockFurnace (tile 45) answered by side alone: 62 for top and bottom, 44 for side 3, else 45, lit or not. */
    @Test
    void minecraft147AsksAFurnaceBySideAlone() {
        for (Block block : new Block[] {legacyconnector.v1_7_10.net.minecraft.init.Blocks.furnace, legacyconnector.v1_7_10.net.minecraft.init.Blocks.lit_furnace}) {
            int[] tiles = {62, 62, 45, 44, 45, 45};
            for (int side = 0; side < 6; side++) {
                assertEquals(tiles[side], org.kylebeep.legacyconnector.v1_6_4.bridge.Redirects147.blockTextureFromSide(block, side), "side " + side);
                for (int meta = 0; meta < 6; meta++) assertEquals(tiles[side], block.getBlockTextureFromSideAndMetadata(side, meta), "side " + side + " metadata " + meta);
            }
        }
    }

    private static void assertIcons(String block, int meta, String... sides) {
        for (int side = 0; side < 6; side++)
            assertEquals(sides[side], org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaIcons.name(block, side, meta), block + ":" + meta + " side " + side);
    }
}
