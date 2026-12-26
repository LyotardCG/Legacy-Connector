package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_20_1.ForgeApi1201;
import legacyconnector.v1_20_1.net.minecraftforge.event.entity.player.BonemealEvent;
import legacyconnector.v1_20_1.net.minecraftforge.event.entity.player.PlayerEvent$ItemPickupEvent;
import legacyconnector.v1_20_1.net.minecraftforge.eventbus.api.Event$Result;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Forge's pickup and bonemeal events. The rules around the entity (delay, target, ALLOW) are measured in the client scenario pickup1182-events. */
class PlayerItemEvents1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        if (dist.get(null) == null) dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        }
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void bothAreEventsOfALivingEntity() {
        assertTrue(LivingEvent.class.isAssignableFrom(PlayerEvent$ItemPickupEvent.class));
        assertTrue(LivingEvent.class.isAssignableFrom(BonemealEvent.class));
    }

    @Test
    void theEventHoldsWhatWasPickedUp() {
        ItemStack original = new ItemStack(Items.DIRT, 10), left = new ItemStack(Items.DIRT, 6);
        ItemStack picked = PlayerItemEvents1201.picked(original, left);
        assertSame(Items.DIRT, picked.getItem());
        assertEquals(4, picked.getCount());
        assertEquals(10, original.getCount());
        assertEquals(10, PlayerItemEvents1201.picked(original, ItemStack.EMPTY).getCount());
    }

    @Test
    void anItemMeantForAnotherPlayerFollowsTheModsVersion() {
        for (String old : List.of("1.16.5", "1.18.2", "1.19.2")) {
            assertTrue(PlayerItemEvents1201.mayTake(old, 200), old);
            assertTrue(!PlayerItemEvents1201.mayTake(old, 201), old);
        }
        assertTrue(!PlayerItemEvents1201.mayTake("1.20.1", 1));
        assertTrue(!PlayerItemEvents1201.mayTake("", 1));
    }

    @Test
    void aResultATranslatedModSetIsRead() {
        Object event = new Object();
        assertSame(Event$Result.DEFAULT, PlayerItemEvents1201.result(event, Event$Result.DEFAULT));
        ForgeApi1201.eventSetResult(event, Event$Result.ALLOW);
        assertSame(Event$Result.ALLOW, PlayerItemEvents1201.result(event, Event$Result.DEFAULT));
    }
}
