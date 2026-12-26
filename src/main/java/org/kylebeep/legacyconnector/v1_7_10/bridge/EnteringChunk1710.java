package org.kylebeep.legacyconnector.v1_7_10.bridge;

import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_7_10.net.minecraftforge.event.entity.EntityEvent;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;

/**
 * Forge's {@code EntityEvent.EnteringChunk} (chunk loading carts and mobs follow their entity with it). Forge posted it in {@code Chunk.addEntity}: for an
 * entity put into the world, whose old chunk was still 0, 0, and for every change of the 16 block section it is in, up and down too.
 */
final class EnteringChunk1710 {
    private EnteringChunk1710() {}

    static void register(IEventBus game) {
        game.addListener((net.minecraftforge.event.entity.EntityEvent.EnteringSection e) -> {
            long now = e.getPackedNewPos();
            long before = e.getPackedOldPos();
            entered(e.getEntity(), SectionPos.x(now), SectionPos.z(now), SectionPos.x(before), SectionPos.z(before));
        });
        // after EntityJoinWorldEvent and only when nobody refused the entity
        game.addListener(EventPriority.LOWEST, (EntityJoinLevelEvent e) -> {
            Entity entity = e.getEntity();
            entered(entity, SectionPos.blockToSectionCoord(entity.getBlockX()), SectionPos.blockToSectionCoord(entity.getBlockZ()), 0, 0);
        });
    }

    private static void entered(Entity entity, int x, int z, int oldX, int oldZ) {
        if (!MinecraftForge.EVENT_BUS.mcc$hasListeners(EntityEvent.EnteringChunk.class)) return;
        var view = EntityBridge.wrap(entity);
        if (view != null) MinecraftForge.EVENT_BUS.post(new EntityEvent.EnteringChunk(view, x, z, oldX, oldZ));
    }
}
