package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Every handler the check looks for is a method of a hook mixin naming that class: a renamed one was reported as missing in users' logs. */
class CoremodMixinCheck1122Test {
    @Test
    void listedHandlersExistInTheMixins() throws IOException {
        List<String> mixins = new ArrayList<>();
        try (var files = Files.walk(Path.of("src/main/java/org/kylebeep/legacyconnector"))) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".java"))::iterator) {
                String text = Files.readString(p);
                if (text.contains("@Mixin(")) mixins.add(text);
            }
        }
        assertFalse(mixins.isEmpty());
        List<String> stale = new ArrayList<>();
        for (String[] entries : List.of(CoremodMixinCheck1122.COMMON, CoremodMixinCheck1122.CLIENT)) {
            for (String entry : entries) {
                String target = entry.substring(0, entry.indexOf('='));
                Pattern named = Pattern.compile("\\b" + target.substring(Math.max(target.lastIndexOf('.'), target.lastIndexOf('$')) + 1) + "\\b");
                for (String handler : entry.substring(entry.indexOf('=') + 1).split(",")) {
                    Pattern declared = Pattern.compile("[\\w>\\]] " + Pattern.quote(handler) + "\\s*\\(");
                    if (mixins.stream().noneMatch(m -> declared.matcher(m).find() && named.matcher(m).find())) stale.add(target + "=" + handler);
                }
            }
        }
        assertEquals(List.of(), stale);
    }
}
