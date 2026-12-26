package modtest.v1_7_10;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.authlib.GameProfile;
import java.lang.reflect.Modifier;
import java.util.UUID;
import legacyconnector.v1_7_10.net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge;

/** A mod subclass of a client player class, constructed as the view of the game's player, reads that player's inventory and abilities. */
class SwappedClientPlayerViewTest {
    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static final class ModPlayer extends EntityOtherPlayerMP {
        ModPlayer(GameProfile profile) {
            super(null, profile);
        }
    }

    /** A player without a level that has only an inventory, abilities and food. */
    private static RemotePlayer hollow() throws Exception {
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        var unsafe = (sun.misc.Unsafe) f.get(null);
        var player = (RemotePlayer) unsafe.allocateInstance(RemotePlayer.class);
        for (var field : Player.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            Object value = field.getType() == Inventory.class ? new Inventory(player) : field.getType() == Abilities.class ? new Abilities()
                    : field.getType() == FoodData.class ? new FoodData() : null;
            if (value != null) unsafe.putObject(player, unsafe.objectFieldOffset(field), value);
        }
        return player;
    }

    @Test
    void theViewReadsTheViewedPlayer() throws Exception {
        RemotePlayer player = hollow();
        var profile = new GameProfile(new UUID(1, 2), "someone");
        var view = (ModPlayer) EntityBridge.construct(player, () -> new ModPlayer(profile));
        assertSame(player, view.mcc$player());
        assertNull(view.inventory.getStackInSlot(3));
        player.getInventory().items.set(3, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK, 16));
        assertEquals(16, legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$get$stackSize(view.inventory.getStackInSlot(3)));
        player.getAbilities().instabuild = true;
        assertTrue(legacyconnector.v1_7_10.net.minecraft.entity.player.PlayerCapabilities.mcc$get$isCreativeMode(view.capabilities));
    }
}
