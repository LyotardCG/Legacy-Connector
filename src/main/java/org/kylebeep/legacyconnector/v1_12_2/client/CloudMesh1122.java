package org.kylebeep.legacyconnector.v1_12_2.client;

/**
 * The faces of 1.12.2's clouds around the camera, as RenderGlobal.renderClouds and renderCloudsFancy made them: a sheet of 512 blocks to a side, or
 * eight by eight cells of eight cloud texels, four blocks thick, whose texel sides are only drawn where they can face the camera.
 */
public final class CloudMesh1122 {
    private CloudMesh1122() {}

    /** A corner: place, texture place, colour. */
    public interface Corners {
        void add(float x, float y, float z, float u, float v, float r, float g, float b);
    }

    private static final float FAST_TEXEL = 1.0F / 2048.0F, TEXEL = 1.0F / 256.0F, IN = 1.0F / 1024.0F;

    /** {@code drift}: the clouds' age in ticks; {@code height}: of the clouds over the camera, which is at x and z. */
    public static void fast(Corners out, double x, double z, double drift, float height, float r, float g, float b) {
        double at = x + drift * 0.03F;
        float u = (float) ((at - Math.floor(at / 2048.0) * 2048.0) * FAST_TEXEL), v = (float) ((z - Math.floor(z / 2048.0) * 2048.0) * FAST_TEXEL);
        for (int i = -256; i < 256; i += 32) {
            for (int k = -256; k < 256; k += 32) {
                out.add(i, height, k + 32, i * FAST_TEXEL + u, (k + 32) * FAST_TEXEL + v, r, g, b);
                out.add(i + 32, height, k + 32, (i + 32) * FAST_TEXEL + u, (k + 32) * FAST_TEXEL + v, r, g, b);
                out.add(i + 32, height, k, (i + 32) * FAST_TEXEL + u, k * FAST_TEXEL + v, r, g, b);
                out.add(i, height, k, i * FAST_TEXEL + u, k * FAST_TEXEL + v, r, g, b);
            }
        }
    }

    /** In units of twelve blocks along x and z. */
    public static void fancy(Corners out, double x, double z, double drift, float height, float r, float g, float b) {
        double atX = (x + drift * 0.03F) / 12.0, atZ = z / 12.0 + 0.33F;
        atX -= Math.floor(atX / 2048.0) * 2048.0;
        atZ -= Math.floor(atZ / 2048.0) * 2048.0;
        Cell c = new Cell(out, (float) Math.floor(atX) * TEXEL, (float) Math.floor(atZ) * TEXEL, (float) (atX - Math.floor(atX)), (float) (atZ - Math.floor(atZ)));
        float top = height + 4.0F;
        for (int i = -3; i <= 4; i++) {
            for (int k = -3; k <= 4; k++) {
                float cx = i * 8, cz = k * 8;
                if (height > -5.0F) {
                    c.colour(r * 0.7F, g * 0.7F, b * 0.7F);
                    c.flat(cx, cz, height);
                }
                if (height <= 5.0F) {
                    c.colour(r, g, b);
                    c.flat(cx, cz, top - IN);
                }
                c.colour(r * 0.9F, g * 0.9F, b * 0.9F);
                if (i > -1) for (int n = 0; n < 8; n++) c.sideX(cx + n, 0.0F, cz, height, top);
                if (i <= 1) for (int n = 0; n < 8; n++) c.sideX(cx + n, 1.0F - IN, cz, height, top);
                c.colour(r * 0.8F, g * 0.8F, b * 0.8F);
                if (k > -1) for (int n = 0; n < 8; n++) c.sideZ(cx, cz + n, 0.0F, height, top);
                if (k <= 1) for (int n = 0; n < 8; n++) c.sideZ(cx, cz + n, 1.0F - IN, height, top);
            }
        }
    }

    private static final class Cell {
        final Corners out;
        final float u, v, partX, partZ;
        float r, g, b;

        Cell(Corners out, float u, float v, float partX, float partZ) {
            this.out = out;
            this.u = u;
            this.v = v;
            this.partX = partX;
            this.partZ = partZ;
        }

        void colour(float r, float g, float b) {
            this.r = r;
            this.g = g;
            this.b = b;
        }

        private void corner(float x, float y, float z, float texX, float texZ) {
            out.add(x - partX, y, z - partZ, texX * TEXEL + u, texZ * TEXEL + v, r, g, b);
        }

        void flat(float x, float z, float y) {
            corner(x, y, z + 8, x, z + 8);
            corner(x + 8, y, z + 8, x + 8, z + 8);
            corner(x + 8, y, z, x + 8, z);
            corner(x, y, z, x, z);
        }

        void sideX(float x, float inner, float z, float low, float high) {
            corner(x + inner, low, z + 8, x + 0.5F, z + 8);
            corner(x + inner, high, z + 8, x + 0.5F, z + 8);
            corner(x + inner, high, z, x + 0.5F, z);
            corner(x + inner, low, z, x + 0.5F, z);
        }

        void sideZ(float x, float z, float inner, float low, float high) {
            corner(x, high, z + inner, x, z + 0.5F);
            corner(x + 8, high, z + inner, x + 8, z + 0.5F);
            corner(x + 8, low, z + inner, x + 8, z + 0.5F);
            corner(x, low, z + inner, x, z + 0.5F);
        }
    }
}
