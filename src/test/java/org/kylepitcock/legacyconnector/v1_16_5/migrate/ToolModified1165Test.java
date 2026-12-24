package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ItemAbilities;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testentries.StrippableBlock1165;

/** Loss row 9: a Forge 36 tool modification override answers the three abilities 1.16 had, simulated or not; other abilities never reach it. */
class ToolModified1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static StrippableBlock1165 block() throws Exception {
        java.lang.reflect.Field frozen = net.minecraft.core.MappedRegistry.class.getDeclaredField("frozen");
        frozen.setAccessible(true);
        java.lang.reflect.Field intrusive = net.minecraft.core.MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
        intrusive.setAccessible(true);
        var blocks = BuiltInRegistries.BLOCK;
        boolean wasFrozen = frozen.getBoolean(blocks);
        Object before = intrusive.get(blocks);
        frozen.setBoolean(blocks, false);
        intrusive.set(blocks, new java.util.IdentityHashMap<>());
        try {
            return new StrippableBlock1165();
        } finally {
            intrusive.set(blocks, before);
            frozen.setBoolean(blocks, wasFrozen);
        }
    }

    @Test
    void onlyThe116AbilitiesReachTheOverride() throws Exception {
        StrippableBlock1165 block = block();
        UseOnContext context = new UseOnContext(null, null, InteractionHand.MAIN_HAND, new ItemStack(Items.STICK),
                new BlockHitResult(Vec3.ZERO, Direction.UP, BlockPos.ZERO, false));
        var state = block.defaultBlockState();
        assertSame(Blocks.DIAMOND_BLOCK.defaultBlockState(), block.getToolModifiedState(state, context, ItemAbilities.AXE_STRIP, false));
        assertEquals(ToolType1165.AXE, block.asked);
        assertSame(Blocks.DIAMOND_BLOCK.defaultBlockState(), block.getToolModifiedState(state, context, ItemAbilities.HOE_TILL, true), "a simulated question");
        assertEquals(ToolType1165.HOE, block.asked);
        block.asked = null;
        assertNull(block.getToolModifiedState(state, context, ItemAbilities.AXE_SCRAPE, false), "NeoForge's own answer: a stick cannot scrape");
        assertNull(block.asked, "1.16 never asked the override about scraping");
    }
}
