package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** What a legacy teleporter's {@code placeEntity} leaves to do: one move at most, one level at the end, and the level field names it. */
class TeleporterTravel1201Test {
    private static final class Being {
        final boolean player;
        World level;
        boolean removed;
        int x;

        Being(boolean player, World level) {
            this.player = player;
            this.level = level;
            level.held.add(this);
        }
    }

    private static final class World {
        final List<Being> held = new ArrayList<>();
    }

    private final World home = new World(), nether = new World(), end = new World();
    private final Being player = new Being(true, home);
    private boolean refuse;
    private int moves, plainAdds;

    private final TeleporterTravel1201<Being, World> travel = new TeleporterTravel1201<>(new TeleporterTravel1201.Game<>() {
        @Override
        public boolean isPlayer(Being e) {
            return e.player;
        }

        @Override
        public World level(Being e) {
            return e.level;
        }

        @Override
        public void setLevel(Being e, World level) {
            e.level = level;
        }

        @Override
        public boolean holds(World level, Being e) {
            return level.held.contains(e);
        }

        @Override
        public Being move(Being e, World to) {
            return gameMove(e, to);
        }

        @Override
        public Runnable putBack(Being e) {
            int x = e.x;
            return () -> e.x = x;
        }

        @Override
        public void add(World level, Being e) {
            plainAdds++;
            level.held.add(e);
        }

        @Override
        public boolean allowed(Being e, World to) {
            return !refuse;
        }

        @Override
        public void leave(Being e) {
            e.level.held.remove(e);
            e.removed = true;
        }

        @Override
        public void discard(Being e) {
            leave(e);
        }

        @Override
        public boolean isRemoved(Being e) {
            return e.removed;
        }
    });

    /** ServerPlayer.changeDimension: refused by the event, a teleport within the level, or out of the level the field names and into the other. */
    private Being gameMove(Being e, World to) {
        if (refuse) return null;
        if (e.level == to) return e;
        moves++;
        e.level.held.remove(e);
        e.level = to;
        to.held.add(e);
        return e;
    }

    private Being go(World to, TeleporterTravel1201.Placement<Being> teleporter) {
        return travel.travel(player, to, () -> gameMove(player, to), teleporter);
    }

    private void in(World level) {
        assertSame(level, player.level);
        for (World w : List.of(home, nether, end)) assertEquals(w == level ? 1 : 0, java.util.Collections.frequency(w.held, player));
    }

    @AfterEach
    void nothingIsLeftInProgress() {
        int before = plainAdds;
        travel.add(end, new Being(true, home));
        assertEquals(before + 1, plainAdds);
    }

    @Test
    void theRepositionFunctionMovesOnce() {
        assertSame(player, go(nether, reposition -> {
            reposition.get();
            return reposition.get();
        }));
        in(nether);
        assertEquals(1, moves);
    }

    @Test
    void anAddAfterTheRepositionFunctionAddsNothing() {
        go(nether, reposition -> {
            Being moved = reposition.get();
            travel.add(nether, player);
            return moved;
        });
        in(nether);
        assertEquals(1, moves);
        assertEquals(0, plainAdds);
    }

    @Test
    void aTeleporterThatAddsThePlayerItself() {
        assertSame(player, go(nether, reposition -> {
            player.level = nether;
            travel.add(nether, player);
            in(nether);
            return player;
        }));
        in(nether);
        assertEquals(1, moves);
        assertEquals(0, plainAdds);
    }

    @Test
    void aTeleporterThatAddsBeforeItSetsTheLevel() {
        go(nether, reposition -> {
            travel.add(nether, player);
            player.level = nether;
            return player;
        });
        in(nether);
        assertEquals(1, moves);
    }

    @Test
    void aTeleporterThatOnlySetsTheLevel() {
        assertSame(player, go(nether, reposition -> {
            player.level = nether;
            return player;
        }));
        in(nether);
        assertEquals(1, moves);
    }

