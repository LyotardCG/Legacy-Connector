package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.level.block.state.BlockState;

/** One entry of 1.15's {@code ClientboundChunkBlocksUpdatePacket.getUpdates()}; 1.16's section packet ({@code runUpdates}) replaced that packet. */
public final class LegacyBlocksUpdate1152 {
    private final BlockPos pos;
    private final BlockState state;

    private LegacyBlocksUpdate1152(BlockPos pos, BlockState state) {
        this.pos = pos;
        this.state = state;
    }

    public BlockPos getPos() {
        return pos;
    }

    public BlockState getBlock() {
        return state;
    }

    public static LegacyBlocksUpdate1152[] of(ClientboundSectionBlocksUpdatePacket packet) {
        List<LegacyBlocksUpdate1152> out = new ArrayList<>();
        packet.runUpdates((pos, state) -> out.add(new LegacyBlocksUpdate1152(pos.immutable(), state)));
        return out.toArray(new LegacyBlocksUpdate1152[0]);
    }
}
