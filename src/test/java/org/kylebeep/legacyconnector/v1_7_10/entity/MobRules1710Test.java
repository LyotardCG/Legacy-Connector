package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_7_10.net.minecraft.inventory.InventoryBasic;
import legacyconnector.v1_7_10.net.minecraft.inventory.InventoryLargeChest;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityChest;
import net.minecraft.core.BlockPos;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.gui.LegacyInventoryContainer;
import testmod1710.Animals1710;
import testmod1710.MobRules1710;

/** Rules of 1.7.10's entity and inventory classes that hold for a mod's too, read from their bytecode. */
class MobRules1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    @Test
    void aMobIsAskedAboutEveryEffect() throws ReflectiveOperationException {
        var immune = HostedMob1710.of(MobRules1710.Immune.class);
        assertFalse(HostedMob1710.host(immune).addEffect(new MobEffectInstance(MobEffects.POISON, 100)));
        assertEquals(1, immune.asked);
        assertFalse(HostedMob1710.host(immune).hasEffect(MobEffects.POISON));
    }

    @Test
    void aHorseJumpsByItselfLikeAnyMob() throws ReflectiveOperationException {
        var horse = HostedMob1710.host(HostedMob1710.of(Animals1710.Horse.class));
        var strength = horse.getAttribute(Attributes.JUMP_STRENGTH);
        if (strength != null) strength.setBaseValue(1.0);
        assertEquals(0.42F, horse.getJumpPower(1.0F), 1.0E-6F);
    }

    @Test
    void whatArrivesKnowsWhichWayItWentIn() throws ReflectiveOperationException {
        var old = HostedMob1710.of(MobRules1710.Traveller.class);
        var arrived = HostedMob1710.of(MobRules1710.Traveller.class);
        old.enter(3);
        arrived.mcc$copyPortal(old);
        assertEquals(3, arrived.entered());
    }

    /** A chest of the game finds the windows over it by its own container. */
    @Test
    void aWindowOverChestsOfTheGameShowsThemselves() {
        var first = new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        var second = new ChestBlockEntity(BlockPos.ZERO.east(), Blocks.CHEST.defaultBlockState());
        var left = new TileEntityChest(first);
        var right = new TileEntityChest(second);
        assertSame(first, LegacyInventoryContainer.shown(left));
        var both = assertInstanceOf(CompoundContainer.class, LegacyInventoryContainer.shown(new InventoryLargeChest("both", left, right)));
        assertTrue(both.contains(first) && both.contains(second));
        var box = new InventoryBasic("box", false, 27);
        assertInstanceOf(LegacyInventoryContainer.class, LegacyInventoryContainer.shown(box));
        assertInstanceOf(LegacyInventoryContainer.class, LegacyInventoryContainer.shown(new InventoryLargeChest("mixed", left, box)));
    }
}
