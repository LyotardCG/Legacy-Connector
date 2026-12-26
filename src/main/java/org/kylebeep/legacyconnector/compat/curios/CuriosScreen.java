package org.kylebeep.legacyconnector.compat.curios;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Opens Curios' inventory for a player, where the baubles are worn now. Curios' API has no call for it, so its menu provider (the one its own
 * key and inventory button end up at) is made by name; when Curios is missing or renamed it nothing opens.
 */
public final class CuriosScreen {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Curios");
    private static final String PROVIDER = "top.theillusivec4.curios.common.inventory.container.CuriosContainerProvider";
    private static boolean reported;

    private CuriosScreen() {}

    public static boolean open(ServerPlayer player) {
        try {
            MenuProvider provider = (MenuProvider) Class.forName(PROVIDER).getConstructor().newInstance();
            return player.openMenu(provider).isPresent();
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            if (!reported) LOG.warn("A mod asked for the baubles inventory, but Curios' screen could not be opened: {}", e.toString());
            reported = true;
            return false;
        }
    }
}
