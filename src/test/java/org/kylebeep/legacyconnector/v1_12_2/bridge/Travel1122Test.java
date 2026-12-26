package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** A transfer posts its changed-dimension events after the teleporter placed the traveller (FML 1.12.2's order). */
class Travel1122Test {
    @Test
    void eventsWaitForThePlacing() {
        List<String> order = new ArrayList<>();
        Travel1122.run(() -> {
            Travel1122.whenPlaced(() -> order.add("event"));
            order.add("placed");
        });
        assertEquals(List.of("placed", "event"), order);
    }

    @Test
    void aTransferInsideATransferPostsWithTheOuterOne() {
        List<String> order = new ArrayList<>();
        Travel1122.run(() -> {
            Travel1122.whenPlaced(() -> order.add("first"));
            Travel1122.run(() -> Travel1122.whenPlaced(() -> order.add("second")));
            order.add("placed");
        });
        assertEquals(List.of("placed", "first", "second"), order);
    }

    @Test
    void outsideATransferAndAfterAFailedOneEventsArePostedAtOnce() {
        List<String> order = new ArrayList<>();
        assertThrows(IllegalStateException.class, () -> Travel1122.run(() -> {
            Travel1122.whenPlaced(() -> order.add("held"));
            throw new IllegalStateException();
        }));
        Travel1122.whenPlaced(() -> order.add("now"));
        assertEquals(List.of("held", "now"), order);
    }
}
