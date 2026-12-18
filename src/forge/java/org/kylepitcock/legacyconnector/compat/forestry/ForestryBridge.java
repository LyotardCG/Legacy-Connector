package org.kylepitcock.legacyconnector.compat.forestry;

/**
 * Forge 1.20.1 version of the Forestry bridge. Upstream's bridge targets Forestry Community Edition 3.0 (1.21.1), whose genetics API
 * ({@code forestry.api.core.genetics}) Forestry CE 2.x for 1.20.1 does not have. The bridge stays off, as upstream's does without modern
 * Forestry: every legacy {@code forestry.api} manager stays null, as on a Forestry 4.x install without its plugins.
 */
// shortcut: no bridge onto Forestry CE 2.x, port compat/forestry onto forestry.api.genetics when a Forestry 1.20.1 install needs legacy bees
public final class ForestryBridge {
    private ForestryBridge() {}

    public static boolean active() {
        return false;
    }

    public static void install() {}
}
