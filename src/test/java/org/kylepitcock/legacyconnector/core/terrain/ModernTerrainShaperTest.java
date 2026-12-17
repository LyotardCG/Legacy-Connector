package org.kylepitcock.legacyconnector.core.terrain;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.world.gen.NoiseGeneratorOctaves;
import org.junit.jupiter.api.Test;

/**
 * The modern terrain against 1.7.10's height-noise algorithm (a reference copy of {@code ChunkProviderGenerate}'s terrain on the
 * shim's legacy noise): similar heights and roughness inside a biome, smaller height jumps across biome borders.
 */
class ModernTerrainShaperTest {
    private static final int CHUNKS = 8;
    private static final int N = CHUNKS * 16;

    /** Two biomes: a low one (x below the border) and a high, rough one. */
    private record Layout(float lowRoot, float lowVar, float highRoot, float highVar, int borderQuart) {
        float root(int qx) {
            return qx < borderQuart ? lowRoot : highRoot;
        }

        float var(int qx) {
            return qx < borderQuart ? lowVar : highVar;
        }

        boolean high(int blockX) {
            return Math.floorDiv(blockX, 4) >= borderQuart;
        }
    }

    // ------------------------------------------------------------------ 1.7.10 reference

    private static int[][] legacy(long seed, Layout layout) {
        Random rand = new Random(seed);
        NoiseGeneratorOctaves n1 = new NoiseGeneratorOctaves(rand, 16), n2 = new NoiseGeneratorOctaves(rand, 16), n3 = new NoiseGeneratorOctaves(rand, 8);
        new legacyconnector.v1_7_10.net.minecraft.world.gen.NoiseGeneratorPerlin(rand, 4);
        new NoiseGeneratorOctaves(rand, 10);
        NoiseGeneratorOctaves n6 = new NoiseGeneratorOctaves(rand, 16);
        float[] parabolic = new float[25];
        for (int j = -2; j <= 2; j++) for (int k = -2; k <= 2; k++) parabolic[j + 2 + (k + 2) * 5] = 10.0F / (float) Math.sqrt(j * j + k * k + 0.2F);
        int[][] h = new int[N][N];
        for (int cx = 0; cx < CHUNKS; cx++) {
            for (int cz = 0; cz < CHUNKS; cz++) {
                double[] noise6 = n6.generateNoiseOctaves(null, cx * 4, cz * 4, 5, 5, 200.0, 200.0, 0.5);
                double[] noise3 = n3.generateNoiseOctaves(null, cx * 4, 0, cz * 4, 5, 33, 5, 684.412 / 80.0, 684.412 / 160.0, 684.412 / 80.0);
                double[] noise1 = n1.generateNoiseOctaves(null, cx * 4, 0, cz * 4, 5, 33, 5, 684.412, 684.412, 684.412);
                double[] noise2 = n2.generateNoiseOctaves(null, cx * 4, 0, cz * 4, 5, 33, 5, 684.412, 684.412, 684.412);
                double[] field = new double[825];
                int l = 0, i1 = 0;
                for (int j1 = 0; j1 < 5; j1++) {
                    for (int k1 = 0; k1 < 5; k1++) {
                        float variation = 0, root = 0, weights = 0;
                        int centreQ = cx * 4 + j1;
                        float centreRoot = layout.root(centreQ);
                        for (int a = -2; a <= 2; a++) {
                            for (int b = -2; b <= 2; b++) {
                                float r = layout.root(centreQ + a), v = layout.var(centreQ + a);
                                float w = parabolic[a + 2 + (b + 2) * 5] / (r + 2.0F);
                                if (r > centreRoot) w /= 2.0F;
                                variation += v * w;
                                root += r * w;
                                weights += w;
                            }
                        }
                        variation /= weights;
                        root /= weights;
                        variation = variation * 0.9F + 0.1F;
                        root = (root * 4.0F - 1.0F) / 8.0F;
                        double d = noise6[i1++] / 8000.0;
                        if (d < 0.0) d = -d * 0.3;
                        d = d * 3.0 - 2.0;
                        if (d < 0.0) {
                            d /= 2.0;
                            if (d < -1.0) d = -1.0;
                            d /= 1.4;
                            d /= 2.0;
                        } else {
                            if (d > 1.0) d = 1.0;
                            d /= 8.0;
                        }
                        double r = (root + d * 0.2) * 8.5 / 8.0;
                        double centre = 8.5 + r * 4.0;
                        for (int j2 = 0; j2 < 33; j2++) {
                            double shape = (j2 - centre) * 12.0 * 128.0 / 256.0 / variation;
                            if (shape < 0.0) shape *= 4.0;
                            double lo = noise1[l] / 512.0, hi = noise2[l] / 512.0, sel = (noise3[l] / 10.0 + 1.0) / 2.0;
                            double v = (sel < 0.0 ? lo : sel > 1.0 ? hi : lo + (hi - lo) * sel) - shape;
                            if (j2 > 29) {
                                double t = (j2 - 29) / 3.0F;
                                v = v * (1.0 - t) + -10.0 * t;
                            }
                            field[l++] = v;
                        }
                    }
                }
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        int top = -1;
                        for (int y = 255; y >= 0 && top < 0; y--) {
                            int cy = Math.min(31, y >> 3);
                            double ty = (y & 7) / 8.0, tx = (x & 3) / 4.0, tz = (z & 3) / 4.0;
                            int ix = x >> 2, iz = z >> 2;
                            double[] c = new double[4];
                            int[][] corners = {{ix, iz}, {ix, iz + 1}, {ix + 1, iz}, {ix + 1, iz + 1}};
                            for (int k = 0; k < 4; k++) {
                                int base = (corners[k][0] * 5 + corners[k][1]) * 33;
                                c[k] = field[base + cy] + (field[base + cy + 1] - field[base + cy]) * ty;
                            }
                            double a = c[0] + (c[2] - c[0]) * tx, b = c[1] + (c[3] - c[1]) * tx;
                            if (a + (b - a) * tz > 0.0) top = y;
                        }
                        h[cx * 16 + x][cz * 16 + z] = top;
                    }
                }
            }
        }
        return h;
    }

    // ------------------------------------------------------------------ modern

    private static int[][] modern(long seed, Layout layout, double smear) {
        ModernTerrainShaper shaper = new ModernTerrainShaper(seed, (qx, qz, w, hh, root, var) -> {
            for (int z = 0; z < hh; z++) for (int x = 0; x < w; x++) {
                root[x + z * w] = layout.root(qx + x);
                var[x + z * w] = layout.var(qx + x);
            }
        }, smear);
        int[][] h = new int[N][N];
        byte[] mats = new byte[65536];
        for (int cx = 0; cx < CHUNKS; cx++) {
            for (int cz = 0; cz < CHUNKS; cz++) {
                shaper.fill(cx, cz, 63, true, mats);
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                    int top = -1;
                    for (int y = 255; y >= 0; y--) if (mats[(x * 16 + z) * 256 + y] == ModernTerrainShaper.SOLID) { top = y; break; }
                    h[cx * 16 + x][cz * 16 + z] = top;
                }
            }
        }
        return h;
    }

    // ------------------------------------------------------------------ metrics

    /** {mean height, sd, mean jump inside the low biome, mean jump across the border, p95 jump across the border, max border jump}. */
    private static double[] metrics(int[][] h, Layout layout) {
        double sum = 0, sum2 = 0, inner = 0, border = 0;
        int n = 0, ni = 0;
        java.util.List<Integer> b = new java.util.ArrayList<>();
        for (int x = 0; x < N; x++) {
            for (int z = 0; z < N; z++) {
                sum += h[x][z];
                sum2 += (double) h[x][z] * h[x][z];
                n++;
                if (z + 1 < N && !layout.high(x)) {
                    inner += Math.abs(h[x][z] - h[x][z + 1]);
                    ni++;
                }
                if (x + 1 < N && layout.high(x) != layout.high(x + 1)) b.add(Math.abs(h[x][z] - h[x + 1][z]));
            }
        }
        // the border band: height change over the 12 columns around the border, per column of it
        for (int z = 0; z < N; z++) {
            int bx = layout.borderQuart() * 4;
            if (bx - 6 >= 0 && bx + 6 < N) border += Math.abs(h[bx + 5][z] - h[bx - 6][z]);
        }
        double mean = sum / n;
        int[] a = b.stream().mapToInt(Integer::intValue).sorted().toArray();
        double bm = a.length == 0 ? 0 : java.util.Arrays.stream(a).average().orElse(0);
        return new double[] {mean, Math.sqrt(sum2 / n - mean * mean), inner / ni, bm, a.length == 0 ? 0 : a[(int) (a.length * 0.95)], a.length == 0 ? 0 : a[a.length - 1],
                border / N};
    }

    private static String fmt(double[] m) {
        return String.format(java.util.Locale.ROOT, "mean %.1f sd %.1f, inner jump %.2f, border jump mean %.2f p95 %.0f max %.0f", m[0], m[1], m[2], m[3], m[4], m[5]);
    }

    /** Metrics averaged over three seeds: {legacy, modern}. */
    private static double[][] averaged(Layout layout) {
        double[] legacy = new double[7], modern = new double[7];
        for (long seed = 1; seed <= 3; seed++) {
            double[] l = metrics(legacy(seed, layout), layout), m = metrics(modern(seed, layout, ModernTerrainShaper.SMEAR), layout);
            for (int i = 0; i < 7; i++) {
                legacy[i] += l[i] / 3;
                modern[i] += m[i] / 3;
            }
        }
        return new double[][] {legacy, modern};
    }

    @Test
    void flatBiomeMatchesLegacyHeightAndRoughness() {
        Layout plains = new Layout(0.125F, 0.05F, 0.125F, 0.05F, 1 << 20);
        double[][] r = averaged(plains);
        System.out.println("plains legacy: " + fmt(r[0]) + "; modern: " + fmt(r[1]));
        assertTrue(Math.abs(r[0][0] - r[1][0]) < 4.0, "mean height");
        assertTrue(r[1][2] > r[0][2] * 0.6 && r[1][2] < r[0][2] * 1.5, "roughness");
    }

    @Test
    void roughBiomeMatchesLegacyRelief() {
        Layout rough = new Layout(0.45F, 0.8F, 0.45F, 0.8F, 1 << 20);
        double[][] r = averaged(rough);
        System.out.println("rough legacy: " + fmt(r[0]) + "; modern: " + fmt(r[1]));
        assertTrue(Math.abs(r[0][0] - r[1][0]) < 5.0, "mean height");
        assertTrue(r[1][1] > r[0][1] * 0.75 && r[1][1] < r[0][1] * 1.25, "relief");
        assertTrue(r[1][2] > r[0][2] * 0.6 && r[1][2] < r[0][2] * 1.5, "roughness");
    }

    @Test
    void biomeBorderJumpsShrink() {
        Layout hills = new Layout(0.1F, 0.2F, 1.0F, 0.5F, 16);
        double[][] r = averaged(hills);
        double[] legacy = r[0], modern = r[1];
        System.out.println("border legacy: " + fmt(legacy) + "\nborder modern: " + fmt(modern));
        assertTrue(modern[3] < legacy[3], "mean border jump");
        assertTrue(modern[4] <= legacy[4], "p95 border jump");
        assertTrue(modern[5] < legacy[5], "max border jump");
    }
}
