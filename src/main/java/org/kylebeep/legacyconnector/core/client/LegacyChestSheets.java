package org.kylebeep.legacyconnector.core.client;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import org.slf4j.LoggerFactory;

/**
 * The chest pictures in the layout of 1.14.4 and older. 1.15 turned the chest model over: on today's pictures every side is upside down, front and
 * back have changed places and so have the inside and the outside of the lid, and the double chest is two pictures ({@code normal_left},
 * {@code normal_right}). A mod that draws the old chest model with the game's picture (chest items, crates, mimics) showed the lock at the back, and
 * a double chest the missing texture.
 *
 * <p>The double chests are served under their old names. The single ones still exist under the same name in the new layout, so the old layout has
 * a name of its own ({@link #SINGLE}); the texture lookups of 1.12.2 and older ask for that one.
 */
public final class LegacyChestSheets {
    /** Folder of the single chests in the old layout, under {@code textures/}; outside {@code entity/chest/}, which is the game's chest atlas. */
    public static final String SINGLE = "entity/legacy_chest/";
    static final List<String> SINGLES = List.of("normal", "trapped", "christmas", "ender");
    static final List<String> DOUBLES = List.of("normal", "trapped", "christmas");
    /** The boxes of a chest picture: u, v, height, depth (the width is the chest's, or 2 for the lock). */
    private static final int[][] BOXES = {{0, 0, 5, 14}, {0, 19, 10, 14}, {0, 0, 4, 1}};

    private LegacyChestSheets() {}

    static void contribute(Map<String, Supplier<byte[]>> out) {
        for (String name : SINGLES) {
            out.putIfAbsent(LegacySplitSheets.file(SINGLE + name), () -> sheet(name, false));
        }
        for (String name : DOUBLES) {
            out.putIfAbsent(LegacySplitSheets.file("entity/chest/" + name + "_double"), () -> sheet(name, true));
        }
    }

    private static byte[] sheet(String name, boolean wide) {
        try {
            return compose(name, wide, LegacyGuiIcons::texture);
        } catch (IOException | RuntimeException e) {
            LoggerFactory.getLogger("LegacyConnector/Textures").warn("The old {} chest texture could not be put together", name, e);
            throw new java.io.UncheckedIOException(e instanceof IOException io ? io : new IOException(e));
        }
    }

    /** The old picture, at the resolution of today's (a high resolution pack keeps its own). */
    static byte[] compose(String name, boolean wide, Function<String, byte[]> read) throws IOException {
        BufferedImage left = image(read, "entity/chest/" + name + (wide ? "_left" : ""));
        BufferedImage right = wide ? image(read, "entity/chest/" + name + "_right") : left;
        int scale = Math.max(1, left.getWidth() / 64);
        BufferedImage out = new BufferedImage((wide ? 128 : 64) * scale, 64 * scale, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < BOXES.length; i++) {
            int u = BOXES[i][0], v = BOXES[i][1], h = BOXES[i][2], d = BOXES[i][3];
            boolean lock = i == 2;
            // the old picture's left half is today's right chest, seen from the front
            if (!wide) box(left, left, out, scale, u, v, lock ? 2 : 14, h, d, false);
            else box(right, left, out, scale, u, v, lock ? 2 : 30, h, d, true);
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(out, "png", bytes);
        return bytes.toByteArray();
    }

    private static BufferedImage image(Function<String, byte[]> read, String path) throws IOException {
        byte[] png = read.apply(path);
        BufferedImage image = png == null ? null : ImageIO.read(new ByteArrayInputStream(png));
        if (image == null) throw new java.io.FileNotFoundException(LegacySplitSheets.file(path));
        return image;
    }

    /** One box of the old picture, {@code w} wide: from two boxes of half the width ({@code first} is the old front's left half), or from one. */
    private static void box(BufferedImage first, BufferedImage second, BufferedImage out, int s, int u, int v, int w, int h, int d, boolean halves) {
        int n = halves ? w / 2 : w; // width of a box on today's picture
        for (int half = 0; half < (halves ? 2 : 1); half++) {
            BufferedImage in = half == 0 ? first : second;
            BufferedImage behind = half == 0 ? second : first; // the back is seen from the other side
            int x = half * n;
            face(in, u + d + n, v, out, u + d + x, v, n, d, s, false);
            face(in, u + d, v, out, u + d + w + x, v, n, d, s, false);
            face(in, u + d + n + d, v + d, out, u + d + x, v + d, n, h, s, true);
            face(halves ? behind : in, u + d, v + d, out, u + d + w + d + x, v + d, n, h, s, true);
        }
        face(first, u, v + d, out, u, v + d, d, h, s, true);
        face(second, u + d + n, v + d, out, u + d + w, v + d, d, h, s, true);
    }

    /** A face upside down, and with {@code turn} also mirrored (turned by 180 degrees). */
    private static void face(BufferedImage in, int fromX, int fromY, BufferedImage out, int toX, int toY, int w, int h, int s, boolean turn) {
        for (int y = 0; y < h * s; y++) {
            for (int x = 0; x < w * s; x++) {
                int argb = in.getRGB(fromX * s + (turn ? w * s - 1 - x : x), fromY * s + h * s - 1 - y);
                if (argb >>> 24 != 0) out.setRGB(toX * s + x, toY * s + y, argb);
            }
        }
    }
}
