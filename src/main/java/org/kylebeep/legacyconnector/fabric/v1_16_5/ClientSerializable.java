package org.kylebeep.legacyconnector.fabric.v1_16_5;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Fabric API 1.16.5's {@code BlockEntityClientSerializable} (gone since 1.18): a block entity with data of its own for the client. Fabric's mixins sent it;
 * here the loader gives each such class the four methods 1.21.1 asks ({@code forward/fabric-1.16.5/mc-defaults.tsv}, {@link FabricObjects1165}).
 */
public interface ClientSerializable {
    void fromClientTag(CompoundTag tag);

    CompoundTag toClientTag(CompoundTag tag);

    default void sync() {
        Level level = ((BlockEntity) this).getLevel();
        if (level == null) throw new NullPointerException("the block entity has no world yet");   // Fabric API's Preconditions.checkNotNull
        if (!(level instanceof ServerLevel server)) throw new IllegalStateException("Cannot call sync() on the logical client! Did you check world.isClient first?");
        server.getChunkSource().blockChanged(((BlockEntity) this).getBlockPos());
    }
}
