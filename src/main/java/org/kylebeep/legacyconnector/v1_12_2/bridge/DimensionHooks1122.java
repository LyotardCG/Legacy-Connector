package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;
import legacyconnector.v1_12_2.net.minecraft.world.WorldServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.kylebeep.legacyconnector.forge.compat.event.TickEvents.LevelTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 1.12.2 counterpart of the 1.7.10 DimensionHooks1710: provider respawn rules and stale teleporter portals. */
public final class DimensionHooks1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Dimensions");
    private static volatile int failures;

    private DimensionHooks1122() {}

    public static void register(IEventBus bus) {
        bus.addListener(DimensionHooks1122::onRespawn);
        bus.addListener(LegacySpawn1122::onCreateSpawn);
        org.kylebeep.legacyconnector.v1_12_2.compat.StructureMarkers1122.register(bus);
        bus.addListener((net.minecraftforge.event.entity.living.LivingDeathEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) DIED_IN.put(sp.getUUID(), sp.serverLevel().dimension());
        });
        bus.addListener((LevelTickEvent.Post e) -> {
            if (!(e.getLevel() instanceof ServerLevel level)) return;
            villages(level);
            if ((level.getGameTime() % 20L) != 0L) return;
            try {
                if (WorldBridge1122.wrap(level) instanceof WorldServer ws) ws.mcc$removeStalePortals(level.getGameTime());
            } catch (Throwable t) {
                if (failures++ < 3) LOG.warn("A teleporter's removeStalePortalLocations failed", t);
            }
        });
    }

    private static void villages(ServerLevel level) {
        if (!(WorldBridge1122.wrap(level) instanceof WorldServer world)) return;
        try {
            world.mcc$tickVillages();
        } catch (Throwable t) {
            if (failures++ < 3) LOG.warn("The villages of {} failed to tick", level.dimension().location(), t);
        }
    }

    /**
     * The dimension a mod's {@code recreatePlayerEntity(player, dimension, conqueredEnd)} makes the player anew in: the one it names; without such a world
     * the player's own respawn dimension; where nobody respawns, the one its provider answers. (Read from 1.12.2's bytecode.)
     */
    static int respawnDimension(int asked, java.util.function.IntFunction<WorldProvider> providers, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP player) {
        WorldProvider provider = providers.apply(asked);
        if (provider == null) return player.getSpawnDimension();
        return provider.canRespawnHere() ? asked : provider.getRespawnDimension(player);
    }

    public static ServerPlayer respawn(net.minecraft.server.MinecraftServer server, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP player, int dimension, boolean conqueredEnd) {
        int id = respawnDimension(dimension, dim -> {
            ServerLevel level = WorldBridge1122.levelOf(server, dim);
            return level == null ? null : World.mcc$get$provider(WorldBridge1122.wrap(level));
        }, player);
        ServerLevel level = WorldBridge1122.levelOf(server, id);
        return org.kylebeep.legacyconnector.core.AskedRespawn.respawn(server.getPlayerList(), player.mcc$serverPlayer(), conqueredEnd,
                level != null ? level : server.overworld(), LegacySpawn1122::playerSpot);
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
            if (died == null || died.dimension() == Level.OVERWORLD || !(WorldBridge1122.wrap(died) instanceof WorldServer ws)) return;
            WorldProvider provider = World.mcc$get$provider(ws);
            if (provider == null) return;
            // another version's or a modern mod's dimension: the plain provider standing in for it has no say
            if (org.kylebeep.legacyconnector.v1_12_2.dimension.Dimensions1122.idOf(died.dimension().location()) == null && provider.getClass().getName().startsWith("legacyconnector.")) return;
            ServerLevel target = died;
            if (!provider.canRespawnHere()) {
                var player = EntityBridge1122.wrap(sp);
                int dim = player instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP mp ? provider.getRespawnDimension(mp) : 0;
                target = WorldBridge1122.levelOf(died.getServer(), dim);
                if (target == null) return;
            }
            // the layer already lands a death without a bed where vanilla put it; only a different answer moves the player
            if (target == sp.serverLevel()) return;
            net.minecraft.core.BlockPos spot = LegacySpawn1122.playerSpot(target, sp);
            if (spot == null) {
                target.getChunk(target.getSharedSpawnPos());
                spot = target.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, target.getSharedSpawnPos());
            }
            Vec3 at = Vec3.atBottomCenterOf(spot);
            sp.teleportTo(target, at.x, at.y, at.z, target.getSharedSpawnAngle(), 0.0F);
        } catch (Throwable t) {
            if (failures++ < 3) LOG.warn("A world provider's respawn rules failed; the player respawns at the world spawn", t);
        }
    }
}
