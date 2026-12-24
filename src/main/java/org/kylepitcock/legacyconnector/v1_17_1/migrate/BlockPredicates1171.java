package org.kylepitcock.legacyconnector.v1_17_1.migrate;

import java.util.function.Predicate;
import net.minecraft.commands.arguments.blocks.BlockPredicateArgument;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;

/**
 * 1.16/1.17's {@code BlockPredicateArgument.Result.create(tagContainer)}: a parsed block predicate (from a command or a config string) became a test
 * once the tags it names were looked up in the given tag container. 1.18 made the parsed result the test itself: its tags are registry tag holders,
 * resolved when it tests a block. So the result answers for itself; the container (the level's tags, {@link TagContainer1171}) adds nothing.
 */
public final class BlockPredicates1171 {
    private BlockPredicates1171() {}

    public static Predicate<BlockInWorld> create(BlockPredicateArgument.Result result, TagContainer1171 tags) {
        return result;
    }

    /** 1.18.2's {@code Result.create(Registry<Block>)} (the registry its tags were read from): the result is the test since 1.19. */
    public static Predicate<BlockInWorld> create(BlockPredicateArgument.Result result, net.minecraft.core.Registry<?> blocks) {
        return result;
    }
}
