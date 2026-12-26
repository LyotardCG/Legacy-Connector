package org.kylebeep.legacyconnector.core.client;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.block.model.BlockModelDefinition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * Multipart blockstate files in the old format of a hosted block. A 1.12 fence says {@code when north=true}; its modern block has the one property
 * {@code meta}, and the generated pack holds the translated file. The game reads the files of all packs, the last one wins. An old file with variants
 * loses all of them there (unknown property) and leaves the translated ones standing, but an old multipart file is only found unreadable when it is
 * baked: then the block is the missing model. That happens when the mods' resources lie above the generated pack in the player's list, or when a
 * resource pack made for the old mod has such a file. It is skipped here as the variants are.
 */
public final class ForeignMultiparts {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Models");
    private static final Set<Block> TOLD = ConcurrentHashMap.newKeySet();

    private ForeignMultiparts() {}

    /** Whether every condition of the multipart file can be asked of the block's states. */
    public static boolean readable(BlockModelDefinition file, StateDefinition<Block, BlockState> states) {
        try {
            for (var selector : file.getMultiPart().getSelectors()) selector.getPredicate(states);
            return true;
        } catch (RuntimeException e) {
            if (TOLD.add(states.getOwner())) LOG.info("Left out a multipart blockstate file in the format of the old game version: {}", e.getMessage());
            return false;
        }
    }
}
