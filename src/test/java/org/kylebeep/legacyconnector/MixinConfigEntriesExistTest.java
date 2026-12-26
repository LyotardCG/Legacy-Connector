package org.kylebeep.legacyconnector;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** A mixin config that names a class the tree does not have stops the game at startup; cherry-picks and merges of the configs can leave one behind. */
class MixinConfigEntriesExistTest {
    private static final Pattern MIXIN = Pattern.compile("^@Mixin\\(", Pattern.MULTILINE);

    @Test
    void everyListedMixinHasASourceFile() throws IOException {
        Path resources = Path.of("src/main/resources");
        List<String> missing = new ArrayList<>();
        try (Stream<Path> files = Files.list(resources)) {
            for (Path config : files.filter(p -> p.getFileName().toString().endsWith(".mixins.json")).toList()) {
                JsonObject json = JsonParser.parseString(Files.readString(config)).getAsJsonObject();
                String pkg = json.get("package").getAsString().replace('.', '/');
                for (String key : List.of("mixins", "client", "server")) {
                    if (!json.has(key)) continue;
                    JsonArray list = json.getAsJsonArray(key);
                    for (var entry : list) {
                        Path source = Path.of("src/main/java", pkg, entry.getAsString().replace('.', '/') + ".java");
                        if (!Files.exists(source)) missing.add(config.getFileName() + ": " + entry.getAsString());
                    }
                }
            }
        }
        assertTrue(missing.isEmpty(), "mixin configs list classes without source: " + missing);
    }

    /** The converse: a merge that drops an entry leaves the class in the tree, where nothing applies it any more. */
    @Test
    void everyMixinOfAConfigsPackageIsListed() throws IOException {
        Set<String> listed = new HashSet<>();
        Set<String> packages = new HashSet<>();
        try (Stream<Path> files = Files.list(Path.of("src/main/resources"))) {
            for (Path config : files.filter(p -> p.getFileName().toString().endsWith(".mixins.json")).toList()) {
                JsonObject json = JsonParser.parseString(Files.readString(config)).getAsJsonObject();
                String pkg = json.get("package").getAsString();
                packages.add(pkg);
                // the last list is LegacyMixinPlugin.GUARDED's: mixins the plugin adds itself
                for (String key : List.of("mixins", "client", "server", "legacyconnector_guarded")) {
                    if (json.has(key)) for (var entry : json.getAsJsonArray(key)) listed.add(pkg + "." + entry.getAsString());
                }
            }
        }
        List<String> forgotten = new ArrayList<>();
        Path root = Path.of("src/main/java");
        for (String pkg : packages) {
            try (Stream<Path> files = Files.walk(root.resolve(pkg.replace('.', '/')))) {
                for (Path source : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                    String name = root.relativize(source).toString().replace('\\', '/').replace('/', '.');
                    name = name.substring(0, name.length() - ".java".length());
                    if (!listed.contains(name) && MIXIN.matcher(Files.readString(source)).find()) forgotten.add(name);
                }
            }
        }
        assertTrue(forgotten.isEmpty(), "mixins no config lists: " + forgotten);
    }
}
