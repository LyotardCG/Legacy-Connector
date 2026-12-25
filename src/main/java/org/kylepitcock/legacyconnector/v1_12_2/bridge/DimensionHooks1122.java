package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;
import legacyconnector.v1_12_2.net.minecraft.world.WorldServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.kylepitcock.legacyconnector.forge.compat.event.TickEvents.LevelTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 1.12.2 counterpart of the 1.7.10 DimensionHooks1710: provider respawn rules and stale teleporter portals. */
public final class DimensionHooks1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Dimensions");
    private static volatile int failures;

    private DimensionHooks1122() {}

    public static void register(IEventBus bus) {
        bus.addListener(DimensionHooks1122::onRespawn);
        org.kylepitcock.legacyconnector.v1_12_2.compat.StructureMarkers1122.register(bus);
        bus.addListener((net.minecraftforge.event.entity.living.LivingDeathEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) DIED_IN.put(sp.getUUID(), sp.serverLevel().dimension());
        });
        bus.addListener((LevelTickEvent.Post e) -> {
            if (!(e.getLevel() instanceof ServerLevel level) || (level.getGameTime() % 20L) != 0L) return;
            try {
                if (WorldBridge1122.wrap(level) instanceof WorldServer ws) ws.mcc$removeStalePortals(level.getGameTime());
            } catch (Throwable t) {
                if (failures++ < 3) LOG.warn("A teleporter's removeStalePortalLocations failed", t);
            }
        });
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
            ServerLevel target = died;
            if (!provider.canRespawnHere()) {
                var player = EntityBridge1122.wrap(sp);
                int dim = player instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP mp ? provider.getRespawnDimension(mp) : 0;
                target = WorldBridge1122.levelOf(died.getServer(), dim);
                if (target == null) return;
            }
            // the layer already lands a death without a bed where vanilla put it; only a different answer moves the player
            if (target == sp.serverLevel()) return;
            target.getChunk(target.getSharedSpawnPos());
            net.minecraft.core.BlockPos spot = target.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, target.getSharedSpawnPos());
            Vec3 at = Vec3.atBottomCenterOf(spot);
            sp.teleportTo(target, at.x, at.y, at.z, target.getSharedSpawnAngle(), 0.0F);
        } catch (Throwable t) {
            if (failures++ < 3) LOG.warn("A world provider's respawn rules failed; the player respawns at the world spawn", t);
        }
    }
}
