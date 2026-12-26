package org.kylebeep.legacyconnector.core;

/**
 * A modern item stack that carries its 1.12.2 view and the capability providers made for it ({@code ItemStackLegacyViewMixin}). View and stack know
 * each other, so a map from one to the other kept both for the rest of the session, however weak its keys were. In a field they live as long as
 * anybody holds one of them, and are collected together.
 */
public interface LegacyViewHolder {
    Object legacyconnector$legacyView();

    void legacyconnector$legacyView(Object view);

    Object[] legacyconnector$legacyCaps();

    void legacyconnector$legacyCaps(Object[] caps);
}
