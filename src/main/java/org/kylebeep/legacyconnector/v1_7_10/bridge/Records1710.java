package org.kylebeep.legacyconnector.v1_7_10.bridge;

/** Legacy music discs played through the level event (1.20.1 has no jukebox song registry). */
public final class Records1710 {
    private Records1710() {}

    /**
     * The level event data that plays a legacy disc: in 1.20.1 the modern item id of a vanilla {@code RecordItem}, or -1.
     * Mod discs have no RecordItem host (the client's jukebox event only plays those): they go through {@link #playLoose} instead.
     */
    public static int songId(net.minecraft.world.level.LevelAccessor level, int legacyItemId) {
        try {
            var stack = ItemBridge.toModern(ItemBridge.byId(legacyItemId), 1, 0);
            return stack.getItem() instanceof net.minecraft.world.item.RecordItem r ? net.minecraft.world.item.Item.getId(r) : -1;
        } catch (RuntimeException | LinkageError e) {
            return -1;
        }
    }

    /** Songs of mod discs playing as plain sounds, per level and jukebox position, so ejecting the disc can stop them. */
    private static final java.util.Map<net.minecraft.world.level.LevelAccessor, java.util.Map<Long, net.minecraft.resources.ResourceLocation>> LOOSE =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** Plays a mod disc's song at a jukebox as a record sound (range 64 blocks, like a jukebox), server side. */
    public static void playLoose(net.minecraft.world.level.LevelAccessor level, net.minecraft.core.BlockPos pos, net.minecraft.sounds.SoundEvent sound) {
        if (!(level instanceof net.minecraft.world.level.Level l) || l.isClientSide) return;
        stopLoose(level, pos);
        installStopHooks();
        LOOSE.computeIfAbsent(level, k -> new java.util.concurrent.ConcurrentHashMap<>()).put(pos.asLong(), sound.getLocation());
        l.playSound(null, pos, sound, net.minecraft.sounds.SoundSource.RECORDS, 4.0F, 1.0F);
    }

    private static boolean hooked;

    /** Vanilla ejects (right-click) and breaks jukeboxes without a legacy event: stop a loose song there too. */
    private static synchronized void installStopHooks() {
        if (hooked) return;
        hooked = true;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) -> {
            if (!e.getLevel().isClientSide) stopLoose(e.getLevel(), e.getPos());
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.level.BlockEvent.BreakEvent e) -> stopLoose(e.getLevel(), e.getPos()));
    }

    /** Stops the mod disc song {@link #playLoose} started at this jukebox, for the players that can hear it. */
    public static void stopLoose(net.minecraft.world.level.LevelAccessor level, net.minecraft.core.BlockPos pos) {
        var songs = LOOSE.get(level);
        var sound = songs == null ? null : songs.remove(pos.asLong());
        if (sound == null || !(level instanceof net.minecraft.server.level.ServerLevel sl)) return;
        var packet = new net.minecraft.network.protocol.game.ClientboundStopSoundPacket(sound, net.minecraft.sounds.SoundSource.RECORDS);
        for (var p : sl.players()) if (p.blockPosition().distSqr(pos) < 80 * 80) p.connection.send(packet);
    }

    /** 1.20.1 has no jukebox song registry: nothing to generate. */
    public static void contribute(java.util.Map<String, java.util.function.Supplier<byte[]>> out) {
    }
}
