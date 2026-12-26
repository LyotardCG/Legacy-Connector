package org.kylebeep.legacyconnector.v1_14_4.migrate;

/**
 * An entity that says itself how bright it is drawn, by an override of {@code getLightColor()} (a glowing projectile answers full light): up to 1.14 the
 * game asked the entity, since 1.15 it asks the renderer. Put on such an entity class by forward/1.14.4/mc-bridges.tsv, read by {@code EntityLight1144Mixin}.
 */
public interface EntityLight1144 {
    int getLightColor();
}
