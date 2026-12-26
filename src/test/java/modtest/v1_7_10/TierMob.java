package modtest.v1_7_10;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/**
 * A mod mob whose held item is its own field, picked by a watched value (28). {@code latched}: it reloads itself from the watcher only when value 29
 * differs from its own mark, which is 1 on a new client copy and 0 on the server, and nothing ever writes 29 again: one reload per client copy.
 */
public class TierMob extends EntityLiving {
    private final boolean latched;
    private final ItemStack sword;
    private byte mark;
    private int flavour;
    private ItemStack held;

    public TierMob(boolean client, boolean latched, ItemStack sword) {
        super((World) null);
        this.latched = latched;
        this.sword = sword;
        mark = (byte) (client ? 1 : 0);
        getDataWatcher().addObject(29, Byte.valueOf(mark));
        getDataWatcher().addObject(28, Integer.valueOf(0));
    }

    public void setFlavour(int value) {
        getDataWatcher().updateObject(28, Integer.valueOf(value));
        flavour = value;
        if (value == 1) held = sword;
    }

    @Override
    public void onUpdate() {
        if (latched && mark == getDataWatcher().getWatchableObjectByte(29)) return;
        mark = getDataWatcher().getWatchableObjectByte(29);
        int now = getDataWatcher().getWatchableObjectInt(28);
        if (now != flavour) setFlavour(now);
    }

    @Override
    public ItemStack getHeldItem() {
        return held;
    }
}
