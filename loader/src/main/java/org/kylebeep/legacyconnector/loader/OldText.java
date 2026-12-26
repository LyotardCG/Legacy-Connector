package org.kylebeep.legacyconnector.loader;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * Text files old Forge read in the computer's own encoding ({@code mcmod.info}: {@code new InputStreamReader(stream)} without a charset). Most are
 * UTF-8; one that is not was written on Windows, where a colour code is the single byte A7 ("\u00a7aGeochests").
 */
public final class OldText {
    private OldText() {}

    public static String decode(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            return new String(bytes, Charset.forName("windows-1252"));
        }
    }
}
