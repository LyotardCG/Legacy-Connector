package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.JoinOrder.Rule;

/** Block entities of older mods are told that they joined when their Forge told them, and once: "o" 1.16.5 and older, "m" 1.17.1 to 1.20.1, "g" the game's. */
class JoinOrderTest {
    private final JoinOrder<String> order = new JoinOrder<>();
    private final List<String> log = new ArrayList<>();
    private final List<String> gameList = new ArrayList<>();
    private Consumer<String> tell = t -> log.add("load " + t);

    private static Rule rule(String t) {
        return switch (t.charAt(0)) {
            case 'o' -> Rule.AT_ONCE;
            case 'm' -> Rule.PLACED_AT_ONCE;
            default -> Rule.GAME;
        };
    }

    private void join(String... all) {
        order.joined(List.of(all), JoinOrderTest::rule, gameList::addAll, t -> tell.accept(t));
    }

    private void release(boolean chunk) {
        order.release(chunk, t -> tell.accept(t));
    }

    /** NeoForge's next tick. */
    private void gameTick() {
        List<String> fresh = new ArrayList<>(gameList);
        gameList.clear();
        order.hold(false);
        for (String t : fresh) log.add("game " + t);
        release(false);
    }

    @Test
    void rulesFollowTheForgeVersion() {
        for (String v : List.of("1.13.2", "1.14.4", "1.15.2", "1.16.4", "1.16.5")) assertEquals(Rule.AT_ONCE, Rule.of(v), v);
        for (String v : List.of("1.17.1", "1.18.2", "1.19.2", "1.20.1")) assertEquals(Rule.PLACED_AT_ONCE, Rule.of(v), v);
        for (String v : List.of("", "1.7.10", "1.12.2", "1.21.1", "b1.7.3")) assertEquals(Rule.GAME, Rule.of(v), v);
        assertEquals(Rule.GAME, Rule.of(null));
    }

    @Test
    void placedAtOnceAndNotAgain() {
        join("o1");
        join("m1");
        join("g1");
        assertEquals(List.of("load o1", "load m1"), log);
        gameTick();
        gameTick();
        assertEquals(List.of("load o1", "load m1", "game g1"), log);
    }

    @Test
    void theGamesOwnListIsPassedOnUntouched() {
        Collection<String> all = List.of("g1", "g2");
        List<Collection<String>> got = new ArrayList<>();
        order.joined(all, JoinOrderTest::rule, got::add, t -> tell.accept(t));
        assertSame(all, got.get(0));
    }

    @Test
    void loadedChunk() {
        order.hold(true);
        join("g1", "o1", "m1", "g2", "o2");
        log.add("tickers");
        release(true);
        assertEquals(List.of("tickers", "load o1", "load o2"), log);
        assertEquals(List.of("g1", "m1", "g2"), gameList);
        gameTick();
        assertEquals(List.of("tickers", "load o1", "load o2", "game g1", "game m1", "game g2"), log);
    }

    @Test
    void chunkPacketTellsAfterThePacketAndBeforeTheNextFrame() {
        order.hold(false);
        join("o1");
        log.add("tag o1");
        join("o2");
        log.add("chunk in level");
        release(false);
        log.add("frame");
        gameTick();
        assertEquals(List.of("tag o1", "chunk in level", "load o1", "load o2", "frame"), log);
    }

    @Test
    void joiningDuringTheTickWaitsForItsEnd() {
        order.hold(false);
        join("o1");
        join("m1");
        order.hold(true);
        join("o2");
        release(true);
        log.add("last ticker");
        release(false);
        assertEquals(List.of("load m1", "last ticker", "load o1", "load o2"), log);
    }

    @Test
    void placingFromOnLoadTellsThatOneFirstAndNoneTwice() {
        tell = t -> {
            log.add("load " + t);
            if (t.equals("o1")) {
                join("o9");
                order.hold(true);
                join("o8");
                release(true);
            }
        };
        order.hold(true);
        join("o1", "o2");
        release(true);
        gameTick();
        assertEquals(List.of("load o1", "load o9", "load o8", "load o2"), log);
    }

    @Test
    void joiningTwiceWhileWaitingTellsOnce() {
        order.hold(false);
        join("o1");
        join("o1");
        release(false);
        assertEquals(List.of("load o1"), log);
    }

    @Test
    void aFailingOneLosesNoOther() {
        tell = t -> {
            log.add("load " + t);
            if (t.equals("o1")) throw new IllegalStateException(t);
        };
        order.hold(true);
        join("g1", "o1", "o2");
        assertThrows(IllegalStateException.class, () -> release(true));
        assertEquals(List.of("load o1"), log);
        gameTick();
        assertEquals(List.of("load o1", "game g1", "load o2"), log);
    }

    @Test
    void failedWorkTellsNobodyUntilTheNextRelease() {
        order.hold(false);
        join("o1");
        order.drop(false);
        assertEquals(List.of(), log);
        gameTick();
        assertEquals(List.of("load o1"), log);
    }
}
