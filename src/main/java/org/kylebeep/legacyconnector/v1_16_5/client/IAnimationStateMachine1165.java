package org.kylebeep.legacyconnector.v1_16_5.client;

import org.apache.commons.lang3.tuple.Pair;

/** Forge's {@code IAnimationStateMachine} (to Forge 36): the states of an animated model. The game no longer animates models by it. */
public interface IAnimationStateMachine1165 {
    /** The model state at the time, and the events since the last call. */
    Pair<?, ?> apply(float time);

    void transition(String newState);

    String currentState();

    void shouldHandleSpecialEvents(boolean value);
}
