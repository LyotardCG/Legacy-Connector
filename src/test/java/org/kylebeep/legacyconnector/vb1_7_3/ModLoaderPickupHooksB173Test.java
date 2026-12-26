package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity;
import legacyconnector.vb1_7_3.net.minecraft.item.ItemStack;
import legacyconnector.vb1_7_3.net.minecraft.src.BaseMod;
import legacyconnector.vb1_7_3.net.minecraft.src.ModLoader;
import legacyconnector.vb1_7_3.net.minecraft.world.World;
import org.junit.jupiter.api.Test;

/** ModLoader's pickup and dispenser hooks reach the Beta mods that have them. */
class ModLoaderPickupHooksB173Test {
    private static class Quiet extends BaseMod {
        @Override public String Version(){return "fixture";}
    }
    private static final class Hooked extends Quiet {
        final List<String> seen=new ArrayList<>();
        @Override public void OnItemPickup(PlayerEntity player,ItemStack stack){seen.add("pickup "+stack.count);}
        @Override public boolean DispenseEntity(World world,double x,double y,double z,int xVel,int zVel,ItemStack stack){seen.add("dispense "+xVel);return xVel==1;}
    }

    @org.junit.jupiter.api.BeforeAll static void bootstrap() throws Exception { FurnaceAndHoeB173Test.bootstrap(); }

    @SuppressWarnings("unchecked")
    @Test void theHooksOfLoadedModsRun() throws Exception {
        var field=ContentB173.class.getDeclaredField("MODS");field.setAccessible(true);
        var mods=(java.util.Collection<BaseMod>)field.get(null);
        var quiet=new Quiet();var mod=new Hooked();
        try{
            mods.add(quiet);assertFalse(ItemEventsB173.anyOverrides("OnItemPickup"));
            mods.add(mod);assertTrue(ItemEventsB173.anyOverrides("OnItemPickup"));assertTrue(ItemEventsB173.anyOverrides("DispenseEntity"));
            var stack=new ItemStack(1,4,0);
            ModLoader.OnItemPickup(new PlayerEntity(null){},stack);
            assertTrue(ModLoader.DispenseEntity(null,0,0,0,1,0,stack));assertFalse(ModLoader.DispenseEntity(null,0,0,0,0,1,stack));
            assertEquals(List.of("pickup 4","dispense 1","dispense 0"),mod.seen);
        }finally{mods.remove(quiet);mods.remove(mod);}
    }
}
