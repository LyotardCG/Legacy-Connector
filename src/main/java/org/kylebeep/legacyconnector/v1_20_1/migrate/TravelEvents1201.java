package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.ArrayList;
import java.util.List;

/**
 * When the event "a player changed dimension" is posted during a legacy teleporter's travel. Forge posted it after {@code placeEntity}: a listener found the
 * player where the teleporter had put it, and what it did to the player's place was the last word. The 1.21.1 move posts it at its own end, which is in the middle
 * of {@code placeEntity} ({@link DimensionTravel1201}): the event of the traveller waits until the teleporter is done; other players' events do not.
 */
final class TravelEvents1201 {
    private static final class Frame {
        final Object traveller;
        final Frame outer;
        final List<Runnable> events = new ArrayList<>(1);

        Frame(Object traveller, Frame outer) {
            this.traveller = traveller;
            this.outer = outer;
        }
    }

    private final ThreadLocal<Frame> current = new ThreadLocal<>();

    /** A teleporter starts to place {@code traveller}; {@link #end} must follow. */
    void begin(Object traveller) {
        current.set(new Frame(traveller, current.get()));
    }

    /** The teleporter is done (or has thrown): its traveller's events, for the caller to run. */
    List<Runnable> end() {
        Frame frame = current.get();
        if (frame.outer == null) current.remove();
        else current.set(frame.outer);
        return frame.events;
    }

    /** Keeps the event for later when a teleporter is placing {@code player}; else false, and the caller posts it now. */
    boolean hold(Object player, Runnable event) {
        for (Frame f = current.get(); f != null; f = f.outer) {
            if (f.traveller == player) {
                f.events.add(event);
                return true;
            }
        }
        return false;
    }
}
