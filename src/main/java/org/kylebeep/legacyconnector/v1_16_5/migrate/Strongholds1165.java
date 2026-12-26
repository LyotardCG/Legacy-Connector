package org.kylebeep.legacyconnector.v1_16_5.migrate;

/** What the layer's mixins ask the game's chunk generator and structure state for 1.16.5's {@code generateStrongholds} hooks. */
public final class Strongholds1165 {
    /** A chunk generator with the put-back method. */
    public interface Source {
        /** Asks the put-back method; false when a mod's hook kept its body from running. */
        boolean legacyconnector$places1165();
    }

    /** A level's structure state. */
    public interface State {
        /** The vanilla stronghold set gets no places (called before they are chosen). */
        void legacyconnector$withoutStrongholds1165();
    }

    private Strongholds1165() {}
}
