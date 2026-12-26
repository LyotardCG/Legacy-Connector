package legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The translations FML of 1.8.9 read from the mods' jars. */
class LanguageRegistryTest {
    @TempDir
    Path dir;

    @Test
    void theLangFilesOfAJar() throws Exception {
        Path jar = dir.resolve("mod.jar");
        try (var zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            zip.putNextEntry(new ZipEntry("assets/my/lang/en_US.lang"));
            zip.write("# a comment\nitem.a.name=A = b\n\nno sign\nhits=%d of %2$d\n".getBytes(StandardCharsets.UTF_8));
            zip.putNextEntry(new ZipEntry("assets/my/lang/more/de_DE.lang"));
            zip.write("item.a.name=\u00c4\n".getBytes(StandardCharsets.UTF_8));
            zip.putNextEntry(new ZipEntry("assets/my/texts/en_US.lang"));
            zip.write("other=1\n".getBytes(StandardCharsets.UTF_8));
        }
        Map<String, Map<String, String>> read = new HashMap<>();
        LanguageRegistry.mcc$readJar(jar.toFile(), read);
        assertEquals(Map.of("en_us", Map.of("item.a.name", "A = b", "hits", "%s of %2$s"), "de_de", Map.of("item.a.name", "\u00c4")), read);
    }
}
