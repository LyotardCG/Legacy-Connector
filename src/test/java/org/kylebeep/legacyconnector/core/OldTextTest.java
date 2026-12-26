package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** A mod name with a colour code, in a file that is no UTF-8. */
class OldTextTest {
    private static final String INFO = "[{\"modid\":\"ModGeochests\",\"name\":\"\u00a7aGeochests\"}]";

    @Test
    void theColourCodeSurvivesBothEncodings() {
        for (Charset charset : new Charset[] {StandardCharsets.UTF_8, Charset.forName("windows-1252")}) {
            byte[] bytes = INFO.getBytes(charset);
            assertEquals(INFO, OldText.decode(bytes));
            assertEquals("\u00a7aGeochests", legacyconnector.v1_7_10.cpw.mods.fml.common.MetadataCollection.from(new ByteArrayInputStream(bytes), "x")
                    .getMetadataForId("ModGeochests", Map.of()).name);
            assertEquals("\u00a7aGeochests", legacyconnector.v1_12_2.net.minecraftforge.fml.common.MetadataCollection.from(new ByteArrayInputStream(bytes), "x")
                    .getMetadataForId("ModGeochests", Map.of()).name);
        }
    }
}
