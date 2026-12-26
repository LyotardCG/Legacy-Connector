package org.kylebeep.legacyconnector.v1_16_5.migrate;

/** A recipe placer with its own {@code moveItemToInventory(slot)} (a menu that takes the grid's items into a storage of its own): 1.14 to 1.16 emptied the grid through it. */
public interface LegacyGridReturn1165 {
    void moveItemToInventory(int slot);
}
