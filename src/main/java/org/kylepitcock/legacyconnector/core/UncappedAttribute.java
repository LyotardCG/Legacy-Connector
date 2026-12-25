package org.kylepitcock.legacyconnector.core;

/** An attribute instance (added by a mixin) whose value can be freed from the modern attribute's upper limit. */
public interface UncappedAttribute {
    void legacyconnector$uncap();
}
