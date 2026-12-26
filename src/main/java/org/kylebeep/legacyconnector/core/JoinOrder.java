package org.kylebeep.legacyconnector.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * When the block entities that join one level are told so ({@code onLoad}), without the game's classes. NeoForge 21.1 puts every one in a list that the
 * next block entity tick works through. Forge did not ({@link Rule}), and between the two a frame is drawn or a packet is read, for which the block
 * entity of an older mod is not ready. A block entity told here is kept out of the game's list, so it is told once.
 * <p>Not thread safe: only the level's own thread uses it.</p>
 */
public final class JoinOrder<T> {
    /** How the Forge version a block entity was written for told it. */
    public enum Rule {
        /** Vanilla's and modern mods' block entities: the game's list. */
        GAME,
        /** Forge 1.8.9 to 1.16.5: at once, placed or loaded; one that joins while the block entities tick, after that pass. */
        AT_ONCE,
        /** Forge 1.17.1 to 1.20.1: a placed one at once, those of a loaded chunk through the list ({@code freshBlockEntities}, which began there). */
        PLACED_AT_ONCE;

        /** The rule of a block entity class whose mod was written for {@code version} (empty or null: not a translated mod). */
        public static Rule of(String version) {
            if (version == null) return GAME;
            for (String v : new String[] {"1.13", "1.14", "1.15", "1.16"}) if (version.startsWith(v)) return AT_ONCE;
            for (String v : new String[] {"1.17", "1.18", "1.19", "1.20"}) if (version.startsWith(v)) return PLACED_AT_ONCE;
            return GAME;
        }
    }

    private int held;
    private int chunks;
    private final List<T> waiting = new ArrayList<>();

    /** From here to the matching {@link #release}, {@link Rule#AT_ONCE} block entities wait. {@code chunk}: a loaded chunk hands over its block entities. */
    public void hold(boolean chunk) {
        held++;
        if (chunk) chunks++;
    }

    /** Ends a {@link #hold}; the last one tells those that waited, in the order they joined. */
    public void release(boolean chunk, Consumer<? super T> tell) {
        drop(chunk);
        if (held > 0 || waiting.isEmpty()) return;
        List<T> batch = new ArrayList<>(waiting);
        waiting.clear();
        tellAll(batch, tell);
    }

    /** Ends a {@link #hold} whose work failed: nobody is told now, those that wait are told at the next release. */
    public void drop(boolean chunk) {
        held--;
        if (chunk) chunks--;
    }

    /** Block entities join the level: {@code toGame} gets those that NeoForge tells, the others are told now or wait for the release. */
    public void joined(Collection<T> all, Function<? super T, Rule> rules, Consumer<? super Collection<T>> toGame, Consumer<? super T> tell) {
        List<T> now = null;
        List<T> game = null;
        int seen = 0;
        for (T t : all) {
            Rule rule = rules.apply(t);
            boolean ours = rule == Rule.AT_ONCE || rule == Rule.PLACED_AT_ONCE && chunks == 0;
            if (ours && game == null) {
                // the first one of ours: until here all belonged to the game
                game = new ArrayList<>(new ArrayList<>(all).subList(0, seen));
                now = new ArrayList<>();
            }
            seen++;
            if (!ours) {
                if (game != null) game.add(t);
            } else if (rule == Rule.AT_ONCE && held > 0) {
                if (!waits(t)) waiting.add(t);
            } else {
                now.add(t);
            }
        }
        if (game == null) {
            toGame.accept(all);
            return;
        }
        if (!game.isEmpty()) toGame.accept(game);
        tellAll(now, tell);
    }

    private boolean waits(T t) {
        for (T w : waiting) if (w == t) return true;
        return false;
    }

    /** Tells each; when one throws, those after it wait for the next release, so none is lost and none is told twice. */
    private void tellAll(List<T> batch, Consumer<? super T> tell) {
        int told = 0;
        try {
            while (told < batch.size()) tell.accept(batch.get(told++));
        } finally {
            if (told < batch.size()) waiting.addAll(0, batch.subList(told, batch.size()));
        }
    }
}
