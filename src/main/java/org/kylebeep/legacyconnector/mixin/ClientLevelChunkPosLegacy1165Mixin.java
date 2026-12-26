package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.kylebeep.legacyconnector.v1_16_5.migrate.EntityChunkPos1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** 1.16.5's {@code ClientLevel.updateChunkPos(entity)}, a hook's way to keep an entity in its section ({@link EntityChunkPos1165}). */
@Mixin(value = ClientLevel.class, priority = 100)
public abstract class ClientLevelChunkPosLegacy1165Mixin implements EntityChunkPos1165.Level {
    /** 0 not asked yet, 1 nobody hooks the method, 2 a translated mixin does. */
    @Unique
    private static byte legacyconnector$chunkPosPath;

    @Unique
    private boolean legacyconnector$reached;

    @Override
    public boolean legacyconnector$mayChangeSection(Entity entity) {
        if (legacyconnector$chunkPosPath == 0) legacyconnector$chunkPosPath = LegacyHookTargets.hooked("net/minecraft/client/multiplayer/ClientLevel", "updateChunkPos",
                "(Lnet/minecraft/world/entity/Entity;)V") ? (byte) 2 : (byte) 1;
        if (legacyconnector$chunkPosPath == 1) return true;
        boolean outer = this.legacyconnector$reached; // a hook may move an entity itself
        this.legacyconnector$reached = false;
        try {
            this.updateChunkPos(entity);
            return this.legacyconnector$reached;
        } finally {
            this.legacyconnector$reached = outer;
        }
    }

    /** The section callback moves the entity once this ran to its end. */
    public void updateChunkPos(Entity entity) {
        this.legacyconnector$reached = true;
    }
}
