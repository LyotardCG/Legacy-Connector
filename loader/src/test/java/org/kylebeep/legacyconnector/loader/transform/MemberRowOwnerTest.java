package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * A member row is looked up by the name its class has in the version the stage starts from. A stage that renames {@code Block$Properties} to
 * {@code BlockBehaviour$Properties} and writes the row of its field {@code isTicking} under the new name only never applies it: the field stays unrenamed
 * and the mod ends in NoSuchFieldError. Such a row needs a copy under the old class name.
 */
class MemberRowOwnerTest {
    /**
     * Covered another way: a call row of the same stage or of the chain, keyed by the final names, takes the call of a class that keeps its old member name
     * (a rename would hide it from that row); or the row renames nothing; or the old class never had the member (1.16's own UniformInt, the feature spread).
     */
    private static final Set<String> COVERED = Set.of("1.16.5 net/minecraft/core/RegistryAccess$RegistryHolder.registryOrThrow",
            "1.17.1 net/minecraft/core/RegistryAccess$RegistryHolder.ownedRegistryOrThrow", "1.19.2 com/mojang/bridge/game/GameVersion.getWorldVersion",
            "1.16.5 net/minecraft/util/UniformInt.getMinInclusive", "1.16.5 net/minecraft/util/UniformInt.getMaxInclusive");

    @Test
    void rowsOfRenamedClassesAreKeyedByTheOldName() {
        TreeSet<String> bad = new TreeSet<>();
        for (ForwardStage stage : ForwardStage.ALL) {
            Mc1201Tables t = Mc1201Tables.load(stage);
            for (var c : t.classes.entrySet()) {
                if (t.classes.containsKey(c.getValue()) || c.getKey().equals(c.getValue())) continue;
                for (String member : t.members.keySet()) {
                    if (!member.startsWith(c.getValue() + ".")) continue;
                    String rest = member.substring(c.getValue().length());
                    int end = 1;
                    while (end < rest.length() && "(:*".indexOf(rest.charAt(end)) < 0) end++;
                    String old = stage.dir() + " " + c.getKey() + rest.substring(0, end);
                    if (!t.members.containsKey(c.getKey() + rest) && !COVERED.contains(old)) bad.add(old + rest.substring(end));
                }
            }
        }
        assertTrue(bad.isEmpty(), "mc-members.tsv rows that never apply (add them under the class's name in the source version):\n" + String.join("\n", bad));
    }
}
