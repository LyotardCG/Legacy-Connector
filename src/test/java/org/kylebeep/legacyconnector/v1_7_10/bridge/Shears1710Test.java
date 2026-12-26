package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.authlib.GameProfile;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.util.OpenItemRegistry;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter;

/** Forge 1.7.10's shears gave what an IShearable block says before anyone asked for the game mode. */
class Shears1710Test {
    private static final BlockPos AT = new BlockPos(3, 70, -5);
    private OpenItemRegistry items;

    @BeforeEach
    void open() throws Exception {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
        items = OpenItemRegistry.open();
    }

    @AfterEach
    void close() throws Exception {
        items.restore();
    }

    private static final class Creative extends Player {
        Creative(Level level) {
            super(level, BlockPos.ZERO, 0.0F, new GameProfile(new UUID(5, 6), "Builder"));
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return true;
        }
    }

    private static BlocksLevel broken(ItemStack tool) throws Exception {
        var state = LegacyBlockAdapter.create(new testmod1710.Hedge1710()).block().defaultBlockState();
        var level = BlocksLevel.of(Map.of(AT, state));
        Allocated.set(level, Level.class, "random", RandomSource.create(1));
        var player = new Creative(level);
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        Shears1710.beforeBreak(new BlockEvent.BreakEvent(level, AT, state, player));
        return level;
    }

    @Test
    void aCreativePlayersShearsTakeItToo() throws Exception {
        var level = broken(new ItemStack(Items.SHEARS));
        assertEquals(1, level.added.size());
        var item = (ItemEntity) level.added.get(0);
        assertEquals("2 minecraft:stick", item.getItem().toString());
        assertTrue(item.hasPickUpDelay());
        assertTrue(item.getX() >= 3.15 && item.getX() < 3.85 && item.getY() >= 70.15 && item.getZ() < -4.15, item.position().toString());
    }

    @Test
    void anotherToolTakesNothing() throws Exception {
        assertTrue(broken(new ItemStack(Items.DIAMOND_AXE)).added.isEmpty());
    }

    /** ForgeHooks.onBlockBreakEvent only posted the event: a mod that asks with it breaks nothing yet. */
    @Test
    void aModThatOnlyAsksGetsNoDrops() throws Exception {
        var f = legacyconnector.v1_7_10.net.minecraftforge.common.ForgeHooks.class.getDeclaredField("mcc$legacyBreakDepth");
        f.setAccessible(true);
        @SuppressWarnings("unchecked")
        var depth = (ThreadLocal<Integer>) f.get(null);
        depth.set(1);
        try {
            assertTrue(broken(new ItemStack(Items.SHEARS)).added.isEmpty());
        } finally {
            depth.set(0);
        }
    }
}
