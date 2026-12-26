package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.authlib.GameProfile;
import java.util.Map;
import java.util.UUID;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.AServerPlayer;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** A player a mod writes into a tag of its own, and reads from it: the keys the old game's player had. */
class PlayerKeys1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** The mixin that gives entities their view slot is not applied in a unit test. */
    private static final class APlayer extends Player implements org.kylebeep.legacyconnector.core.perf.LegacySlot {
        private Object view;

        APlayer(Level level) {
            super(level, BlockPos.ZERO, 0.0F, new GameProfile(new UUID(3, 4), "Somebody"));
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return false;
        }

        @Override
        public Object legacyconnector$slot1710() {
            return view;
        }

        @Override
        public void legacyconnector$setSlot1710(Object value) {
            view = value;
        }
    }

    private static final class View extends EntityPlayer {
        View(Player modern) {
            super(modern);
        }
    }

    @Test
    void whatAPlayerHasComesBack() throws ReflectiveOperationException {
        var modern = new APlayer(BlocksLevel.of(Map.of()));
        modern.getInventory().setItem(4, new ItemStack(Items.DIAMOND, 7));
        modern.getInventory().selected = 4;
        modern.getEnderChestInventory().setItem(2, new ItemStack(Items.EMERALD, 5));
        modern.experienceLevel = 12;
        modern.experienceProgress = 0.5F;
        modern.totalExperience = 300;
        modern.setScore(41);
        modern.getFoodData().setFoodLevel(9);
        var tag = new NBTTagCompound();
        new View(modern).writeEntityToNBT(tag);
        assertEquals(12, tag.getInteger("XpLevel"));
        assertEquals(0.5F, tag.getFloat("XpP"));
        assertEquals(300, tag.getInteger("XpTotal"));
        assertEquals(4, tag.getInteger("SelectedItemSlot"));
        assertEquals(9, tag.getInteger("foodLevel"));
        for (String key : new String[] {"Inventory", "Sleeping", "SleepTimer", "Spawns", "abilities", "EnderItems"}) assertTrue(tag.hasKey(key), key);
        assertFalse(tag.hasKey("SpawnX"), "no spawn point of its own");

        var back = new APlayer(BlocksLevel.of(Map.of()));
        back.getInventory().setItem(0, new ItemStack(Items.DIRT));
        new View(back).readEntityFromNBT(tag);
        assertTrue(back.getInventory().getItem(0).isEmpty(), "the list replaces what was there");
        assertEquals(Items.DIAMOND, back.getInventory().getItem(4).getItem());
        assertEquals(7, back.getInventory().getItem(4).getCount());
        assertEquals(4, back.getInventory().selected);
        assertEquals(Items.EMERALD, back.getEnderChestInventory().getItem(2).getItem());
        assertEquals(5, back.getEnderChestInventory().getItem(2).getCount());
        assertEquals(12, back.experienceLevel);
        assertEquals(0.5F, back.experienceProgress);
        assertEquals(300, back.totalExperience);
        assertEquals(41, back.getScore());
        assertEquals(9, back.getFoodData().getFoodLevel());
    }

    /** The modern player saves all this itself. */
    @Test
    void theLayersOwnSaveHasNoneOfIt() throws ReflectiveOperationException {
        var tag = new NBTTagCompound();
        new View(new APlayer(BlocksLevel.of(Map.of()))).mcc$writeEntityToNBT(tag);
        for (String key : new String[] {"Inventory", "XpLevel", "EnderItems", "Score", "foodLevel"}) assertFalse(tag.hasKey(key), key);
    }

    @Test
    void aServerPlayersGameModeComesBack() throws ReflectiveOperationException {
        var creative = AServerPlayer.of(BlocksLevel.of(Map.of()), GameType.CREATIVE);
        var tag = new NBTTagCompound();
        new EntityPlayerMP(creative).writeEntityToNBT(tag);
        assertEquals(1, tag.getInteger("playerGameType"));
        var back = AServerPlayer.of(BlocksLevel.of(Map.of()), GameType.SURVIVAL);
        new EntityPlayerMP(back).readEntityFromNBT(tag);
        assertEquals(GameType.CREATIVE, back.gameMode.getGameModeForPlayer());
        assertEquals(1, back.modeSet);
    }

    /** The layer's own save has the mode from the modern player, and its load applies it itself. */
    @Test
    void theLayersOwnSaveLeavesTheGameModeAlone() throws ReflectiveOperationException {
        var player = AServerPlayer.of(BlocksLevel.of(Map.of()), GameType.CREATIVE);
        var tag = new NBTTagCompound();
        new EntityPlayerMP(player).mcc$writeEntityToNBT(tag);
        assertFalse(tag.hasKey("playerGameType"));
        tag.setInteger("playerGameType", 2);
        new EntityPlayerMP(player).mcc$readEntityFromNBT(tag);
        assertEquals(0, player.modeSet);
    }
}