    @Test
    void aTeleporterThatUsesTheGamesOwnMove() {
        go(nether, reposition -> {
            gameMove(player, nether);
            travel.add(nether, player);
            return player;
        });
        in(nether);
        assertEquals(1, moves);
        assertEquals(0, plainAdds);
    }

    @Test
    void aTeleporterThatDoesNothing() {
        go(nether, reposition -> player);
        in(home);
        assertEquals(0, moves);
    }

    @Test
    void theCopyOfAnotherEntityReplacesIt() {
        Being pig = new Being(false, home);
        Being copy = travel.travel(pig, nether, () -> null, reposition -> new Being(false, nether));
        assertEquals(List.of(player), home.held);
        assertEquals(List.of(copy), nether.held);
    }

    @Test
    void aRefusedCopyIsTakenBack() {
        refuse = true;
        Being pig = new Being(false, home);
        assertNull(travel.travel(pig, nether, () -> null, reposition -> new Being(false, nether)));
        assertEquals(List.of(player, pig), home.held);
        assertEquals(List.of(), nether.held);
    }

    @Test
    void withinOneLevel() {
        go(home, reposition -> {
            player.level = home;
            travel.add(home, player);
            return player;
        });
        in(home);
        assertEquals(0, moves + plainAdds);
        Being pig = new Being(false, home);
        Being rejected = travel.travel(pig, home, () -> null, reposition -> { // the level does not take a second entity of one id
            Being copy = new Being(false, home);
            home.held.remove(copy);
            return copy;
        });
        assertEquals(List.of(player, pig), home.held);
        assertEquals(false, home.held.contains(rejected));
        Being taken = travel.travel(pig, home, () -> null, reposition -> new Being(false, home));
        assertEquals(List.of(player, taken), home.held);
    }

    @Test
    void aTravelInsideATravel() {
        go(nether, outer -> {
            go(end, inner -> {
                player.level = end;
                travel.add(end, player);
                return player;
            });
            in(end);
            player.level = nether;
            travel.add(nether, player);
            return player;
        });
        in(nether);
        assertEquals(2, moves);
    }

    @Test
    void anotherEntityInsideAPlayersTravel() {
        Being pig = new Being(false, home);
        go(nether, outer -> {
            travel.travel(pig, nether, () -> null, inner -> new Being(false, nether));
            player.level = nether;
            travel.add(nether, player);
            return player;
        });
        in(nether);
        assertEquals(List.of(), home.held);
        assertEquals(2, nether.held.size());
    }

    @Test
    void aRefusedMoveLeavesThePlayerWhereItIs() {
        refuse = true;
        List<TeleporterTravel1201.Placement<Being>> teleporters = List.of(Supplier::get, reposition -> {
            player.level = nether;
            travel.add(nether, player);
            return player;
        }, reposition -> {
            travel.add(nether, player);
            player.level = nether;
            return player;
        }, reposition -> {
            player.level = nether;
            return player;
        }, reposition -> {
            reposition.get();
            player.level = nether;
            travel.add(nether, player);
            return player;
        });
        for (var teleporter : teleporters) {
            assertNull(go(nether, teleporter));
            in(home);
        }
        assertEquals(0, moves + plainAdds);
    }

    @Test
    void aGeneratedTeleporterAfterARefusedMove() {
        TeleporterTravel1201.Placement<Being> generated = reposition -> {
            player.level = nether;
            travel.add(nether, player);
            player.x = 7; // connection.teleport
            return player;
        };
        refuse = true;
        assertNull(go(nether, generated));
        in(home);
        assertEquals(0, player.x);
        refuse = false;
        go(nether, generated);
        in(nether);
        assertEquals(7, player.x);
    }

    @Test
    void aTeleporterThatThrows() {
        assertThrows(IllegalStateException.class, () -> go(nether, reposition -> {
            player.level = nether;
            throw new IllegalStateException();
        }));
        in(home);
    }
}
