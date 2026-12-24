package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * A Forge 1.16 mod id with - or . loads under its valid form (the loader's ModIdChars1201), but legacy code still asks for the original id:
 * {@code ModList.isLoaded("projectred-core")}, {@code getModContainerById}, {@code getModFileById} must find the mod under either.
 */
class DashedModIds1201Test {
    @Test
    void sameValidFormAsTheLoader() {
        // the loader's ModIdChars1201Test uses the same cases: both sides must agree, or the lookup misses
        assertEquals("projectred_core", ForgeApiTail1201.fmlId("projectred-core"));
        assertEquals("cb_multipart", ForgeApiTail1201.fmlId("cb_multipart"));
        assertEquals("a_b_c", ForgeApiTail1201.fmlId("A.b-c"));
        assertEquals(null, ForgeApiTail1201.fmlId(null));
        // an id no rewrite can make valid stays as it is (the lookup then answers what NeoForge answers)
        assertEquals("1bad", ForgeApiTail1201.fmlId("1bad"));
    }

    @Test
    void containerLookupIsRewritten() throws Exception {
        String rows = Files.readString(Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1/forge-call-rewrites.tsv"), StandardCharsets.UTF_8);
        assertTrue(rows.contains("net/neoforged/fml/ModList.isLoaded(Ljava/lang/String;)Z\tTail.modListIsLoaded"));
        assertTrue(rows.contains("net/neoforged/fml/ModList.getModContainerById(Ljava/lang/String;)Ljava/util/Optional;\tTail.modContainerById"));
        assertTrue(rows.contains("net/neoforged/fml/ModList.getModFileById(Ljava/lang/String;)Lnet/neoforged/neoforgespi/language/IModFileInfo;\tTail.modListFileById"));
    }
}
