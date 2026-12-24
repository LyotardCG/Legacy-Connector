package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import java.util.function.Predicate;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;

/**
 * Another legacy version's event where this version's code posts it (CrossVersion.Events): posting this on any of this version's buses posts
 * the event it carries on its own version's main bus, and the result is that event's.
 */
public final class CrossEvent1122 extends Event {
    private final Object foreign;
    private final Predicate<Object> home;

    public CrossEvent1122(Object foreign, Predicate<Object> home) {
        this.foreign = foreign;
        this.home = home;
    }

    public Object foreign() {
        return foreign;
    }

    public boolean postHome() {
        return home.test(foreign);
    }
}
