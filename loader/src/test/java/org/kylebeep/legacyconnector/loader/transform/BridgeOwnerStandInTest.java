package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * A class that became an interface may have a stand-in its mod subclasses extend instead ({@code mc-interfaces.txt}, second column). The hierarchy knows the
 * stand-in's super class but not its interfaces, so a bridge row of that stage or an earlier one never applies when it names the interface: 1.14.4's block
 * entity renderers kept their old {@code render} and drew nothing. Such a row names the stand-in.
 */
class BridgeOwnerStandInTest {
    @Test
    void bridgesNameTheStandIn() throws Exception {
        List<ForwardStage> stages = ForwardStage.ALL; // oldest first
        TreeSet<String> bad = new TreeSet<>();
        int standIns = 0;
        for (int i = 0; i < stages.size(); i++) {
            Map<String, String> replaced = new HashMap<>();
            try (var in = stages.get(i).open("mc-interfaces.txt")) {
                if (in == null) continue;
                for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                    String[] f = l.strip().split("\\s+");
                    if (!l.startsWith("#") && f.length > 1 && f[1].startsWith("org/kylebeep/")) replaced.put(f[0], f[1]);
                }
            }
            standIns += replaced.size();
            for (int k = 0; k <= i; k++) {
                for (Mc1201Tables.Bridge b : Mc1201Tables.load(stages.get(k)).bridges) {
                    if (replaced.containsKey(b.owner())) bad.add(stages.get(k).source() + " " + b.owner() + "." + b.oldName() + " -> " + replaced.get(b.owner()));
                }
            }
        }
        assertTrue(standIns > 0, "no stand-in found: the test reads the wrong table");
        assertTrue(bad.isEmpty(), "bridge rows that never apply (name the stand-in as the owner):\n" + String.join("\n", bad));
    }
}
