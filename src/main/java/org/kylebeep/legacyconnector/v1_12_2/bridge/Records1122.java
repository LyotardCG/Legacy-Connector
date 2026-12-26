package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.item.ItemRecord;

/** 1.12.2 music discs played through the level event (1.20.1 has no jukebox song registry). */
public final class Records1122 {
    private Records1122() {}

    /**
     * The level event data that plays a legacy disc: in 1.20.1 the modern item id of a vanilla {@code RecordItem}, or -1.
     * Mod discs have no RecordItem host: {@link #playLoose} plays them.
     */
    public static int songId(net.minecraft.world.level.LevelAccessor level, int legacyItemId) {
        try {
            var stack = Stacks1122.toModern(new legacyconnector.v1_12_2.net.minecraft.item.ItemStack((legacyconnector.v1_12_2.net.minecraft.item.Item) legacyconnector.v1_12_2.net.minecraft.item.Item.getItemById(legacyItemId)));
            return stack.getItem() instanceof net.minecraft.world.item.RecordItem r ? net.minecraft.world.item.Item.getId(r) : -1;
        } catch (RuntimeException | LinkageError e) {
            return -1;
        }
    }

    /** A mod disc (no RecordItem host) plays its legacy sound event as a plain record sound; see {@code Records1710.playLoose}. */
    public static void playLoose(net.minecraft.world.level.LevelAccessor level, net.minecraft.core.BlockPos pos, int legacyItemId) {
        try {
            if (legacyconnector.v1_12_2.net.minecraft.item.Item.getItemById(legacyItemId) instanceof legacyconnector.v1_12_2.net.minecraft.item.ItemRecord r
                    && r.getSound() != null && r.getSound().mcc$event() != null) {
                org.kylebeep.legacyconnector.v1_7_10.bridge.Records1710.playLoose(level, pos, r.getSound().mcc$event());
            }
        } catch (RuntimeException | LinkageError e) {
            // an unresolvable disc stays silent, as before
        }
    }

    /** 1.20.1 has no jukebox song registry: nothing to generate. */
    public static void contribute(java.util.Map<String, java.util.function.Supplier<byte[]>> out) {
    }
}
