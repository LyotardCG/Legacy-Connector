package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;
import legacyconnector.v1_7_10.net.minecraft.world.WorldServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.entity.player.PlayerRespawnPositionEvent;
import net.minecraftforge.event.tick.LevelTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Hooks of a mod's world provider and teleporters that 1.7.10's server called and NeoForge does not:
 * <ul>
 *   <li>{@code WorldProvider.canRespawnHere} / {@code getRespawnDimension}: {@code ServerConfigurationManager.respawnPlayer} respawned a player who
 *       had no valid bed in the dimension they died in when that provider said so (else in {@code getRespawnDimension}, the overworld). Here it is
 *       NeoForge's {@link PlayerRespawnPositionEvent}, which only decides when the player has no usable respawn block. Beds in a dimension that cannot
 *       be respawned in explode: the dimension type's {@code bed_works} is the provider's answer (see {@code LegacyDimensions}).</li>
 *   <li>{@code Teleporter.removeStalePortalLocations}: {@code WorldServer.tick} called it on the world's teleporter and on every teleporter a
 *       mod passed to a transfer (Forge's {@code customTeleporters}).</li>
 * </ul>
 */
public final class DimensionHooks1710 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Dimensions");
    private static volatile int failures;
    private static int diag;

    private DimensionHooks1710() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(DimensionHooks1710::onRespawnPosition);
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

    private static void onRespawnPosition(PlayerRespawnPositionEvent e) {
        try {
            if (!(e.getEntity() instanceof ServerPlayer sp) || e.isFromEndFight()) return;
            DimensionTransition original = e.getDimensionTransition();
            if (diag++ < 12) {
                LOG.info("respawn position event: died in {}, vanilla transition to {} (missing respawn block: {}, stored respawn {} in {}, forced {})",
                        sp.serverLevel().dimension().location(), original.newLevel().dimension().location(), original.missingRespawnBlock(), sp.getRespawnPosition(),
                        sp.getRespawnDimension().location(), sp.isRespawnForced());
            }
            // a valid bed (or anchor) decides, as the stored bed of the dimension did (without a stored one the transition is not marked as missing)
            if (sp.getRespawnPosition() != null && !original.missingRespawnBlock()) return;
            ServerLevel died = sp.serverLevel();
            if (died.dimension() == Level.OVERWORLD || !(World.mcc$wrap(died) instanceof WorldServer ws)) return;
            WorldProvider provider = World.mcc$get$provider(ws);
            if (provider == null) return;
            ServerLevel target = died;
            if (!provider.canRespawnHere()) {
                var player = EntityBridge.wrap(sp);
                int dim = player instanceof legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP mp ? provider.getRespawnDimension(mp) : 0;
                target = DimensionBridge.level(died.getServer(), dim);
                if (target == null) return;
            }
            // the layer already lands a death without a bed in the dimension it happened in; only a different answer needs a transition
            if (target == original.newLevel()) return;
            net.minecraft.core.BlockPos spot = EntityBridge.safeSpot(target, target.getSharedSpawnPos());
            e.setDimensionTransition(new DimensionTransition(target, Vec3.atBottomCenterOf(spot), Vec3.ZERO, target.getSharedSpawnAngle(), 0.0F,
                    original.missingRespawnBlock(), original.postDimensionTransition()));
        } catch (Throwable t) {
            if (failures++ < 3) LOG.warn("A world provider's respawn rules failed; the player respawns at the world spawn", t);
        }
    }
}
