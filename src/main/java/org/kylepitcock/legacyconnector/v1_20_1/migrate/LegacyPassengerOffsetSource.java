package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/** Implemented by a mod entity class that overrides 1.20.1's {@code Entity.getPassengersRidingOffset()}. */
public interface LegacyPassengerOffsetSource {
    double getPassengersRidingOffset();
}
