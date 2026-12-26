package org.kylebeep.legacyconnector.v1_7_10.client;

/** The boxes 1.7.10's {@code RenderBlocks.renderBlockAsItem} drew for vanilla render types that are not one cube: {x1, y1, z1, x2, y2, z2}. */
public final class ItemBlockShapes {
    private static final double[][] STAIRS = {{0, 0, 0, 1, 1, 0.5}, {0, 0, 0.5, 1, 0.5, 1}};
    private static final double[][] FENCE = {
            {0.375, 0, 0, 0.625, 1, 0.25}, {0.375, 0, 0.75, 0.625, 1, 1},
            {0.4375, 0.8125, -0.125, 0.5625, 0.9375, 1.125}, {0.4375, 0.3125, -0.125, 0.5625, 0.4375, 1.125}};
    private static final double[][] FENCE_GATE = {
            {0.4375, 0.3F, 0, 0.5625, 1, 0.125}, {0.4375, 0.3F, 0.875, 0.5625, 1, 1}, {0.4375, 0.5, 0, 0.5625, 0.9375, 1}};
    private static final double[][] WALL = {{0, 0, 0.3125, 1, 0.8125, 0.6875}, {0.25, 0, 0.25, 0.75, 1, 0.75}};
    private static final double[][] BEACON = {
            {0.125, 0, 0.125, 0.875, 0.1875, 0.875}, {0.1875, 0.1875, 0.1875, 0.8125, 0.875, 0.8125}, {0, 0, 0, 1, 1, 1}};
    private static final double[][] DRAGON_EGG = egg();

    private ItemBlockShapes() {}

    /** Drawn as the cube of the block's own item bounds. */
    public static boolean cube(int renderType) {
        return renderType == 0 || renderType == 31 || renderType == 39 || renderType == 16 || renderType == 26;
    }

    /** The boxes of a render type; null for a cube, a shape made of planes and a type 1.7.10 drew nothing for. */
    public static double[][] boxes(int renderType) {
        return switch (renderType) {
            case 10 -> STAIRS;
            case 11 -> FENCE;
            case 21 -> FENCE_GATE;
            case 27 -> DRAGON_EGG;
            case 32 -> WALL;
            case 34 -> BEACON;
            default -> null;
        };
    }

    /** Eight layers from the top down: half width and height in sixteenths. */
    private static double[][] egg() {
        int[][] layers = {{2, 1}, {3, 1}, {4, 1}, {5, 2}, {6, 3}, {7, 5}, {6, 2}, {3, 1}};
        double[][] boxes = new double[layers.length][];
        int top = 16;
        for (int i = 0; i < layers.length; i++) {
            double half = layers[i][0] / 16.0D;
            int bottom = top - layers[i][1];
            boxes[i] = new double[] {0.5D - half, bottom / 16.0D, 0.5D - half, 0.5D + half, top / 16.0D, 0.5D + half};
            top = bottom;
        }
        return boxes;
    }
}
