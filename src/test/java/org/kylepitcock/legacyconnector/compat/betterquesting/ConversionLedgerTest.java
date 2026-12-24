package org.kylepitcock.legacyconnector.compat.betterquesting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConversionLedgerTest {
    private static final String OLD = "config/ftbquests/quests/chapters/old.snbt", SCRIPT = "kubejs/startup_scripts/legacyconnector_bq_task_groups.js";

    @Test
    void aChangedBookReplacesEveryFileOfTheLastConversion(@TempDir Path game) throws IOException {
        Map<String, String> first = new LinkedHashMap<>();
        first.put(OLD, "1");
        first.put(SCRIPT, "2");
        first.put("config/legacyconnector/betterquesting-unresolved.tsv", "3");
        ConversionLedger.write(game, "hash-of-the-1st", first);
        assertEquals(ConversionLedger.Action.UNCHANGED, ConversionLedger.decide(game, "hash-of-the-1st").action());
        assertEquals(ConversionLedger.Action.WRITE, ConversionLedger.decide(game, "hash-of-the-2nd").action());
        ConversionLedger.write(game, "hash-of-the-2nd", Map.of("config/ftbquests/quests/chapters/new.snbt", "4"));
        assertFalse(Files.exists(game.resolve(OLD)));
        assertFalse(Files.exists(game.resolve(SCRIPT)));
        assertTrue(Files.exists(game.resolve("config/ftbquests/quests/chapters/new.snbt")));
    }

    @Test
    void aMarkerCannotNameOtherFiles(@TempDir Path root) throws IOException {
        Path game = Files.createDirectories(root.resolve("game"));
        Files.writeString(root.resolve("outside.txt"), "x");
        Files.writeString(game.resolve("options.txt"), "x");
        String absolute = root.resolve("outside.txt").toAbsolutePath().toString().replace('\\', '/');
        for (String key : new String[] {"../outside.txt", "options.txt", absolute, "config/ftbquests/quests/../../../options.txt",
                "config/ftbquests/quests/..\\..\\..\\options.txt"}) {
            Path marker = game.resolve(ConversionLedger.MARKER);
            Files.createDirectories(marker.getParent());
            String json = "{\"source_sha256\":\"old\",\"files\":{\"" + key.replace("\\", "\\\\") + "\":\"" + ConversionLedger.sha256("x") + "\"}}";
            Files.writeString(marker, json);
            assertEquals(ConversionLedger.Action.EDITED, ConversionLedger.decide(game, "new").action(), key);
            ConversionLedger.write(game, "new", Map.of(OLD, "1"));
            assertTrue(Files.exists(root.resolve("outside.txt")), key);
            assertTrue(Files.exists(game.resolve("options.txt")), key);
        }
    }
}
