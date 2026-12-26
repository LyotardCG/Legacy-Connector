package org.kylebeep.legacyconnector.core;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraftforge.common.util.ITeleporter;

import java.util.function.Function;

/** Forge 1.20.1's stand-in for 1.21's DimensionTransition with DO_NOTHING: the entity lands where it is, with no portal and no sound. */
public record SameSpotTeleporter(PortalInfo info) implements ITeleporter {

    public static SameSpotTeleporter of(Entity e, float yaw, float pitch) {
        return new SameSpotTeleporter(new PortalInfo(e.position(), e.getDeltaMovement(), yaw, pitch));
    }

    public static SameSpotTeleporter of(Entity e, net.minecraft.world.phys.Vec3 at, float yaw, float pitch) {
        return new SameSpotTeleporter(new PortalInfo(at, e.getDeltaMovement(), yaw, pitch));
    }

    @Override
    public PortalInfo getPortalInfo(Entity entity, ServerLevel destination, Function<ServerLevel, PortalInfo> defaultPortalInfo) {
        return info;
    }

    @Override
    public boolean playTeleportSound(ServerPlayer player, ServerLevel source, ServerLevel destination) {
        return false;
    }
}
