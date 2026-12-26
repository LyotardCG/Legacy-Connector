package testmod1122;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecartChest;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's chest cart that notes for whom its loot is rolled. */
public class LootCart1122 extends EntityMinecartChest {
    public List<EntityPlayer> openers;

    public LootCart1122(World world) {
        super(world);
    }

    @Override
    public void addLoot(EntityPlayer player) {
        if (openers == null) openers = new ArrayList<>();
        openers.add(player);
    }
}
