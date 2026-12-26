package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.world.Nameable;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * 1.13's {@code IInteractionObject}: something that opens a container for a player and names its GUI. 1.14 replaced it with menu types and
 * {@code MenuProvider}; {@link Menus1132#openGui} opens one through a menu type of the layer. The methods keep their 1.13 ids (no later name exists).
 */
public interface InteractionObject1132 extends Nameable {
    /** {@code createContainer(inventory, player)}. */
    AbstractContainerMenu func_174876_a(Inventory inventory, Player player);

    /** {@code getGuiID()}: {@code "modid:name"}. */
    String func_174875_k();
}
