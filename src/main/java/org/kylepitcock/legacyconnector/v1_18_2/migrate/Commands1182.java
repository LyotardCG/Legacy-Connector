package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.arguments.ResourceOrTagKeyArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Command-argument shortcuts of 1.18 that 1.19 dropped. */
public final class Commands1182 {
    private Commands1182() {}

    private static final DynamicCommandExceptionType INVALID_BIOME =
            new DynamicCommandExceptionType(id -> Component.translatable("commands.locate.biome.invalid", id));
    private static final DynamicCommandExceptionType INVALID_STRUCTURE =
            new DynamicCommandExceptionType(id -> Component.translatable("commands.locate.structure.invalid", id));

    /** 1.18's {@code ResourceOrTagLocationArgument.getBiome(context, name)}: a biome or biome tag argument, an invalid one failing as /locate's did. */
    public static ResourceOrTagKeyArgument.Result<Biome> getBiome(CommandContext<net.minecraft.commands.CommandSourceStack> context, String name) throws CommandSyntaxException {
        return ResourceOrTagKeyArgument.getResourceOrTagKey(context, name, Registries.BIOME, INVALID_BIOME);
    }

    /**
     * 1.18's {@code ResourceOrTagLocationArgument.getStructureFeature(context, name)}: a configured structure feature or its tag, which 1.19 made the
     * structure registry.
     */
    public static ResourceOrTagKeyArgument.Result<Structure> getStructureFeature(CommandContext<net.minecraft.commands.CommandSourceStack> context, String name) throws CommandSyntaxException {
        return ResourceOrTagKeyArgument.getResourceOrTagKey(context, name, Registries.STRUCTURE, INVALID_STRUCTURE);
    }
}
