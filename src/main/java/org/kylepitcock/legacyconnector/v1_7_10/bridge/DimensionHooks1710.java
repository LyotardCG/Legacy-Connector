package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;
import legacyconnector.v1_7_10.net.minecraft.world.WorldServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.kylepitcock.legacyconnector.forge.compat.event.TickEvents.LevelTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Hooks of a mod's world provider and teleporters that 1.7.10's server called and NeoForge does not:
 * <ul>
 *   <li>{@code WorldProvider.canRespawnHere} / {@code getRespawnDimension}: {@code ServerConfigurationManager.respawnPlayer} respawned a player who
 *       had no valid bed in the dimension they died in when that provider said so (else in {@code getRespawnDimension}, the overworld). Here it is
 *       NeoForge's respawn (Forge 1.20.1 has no respawn-position event: the player is moved right after respawning), which only decides when the player has no usable respawn block. Beds in a dimension that cannot
 *       be respawned in explode: the dimension type's {@code bed_works} is the provider's answer (see {@code LegacyDimensions}).</li>
 *   <li>{@code Teleporter.removeStalePortalLocations}: {@code WorldServer.tick} called it on the world's teleporter and on every teleporter a
 *       mod passed to a transfer (Forge's {@code customTeleporters}).</li>
 * </ul>
 */
public final class DimensionHooks1710 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Dimensions");
    private static volatile int failures;

    private DimensionHooks1710() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(DimensionHooks1710::onRespawn);
        gameBus.addListener((net.minecraftforge.event.entity.living.LivingDeathEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) DIED_IN.put(sp.getUUID(), sp.serverLevel().dimension());
        });
        gameBus.addListener((LevelTickEvent.Post e) -> {
            // 1.7.10 asked the teleporters on every tick; their own work is a modulo 100 check, so every 20th tick is plenty
            if (e.getLevel() instanceof ServerLevel level && (level.getGameTime() % 20L) == 0L) staleTeleporters(level);
        });
    }

    private static void staleTeleporters(ServerLevel level) {
        if (!(((org.kylepitcock.legacyconnector.core.perf.LegacySlot) level).legacyconnector$slot1710() instanceof WorldServer ws)) return;
        try {
            ws.mcc$removeStalePortals(level.getGameTime());
        } catch (Throwable t) {
            if (failures++ < 3) LOG.warn("A teleporter's removeStalePortalLocations failed", t);
        }
    }

    /** The level each player died in, until they respawn (Forge 1.20.1's respawn event comes with the new player in the new level). */
    private static final java.util.Map<java.util.UUID, net.minecraft.resources.ResourceKey<Level>> DIED_IN = new java.util.concurrent.ConcurrentHashMap<>();

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        try {
            if (!(e.getEntity() instanceof ServerPlayer sp)) return;
            var diedKey = DIED_IN.remove(sp.getUUID());
            // a valid bed (or anchor) decided, as the stored bed of the dimension did; the end fight's return is vanilla's
            if (e.isEndConquered() || diedKey == null || sp.getRespawnPosition() != null) return;
            ServerLevel died = sp.getServer().getLevel(diedKey);
            if (died == null || died.dimension() == Level.OVERWORLD || !(World.mcc$wrap(died) instanceof WorldServer ws)) return;
            WorldProvider provider = World.mcc$get$provider(ws);
            if (provider == null) return;
            ServerLevel target = died;
            if (!provider.canRespawnHere()) {
                var player = EntityBridge.wrap(sp);
                int dim = player instanceof legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP mp ? provider.getRespawnDimension(mp) : 0;
                target = DimensionBridge.level(died.getServer(), dim);
                if (target == null) return;
            }
            // the layer already lands a death without a bed where vanilla put it; only a different answer moves the player
            if (target == sp.serverLevel()) return;
            target.getChunk(target.getSharedSpawnPos());
            net.minecraft.core.BlockPos spot = EntityBridge.safeSpot(target, target.getSharedSpawnPos());
            Vec3 at = Vec3.atBottomCenterOf(spot);
            sp.teleportTo(target, at.x, at.y, at.z, target.getSharedSpawnAngle(), 0.0F);
        } catch (Throwable t) {
            if (failures++ < 3) LOG.warn("A world provider's respawn rules failed; the player respawns at the world spawn", t);
        }
    }
}
