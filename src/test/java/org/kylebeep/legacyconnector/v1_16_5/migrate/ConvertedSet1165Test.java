package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The players an entity is sent to, as 1.16 mods hold them (players) and as the game does (connections); made classes in place of the game's. */
class ConvertedSet1165Test {
    private static final class Player {
        Connection connection = new Connection(this);
    }

    private record Connection(Player player) {}

    private final Set<Connection> game = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Player> view = new ConvertedSet1165<>(game, ConvertedSet1165Test::connection, Connection::player);

    private static Connection connection(Object value) {
        return value instanceof Player p ? p.connection : value instanceof Connection c ? c : null;
    }

    @Test
    void aPlayerTheModAddsIsAConnectionForTheGame() {
        Player a = new Player();
        assertTrue(view.add(a));
        assertFalse(view.add(a), "added once: the mod pairs the entity on true only");
        // the game's broadcast: every element is a connection
        for (Connection c : game) assertEquals(a, c.player());
        assertEquals(Set.of(a), view);
        assertTrue(view.remove(a));
        assertFalse(view.remove(a));
        assertTrue(game.isEmpty());
    }

    @Test
    void whatTheGameAddsIsAPlayerForTheMod() {
        Player a = new Player(), b = new Player();
        game.add(a.connection);
        game.add(b.connection);
        assertTrue(view.contains(a));
        assertEquals(2, view.size());
        assertEquals(Set.of(a, b), view.stream().collect(Collectors.toSet()));
        for (Iterator<Player> it = view.iterator(); it.hasNext(); ) if (it.next() == a) it.remove();
        assertEquals(1, game.size());
        assertTrue(game.contains(b.connection));
        view.removeIf(p -> p == b);
        assertTrue(game.isEmpty());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void connectionsAreTakenTooAndNullsNever() {
        Player a = new Player(), gone = new Player();
        gone.connection = null;
        assertTrue(((Set) view).add(a.connection));
        assertTrue(((Set) view).contains(a.connection));
        assertFalse(view.add(gone));
        assertFalse(view.add(null));
        assertFalse(view.contains(gone));
        assertFalse(((Set) view).remove("something else"));
        assertEquals(1, game.size());
        view.clear();
        assertTrue(game.isEmpty());
    }

    @Test
    void aWrittenSetReplacesThePlayers() {
        Player a = new Player(), b = new Player();
        view.add(a);
        ConvertedSet1165.replace(game, List.of(b), ConvertedSet1165Test::connection);
        assertEquals(Set.of(b), view);
        ConvertedSet1165.replace(game, view, ConvertedSet1165Test::connection); // the view of the same set keeps it
        assertEquals(Set.of(b), view);
        ConvertedSet1165.replace(game, null, ConvertedSet1165Test::connection);
        assertTrue(view.isEmpty());
    }
}
