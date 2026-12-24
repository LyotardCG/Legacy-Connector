package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * Implemented by a mod item class that overrides 1.20.1's {@code Item.canBeDepleted()} (forward/1.20.1/mc-bridges.tsv). Forge 1.20.1's default
 * {@code isDamageable(ItemStack)} answered it, so an item answering false never took damage; 1.21.1 has no such method and decides by the
 * components only ({@link LegacyDurability1201}).
 */
public interface LegacyDepletable {
    boolean canBeDepleted();
}
