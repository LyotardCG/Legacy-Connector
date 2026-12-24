package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import org.kylepitcock.legacyconnector.v1_20_1.LoadGuard1201;

/**
 * {@code AbstractVillager.getOffers()} on the client for a translated 1.20.1 merchant. 1.20.1 built the list wherever it was asked (an empty list,
 * then {@code updateTrades()}), so a mod's {@code mobInteract} could ask {@code getOffers().isEmpty()} before its own {@code isClientSide} check;
 * 1.21.1 throws "Cannot load Villager offers on the client" there, which crashed the client on the first click on such a trader. A class of a
 * translated 1.20.1 mod keeps the 1.20.1 answer (the mixin {@code AbstractVillagerClientOffers1201Mixin}); the game's own merchants and modern mods
 * keep 1.21.1's.
 */
public final class ClientOffers1201 {
    private ClientOffers1201() {
    }

    private static final ClassValue<Boolean> HOSTED = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
                if (LoadGuard1201.translatedModOf(c) != null) return true;
            }
            return false;
        }
    };

    /** Whether the merchant's class (or a superclass) comes from a translated 1.20.1 mod. */
    public static boolean legacyMerchant(Class<?> type) {
        try {
            return HOSTED.get(type);
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }
}
