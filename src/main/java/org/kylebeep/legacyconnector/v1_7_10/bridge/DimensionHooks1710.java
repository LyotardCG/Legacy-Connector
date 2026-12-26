package org.kylebeep.legacyconnector.v1_7_10.bridge;

import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;
import legacyconnector.v1_7_10.net.minecraft.world.WorldServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.kylebeep.legacyconnector.forge.compat.event.TickEvents.LevelTickEvent;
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
        gameBus.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, org.kylebeep.legacyconnector.core.AskedRespawn::place);
        gameBus.addListener((LevelTickEvent.Post e) -> {
            // 1.7.10 asked the teleporters on every tick; their own work is a modulo 100 check, so every 20th tick is plenty
            if (!(e.getLevel() instanceof ServerLevel level)) return;
            villages(level);
            if ((level.getGameTime() % 20L) == 0L) staleTeleporters(level);
        });
    }

    private static void villages(ServerLevel level) {
        if (!(((org.kylebeep.legacyconnector.core.perf.LegacySlot) level).legacyconnector$slot1710() instanceof WorldServer ws)) return;
        try {
            ws.mcc$tickVillages();
        } catch (Throwable t) {
            if (failures++ < 3) LOG.warn("The villages of {} failed to tick", level.dimension().location(), t);
        }
    }

    private static void staleTeleporters(ServerLevel level) {
        if (!(((org.kylebeep.legacyconnector.core.perf.LegacySlot) level).legacyconnector$slot1710() instanceof WorldServer ws)) return;
        try {
            ws.mcc$removeStalePortals(level.getGameTime());
        } catch (Throwable t) {
            if (failures++ < 3) LOG.warn("A teleporter's removeStalePortalLocations failed", t);
        }
    }

    /**
     * The dimension a mod's {@code respawnPlayer(player, dimension, conqueredEnd)} makes the player anew in: the one it names; without such a world
     * the overworld; where nobody respawns, the one its provider answers. (Read from 1.7.10's bytecode.)
     */
    static int respawnDimension(int asked, java.util.function.IntFunction<WorldProvider> providers, legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP player) {
        WorldProvider provider = providers.apply(asked);
        if (provider == null) return 0;
        return provider.canRespawnHere() ? asked : provider.getRespawnDimension(player);
    }

    public static ServerPlayer respawn(net.minecraft.server.MinecraftServer server, legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP player, int dimension, boolean conqueredEnd) {
        int id = respawnDimension(dimension, dim -> {
            ServerLevel level = DimensionBridge.level(server, dim);
            return level == null ? null : World.mcc$get$provider(World.mcc$wrap(level));
        }, player);
        ServerLevel level = DimensionBridge.level(server, id);
        return org.kylebeep.legacyconnector.core.AskedRespawn.respawn(server.getPlayerList(), player.mcc$serverPlayer(), conqueredEnd,
                level != null ? level : server.overworld(), LegacySpawn1710::playerSpot);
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
            // another version's or a modern mod's dimension: the plain provider standing in for it has no say
            if (org.kylebeep.legacyconnector.v1_7_10.dimension.LegacyDimensions.idOf(died.dimension().location()) == null && provider.getClass().getName().startsWith("legacyconnector.")) return;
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
            net.minecraft.core.BlockPos spot = LegacySpawn1710.playerSpot(target, sp);
            if (spot == null) spot = EntityBridge.safeSpot(target, target.getSharedSpawnPos());
            Vec3 at = Vec3.atBottomCenterOf(spot);
            sp.teleportTo(target, at.x, at.y, at.z, target.getSharedSpawnAngle(), 0.0F);
        } catch (Throwable t) {
            if (failures++ < 3) LOG.warn("A world provider's respawn rules failed; the player respawns at the world spawn", t);
        }
    }
}
