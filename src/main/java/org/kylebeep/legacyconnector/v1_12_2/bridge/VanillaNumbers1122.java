package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** The numbers 1.12.2 gave its own blocks and items, by the path of their names. */
final class VanillaNumbers1122 {
    private static final String RESOURCE = "/legacyconnector/v1_12_2/vanilla-numbers.txt";
    static final Map<String, Integer> BLOCKS = new HashMap<>();
    static final Map<String, Integer> ITEMS = new HashMap<>();

    static {
        Set<String> without = Set.of();
        try (var in = VanillaNumbers1122.class.getResourceAsStream(RESOURCE); var reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.startsWith("#")) continue;
                String[] parts = line.split(" ");
                if (parts[0].equals("noitem")) {
                    without = Set.of(java.util.Arrays.copyOfRange(parts, 2, parts.length));
                    continue;
                }
                Map<String, Integer> out = parts[0].equals("block") ? BLOCKS : ITEMS;
                int first = Integer.parseInt(parts[1]);
                for (int i = 2; i < parts.length; i++) if (!parts[i].equals("-")) out.put(parts[i], first + i - 2);
            }
        } catch (IOException e) {
            throw new IllegalStateException(RESOURCE, e);
        }
        BLOCKS.put("air", 0);
        for (var e : BLOCKS.entrySet()) if (!without.contains(e.getKey())) ITEMS.putIfAbsent(e.getKey(), e.getValue());
    }

    private VanillaNumbers1122() {}
}
