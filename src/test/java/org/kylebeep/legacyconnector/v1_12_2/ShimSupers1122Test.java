package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * A 1.12.2 mixin may add methods to a shim class (LegacyMixinConfigs). They cannot replace a method of the 1.21.1 game, as one added to a game class of a
 * mod hosted in place could, because no shim class the mod can name extends a game class. This keeps it so.
 */
class ShimSupers1122Test {
    private static final Pattern GAME_SUPER = Pattern.compile("\\b(?:class|interface)\\s+\\w+[^{;]*?\\b(?:extends|implements)\\b[^{;]*?[\\s,]net\\.(?:minecraft|neoforged)\\.");

    @Test
    void noShimClassAModCanNameExtendsAGameClass() throws Exception {
        List<String> found = new ArrayList<>();
        try (var files = Files.walk(Path.of("src/main/java/legacyconnector/v1_12_2"))) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String text = Files.readString(p).replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
                var m = GAME_SUPER.matcher(text);
                while (m.find()) {
                    String before = text.substring(text.lastIndexOf('\n', m.start()) + 1, m.start());
                    if (!before.contains("private")) found.add(p.getFileName() + ": " + m.group());
                }
            }
        }
        assertEquals(List.of(), found);
    }
}
