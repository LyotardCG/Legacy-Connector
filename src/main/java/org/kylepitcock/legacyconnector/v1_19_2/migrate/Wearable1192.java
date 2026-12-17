package org.kylepitcock.legacyconnector.v1_19_2.migrate;

/**
 * Forward stage C (1.19.2 -> 1.20.1): {@code net.minecraft.world.item.Wearable}, the marker interface of items worn on the body, which 1.19.4 removed
 * (equipment goes through {@code Equipable} since then). Mod items that still implement it are renamed to this empty marker
 * (forward/1.19.2/mc-classes.tsv), so their classes load; it has no behaviour of its own, as 1.19.2's had none.
 */
public interface Wearable1192 {
}
