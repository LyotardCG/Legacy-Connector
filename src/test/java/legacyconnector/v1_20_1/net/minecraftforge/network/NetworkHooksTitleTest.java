package legacyconnector.v1_20_1.net.minecraftforge.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.junit.jupiter.api.Test;

/**
 * Forge wrote an open-screen title through Gson, which carried a null title as {@code null}; 1.21.1's component codec throws on it and the player is
 * disconnected. A provider without a title opens with an empty one; everything else is the provider's.
 */
class NetworkHooksTitleTest {
    private static MenuProvider provider(Component title, int[] created) {
        return new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return title;
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
                created[0] = id;
                return null;
            }
        };
    }

    @Test
    void aProviderWithoutATitleOpensWithAnEmptyOne() {
        int[] created = {-1};
        MenuProvider titled = NetworkHooks.titled(provider(null, created));
        assertNotNull(titled.getDisplayName());
        assertEquals("", titled.getDisplayName().getString());
        assertNull(titled.createMenu(7, null, null));
        assertEquals(7, created[0], "the menu is the provider's");
    }

    @Test
    void aProviderWithATitleIsSentAsItIs() {
        MenuProvider own = provider(Component.literal("Trash"), new int[1]);
        assertSame(own, NetworkHooks.titled(own));
        assertNull(NetworkHooks.titled(null));
    }
}
