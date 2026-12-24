package legacyconnector.v1_20_1.net.minecraftforge.event.entity.player;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Forge 1.20.1's bucket event (NeoForge 1.21.1 dropped it), posted where Forge posted it ({@code ForgeApiTail1201.onBucketUse}, from vanilla buckets'
 * use and from translated mods' own buckets). Cancelable; a handler's {@code setResult(ALLOW)} with a filled bucket replaces the empty one.
 */
public class FillBucketEvent extends PlayerEvent implements net.neoforged.bus.api.ICancellableEvent {
    private final ItemStack current;
    private final HitResult target;
    private final Level level;
    private ItemStack result;

    public FillBucketEvent(Player player, ItemStack current, Level level, HitResult target) {
        super(player);
        this.current = current;
        this.level = level;
        this.target = target;
    }

    public ItemStack getEmptyBucket() {
        return current;
    }

    public HitResult getTarget() {
        return target;
    }

    public Level getLevel() {
        return level;
    }

    public ItemStack getFilledBucket() {
        return result;
    }

    public void setFilledBucket(ItemStack bucket) {
        this.result = bucket;
    }
}
