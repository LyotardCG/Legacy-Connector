package legacyconnector.v1_7_10.codechicken.lib.lighting;

import legacyconnector.v1_7_10.codechicken.lib.colour.ColourRGBA;
import legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState;
import legacyconnector.v1_7_10.codechicken.lib.vec.BlockCoord;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;

/**
 * The light and the ambient occlusion around one block, sampled from the 27 blocks of its neighbourhood as they are needed. Each side has four corners, and a
 * corner is the average of the four blocks that meet there. Sides 0 to 5 are the block's surface (samples of the layer in front of it), 6 to 11 the same
 * directions inside the block (samples of its own layer), 12 the block itself. As a render operation it shades vertices by their light coordinate.
 */
public class LightMatrix implements CCRenderState.IVertexOperation {
    public static final int operationIndex = CCRenderState.registerOperation();

    /** The shading of each side without ambient occlusion. */
    public static final float[] sideao = {0.5F, 1.0F, 0.8F, 0.8F, 0.6F, 0.6F, 0.5F, 1.0F, 0.8F, 0.8F, 0.6F, 0.6F, 1.0F};
    /** The nine samples (index y * 9 + z * 3 + x in the neighbourhood) of each side, in rows across it. */
    public static final int[][] ssamplem = new int[13][9];
    /** The four of a side's nine samples that meet in each corner, the middle one last. */
    public static final int[][] qsamplem = {{0, 1, 3, 4}, {5, 1, 2, 4}, {6, 7, 3, 4}, {5, 7, 8, 4}};

    static {
        int[] step = {9, 3, 1}; // y, z, x: the axis of side s is s / 2
        for (int side = 0; side < 12; side++) {
            int axis = side % 6 / 2;
            int layer = side >= 6 ? 1 : side % 2 * 2;
            // rows and columns run over the other two axes: z and x, x and y, z and y... in the order the light coordinates count them
            int rows = axis == 0 ? step[1] : axis == 1 ? step[2] : step[0];
            int columns = axis == 0 ? step[2] : axis == 1 ? step[0] : step[1];
            for (int i = 0; i < 9; i++) ssamplem[side][i] = layer * step[axis] + i / 3 * rows + i % 3 * columns;
        }
        java.util.Arrays.fill(ssamplem[12], 13);
    }

    /** Bit s: side s is computed. */
    public int computed;
    public float[][] ao = new float[13][4];
    public int[][] brightness = new int[13][4];
    public IBlockAccess access;
    public BlockCoord pos = new BlockCoord();
    private int sampled;
    private final float[] aSamples = new float[27];
    private final int[] bSamples = new int[27];

    /** Looks at this block from now on. */
    public void locate(IBlockAccess world, int x, int y, int z) {
        access = world;
        pos.set(x, y, z);
        computed = 0;
        sampled = 0;
    }

    /** Reads one block of the neighbourhood (index y * 9 + z * 3 + x), once. */
    public void sample(int i) {
        if ((sampled & 1 << i) != 0) return;
        sampled |= 1 << i;
        int x = pos.x + i % 3 - 1;
        int y = pos.y + i / 9 - 1;
        int z = pos.z + i / 3 % 3 - 1;
        Block block = access.getBlock(x, y, z);
        bSamples[i] = access.getLightBrightnessForSkyBlocks(x, y, z, block.getLightValue(access, x, y, z));
        aSamples[i] = block.getAmbientOcclusionLightValue();
    }

    public int[] brightness(int side) {
        sideSample(side);
        return brightness[side];
    }

    public float[] ao(int side) {
        sideSample(side);
        return ao[side];
    }

    public void sideSample(int side) {
        if ((computed & 1 << side) != 0) return;
        computed |= 1 << side;
        int[] samples = ssamplem[side];
        boolean smooth = Minecraft.isAmbientOcclusionEnabled();
        for (int corner = 0; corner < 4; corner++) {
            int[] q = qsamplem[corner];
            int a = samples[smooth ? q[0] : 4];
            int b = samples[smooth ? q[1] : 4];
            int c = samples[smooth ? q[2] : 4];
            int d = samples[smooth ? q[3] : 4];
            sample(a);
            sample(b);
            sample(c);
            sample(d);
            ao[side][corner] = interpAO(aSamples[a], aSamples[b], aSamples[c], aSamples[d]) * sideao[side];
            brightness[side][corner] = interpBrightness(bSamples[a], bSamples[b], bSamples[c], bSamples[d]);
        }
    }

    public static float interpAO(float a, float b, float c, float d) {
        return (a + b + c + d) / 4;
    }

    /** The mean of packed sky and block light; a sample without any light (inside an opaque block) counts as the last one. */
    public static int interpBrightness(int a, int b, int c, int d) {
        return (a == 0 ? d : a) + (b == 0 ? d : b) + (c == 0 ? d : c) + d >> 2 & 0xFF00FF;
    }

    @Override
    public boolean load() {
        if (!CCRenderState.computeLighting) return false;
        CCRenderState.pipeline.addDependency(CCRenderState.colourAttrib);
        CCRenderState.pipeline.addDependency(CCRenderState.lightCoordAttrib);
        return true;
    }

    @Override
    public void operate() {
        LC lc = CCRenderState.lc;
        float[] a = ao(lc.side);
        CCRenderState.setColour(ColourRGBA.multiplyC(CCRenderState.colour, a[0] * lc.fa + a[1] * lc.fb + a[2] * lc.fc + a[3] * lc.fd));
        int[] b = brightness(lc.side);
        CCRenderState.setBrightness((int) (b[0] * lc.fa + b[1] * lc.fb + b[2] * lc.fc + b[3] * lc.fd) & 0xFF00FF);
    }

    @Override
    public int operationID() {
        return operationIndex;
    }
}
