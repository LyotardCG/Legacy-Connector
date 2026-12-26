package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.server.packs.repository.RepositorySource;
import org.junit.jupiter.api.Test;

/** The sources a 1.19.2 mixin adds to {@code new PackRepository(type, sources...)}, on their way to 1.21.1's constructor. */
class PackSourceHooks1192Test {
    @Test
    void theGamesSourcesStayThemselvesAndTheModsAreAdded() {
        RepositorySource vanilla = consumer -> {};
        RepositorySource[] before = {vanilla};
        RepositorySource1192[] old = Packs1192.legacySources(before);
        AtomicReference<PackConstructor1192> given = new AtomicReference<>();
        RepositorySource1192[] answer = {old[0], (consumer, constructor) -> given.set(constructor)};
        RepositorySource[] after = Packs1192.modernSources(before, answer);
        assertEquals(2, after.length);
        assertSame(vanilla, after[0]);
        after[1].loadPacks(pack -> {});
        assertSame(PackConstructor1192.DEFAULT, given.get());
        assertSame(before, Packs1192.modernSources(before, null));
    }

    /** 1.18.2's repository set read by a mod: every source in the old shape, and one put into it asked by the game. */
    @Test
    void aSourceStandsInTheGamesSetInBothShapes() {
        java.util.concurrent.atomic.AtomicInteger asked = new java.util.concurrent.atomic.AtomicInteger();
        RepositorySource game = consumer -> asked.incrementAndGet();
        RepositorySource1192 seen = Packs1192.asLegacySource(game);
        seen.loadPacks(pack -> {}, null);
        seen.loadPacks(pack -> {});
        assertEquals(2, asked.get());
        AtomicReference<PackConstructor1192> given = new AtomicReference<>();
        RepositorySource1192 own = (consumer, constructor) -> given.set(constructor);
        assertSame(own, Packs1192.asLegacySource(own));
        assertSame(own, Packs1192.legacySource(own));
        assertSame(own, Packs1192.modernSource(own));
        ((RepositorySource) own).loadPacks(pack -> {});
        assertSame(PackConstructor1192.DEFAULT, given.get());
        assertEquals(null, Packs1192.asLegacySource(null));
        org.junit.jupiter.api.Assertions.assertThrows(ClassCastException.class, () -> Packs1192.asLegacySource("no source"));
    }
}
