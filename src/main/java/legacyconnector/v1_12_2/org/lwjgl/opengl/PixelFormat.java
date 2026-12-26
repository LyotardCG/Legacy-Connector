package legacyconnector.v1_12_2.org.lwjgl.opengl;

/** LWJGL 2's description of the pixels a window is to have. The game's window has its own; this only keeps what a mod asked for. */
public final class PixelFormat {
    private int bpp, alpha, depth, stencil, samples, colorSamples, auxBuffers, accumBpp, accumAlpha;
    private boolean stereo, floatingPoint, floatingPointPacked, srgb;

    public PixelFormat() {
        this(0, 8, 0);
    }

    public PixelFormat(int alpha, int depth, int stencil) {
        this(alpha, depth, stencil, 0);
    }

    public PixelFormat(int alpha, int depth, int stencil, int samples) {
        this(0, alpha, depth, stencil, samples);
    }

    public PixelFormat(int bpp, int alpha, int depth, int stencil, int samples) {
        this(bpp, alpha, depth, stencil, samples, 0, 0, 0, false);
    }

    public PixelFormat(int bpp, int alpha, int depth, int stencil, int samples, int auxBuffers, int accumBpp, int accumAlpha, boolean stereo) {
        this(bpp, alpha, depth, stencil, samples, auxBuffers, accumBpp, accumAlpha, stereo, false);
    }

    public PixelFormat(int bpp, int alpha, int depth, int stencil, int samples, int auxBuffers, int accumBpp, int accumAlpha, boolean stereo,
            boolean floatingPoint) {
        this.bpp = bpp;
        this.alpha = alpha;
        this.depth = depth;
        this.stencil = stencil;
        this.samples = samples;
        this.auxBuffers = auxBuffers;
        this.accumBpp = accumBpp;
        this.accumAlpha = accumAlpha;
        this.stereo = stereo;
        this.floatingPoint = floatingPoint;
    }

    private PixelFormat copy() {
        PixelFormat out = new PixelFormat(bpp, alpha, depth, stencil, samples, auxBuffers, accumBpp, accumAlpha, stereo, floatingPoint);
        out.colorSamples = colorSamples;
        out.floatingPointPacked = floatingPointPacked;
        out.srgb = srgb;
        return out;
    }

    private static int notNegative(int value, String what) {
        if (value < 0) throw new IllegalArgumentException("Invalid number of " + what + " specified: " + value);
        return value;
    }

    public int getBitsPerPixel() {
        return bpp;
    }

    public PixelFormat withBitsPerPixel(int value) {
        notNegative(value, "bits per pixel");
        PixelFormat out = copy();
        out.bpp = value;
        return out;
    }

    public int getAlphaBits() {
        return alpha;
    }

    public PixelFormat withAlphaBits(int value) {
        notNegative(value, "alpha bits");
        PixelFormat out = copy();
        out.alpha = value;
        return out;
    }

    public int getDepthBits() {
        return depth;
    }

    public PixelFormat withDepthBits(int value) {
        notNegative(value, "depth bits");
        PixelFormat out = copy();
        out.depth = value;
        return out;
    }

    public int getStencilBits() {
        return stencil;
    }

    public PixelFormat withStencilBits(int value) {
        notNegative(value, "stencil bits");
        PixelFormat out = copy();
        out.stencil = value;
        return out;
    }

    public int getSamples() {
        return samples;
    }

    public PixelFormat withSamples(int value) {
        notNegative(value, "samples");
        PixelFormat out = copy();
        out.samples = value;
        return out;
    }

    public PixelFormat withCoverageSamples(int colorSamples) {
        return withCoverageSamples(colorSamples, samples);
    }

    public PixelFormat withCoverageSamples(int colorSamples, int coverageSamples) {
        if (coverageSamples < 0 || colorSamples < 0 || coverageSamples == 0 && colorSamples > 0 || coverageSamples < colorSamples) {
            throw new IllegalArgumentException("Invalid number of coverage samples specified: " + coverageSamples + " - " + colorSamples);
        }
        PixelFormat out = copy();
        out.samples = coverageSamples;
        out.colorSamples = colorSamples;
        return out;
    }

    public int getAuxBuffers() {
        return auxBuffers;
    }

    public PixelFormat withAuxBuffers(int value) {
        notNegative(value, "auxiliary buffers");
        PixelFormat out = copy();
        out.auxBuffers = value;
        return out;
    }

    public int getAccumulationBitsPerPixel() {
        return accumBpp;
    }

    public PixelFormat withAccumulationBitsPerPixel(int value) {
        notNegative(value, "bits per pixel in the accumulation buffer");
        PixelFormat out = copy();
        out.accumBpp = value;
        return out;
    }

    public int getAccumulationAlpha() {
        return accumAlpha;
    }

    public PixelFormat withAccumulationAlpha(int value) {
        notNegative(value, "alpha bits in the accumulation buffer");
        PixelFormat out = copy();
        out.accumAlpha = value;
        return out;
    }

    public boolean isStereo() {
        return stereo;
    }

    public PixelFormat withStereo(boolean value) {
        PixelFormat out = copy();
        out.stereo = value;
        return out;
    }

    public boolean isFloatingPoint() {
        return floatingPoint;
    }

    public PixelFormat withFloatingPoint(boolean value) {
        PixelFormat out = copy();
        out.floatingPoint = value;
        if (value) out.floatingPointPacked = false;
        return out;
    }

    public PixelFormat withFloatingPointPacked(boolean value) {
        PixelFormat out = copy();
        out.floatingPointPacked = value;
        if (value) out.floatingPoint = false;
        return out;
    }

    public boolean isSRGB() {
        return srgb;
    }

    public PixelFormat withSRGB(boolean value) {
        PixelFormat out = copy();
        out.srgb = value;
        return out;
    }
}
