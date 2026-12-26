package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.function.Supplier;

/**
 * The decisions of {@link DimensionTravel1201}, apart from the game so that they can be tested: what is left to do when a legacy teleporter's
 * {@code placeEntity} has, or has not, moved the traveller itself. A traveller makes at most one move for each travel, ends in one level only, and its level
 * field always names the level it is in, also when an event refuses the move or the teleporter throws.
 *
 * @param <E> an entity
 * @param <L> a level
 */
final class TeleporterTravel1201<E, L> {
    /** What the decisions need of the game. */
    interface Game<E, L> {
        boolean isPlayer(E entity);

        L level(E entity);

        /** Writes the level field only. */
        void setLevel(E entity, L level);

        /** Whether the level's own lists hold the entity. */
        boolean holds(L level, E entity);

        /** The 1.21.1 move of a player to the place it has now; null when it is refused. */
        E move(E player, L to);

        /** What puts a player back where it is now, after a refused travel whose teleporter has moved it all the same. */
        Runnable putBack(E entity);

        /** The plain add of the game. */
        void add(L level, E player);

        /** Asks the travel event, for an entity the teleporter has moved without the game. */
        boolean allowed(E entity, L to);

        /** Takes the original out of its level (its copy travels on). */
        void leave(E original);

        /** Takes back a copy whose travel is refused. */
        void discard(E copy);

        boolean isRemoved(E entity);
    }

    /** One {@code placeEntity} call in progress. */
    private final class Travel {
        final E entity;
        final L to;
        final Travel outer;
        /** The level the entity is really in. */
        L from;
        /** The one move has been made or refused. */
        boolean done;
        boolean refused;
        E result;

        Travel(E entity, L from, L to, Travel outer) {
            this.entity = entity;
            this.from = from;
            this.to = to;
            this.outer = outer;
        }

        E once(Supplier<E> move) {
            if (!done) {
                done = true;
                result = move.get();
                refused = result == null;
            }
            return result;
        }
    }

    private final Game<E, L> game;
    private final ThreadLocal<Travel> current = new ThreadLocal<>();

    TeleporterTravel1201(Game<E, L> game) {
        this.game = game;
    }

    /**
     * One travel.
     *
     * @param reposition the whole 1.21.1 move to the place the teleporter named, null when refused
     * @param placeEntity the teleporter's {@code placeEntity}; it is handed the reposition function
     */
    E travel(E entity, L to, Supplier<E> reposition, Placement<E> placeEntity) {
        L start = game.level(entity);
        Travel travel = new Travel(entity, start, to, current.get());
        Runnable putBack = game.putBack(entity);
        current.set(travel);
        try {
            E placed = placeEntity.place(() -> travel.once(reposition));
            return finish(travel, placed);
        } finally {
            restoreLevel(travel);
            // Forge asked before it called placeEntity; a generated teleporter goes on to teleport the player it could not add
            if (travel.refused && travel.from == start && game.level(entity) == start) putBack.run();
            if (travel.outer == null) current.remove();
            else current.set(travel.outer);
            if (travel.done && !travel.refused) {
                for (Travel t = travel.outer; t != null; t = t.outer) if (t.entity == entity) t.from = to;
            }
        }
    }

    /** The teleporter's {@code placeEntity}, given its reposition function. */
    interface Placement<E> {
        E place(Supplier<E> reposition);
    }

    private E finish(Travel travel, E placed) {
        E entity = travel.entity;
        if (travel.done) return travel.refused ? null : placed;
        if (game.isPlayer(entity)) {
            // the level was set and the player never added to it
            if (travel.from != travel.to && game.level(entity) == travel.to && !game.holds(travel.to, entity)) {
                return movePlayer(travel) == null ? null : placed;
            }
            return placed;
        }
        if (placed == null || placed == entity || game.isRemoved(entity) || game.level(placed) != travel.to) return placed;
        // a copy with the original's id is not taken by the level the original is in
        if (travel.from == travel.to && !game.holds(travel.to, placed)) return placed;
        if (travel.from != travel.to && !game.allowed(entity, travel.to)) {
            game.discard(placed);
            return null;
        }
        game.leave(entity);
        return placed;
    }

    /** A teleporter's own add of the player it moves. */
    void add(L level, E player) {
        for (Travel t = current.get(); t != null; t = t.outer) {
            if (t.entity != player || t.to != level) continue;
            if (!t.done && t.from != level && !game.holds(level, player)) movePlayer(t);
            return; // it is there already, or was refused
        }
        game.add(level, player);
    }

    /** The teleporter has written the level field already; the move starts from the level the player is still in. */
    private E movePlayer(Travel travel) {
        return travel.once(() -> {
            game.setLevel(travel.entity, travel.from);
            return game.move(travel.entity, travel.to);
        });
    }

    private void restoreLevel(Travel travel) {
        E entity = travel.entity;
        if (travel.from != travel.to && game.isPlayer(entity) && game.level(entity) == travel.to && !game.holds(travel.to, entity) && game.holds(travel.from, entity)) {
            game.setLevel(entity, travel.from);
        }
    }
}
