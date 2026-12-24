package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.io.IOException;
import java.io.InputStream;
import net.minecraft.util.PngInfo;

/**
 * 1.16's {@code PngSizeInfo} (Mojang: {@code PngInfo}): the size a PNG's header declares. 1.20 moved it to {@code net.minecraft.util.PngInfo}, a record
 * read with {@code fromStream}; this keeps 1.16's constructor (the name only labelled errors) and fields, and 1.19.2's (the name as a supplier; the
 * 1.19.2 class row points here too).
 */
public class PngInfo1165 {
    public final int width;
    public final int height;

    public PngInfo1165(String name, InputStream in) throws IOException {
        PngInfo info;
        try {
            info = PngInfo.fromStream(in);
        } catch (IOException e) {
            throw new IOException("Bad PNG file " + name + ": " + e.getMessage(), e);
        }
        this.width = info.width();
        this.height = info.height();
    }

    /** 1.19.2's constructor: the name came as a supplier. */
    public PngInfo1165(java.util.function.Supplier<String> name, InputStream in) throws IOException {
        this(name.get(), in);
    }
}
