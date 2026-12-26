package legacyconnector.v1_12_2.net.minecraft.item;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;

/**
 * 1.12.2 music discs: a sound and a display name, looked up by sound. Playing one in a modern jukebox needs a data-driven jukebox song,
 * which legacy discs do not register, so a jukebox does not take them.
 */
public class ItemRecord extends Item {
    private static final Map<SoundEvent, ItemRecord> RECORDS = new HashMap<>();
    private final SoundEvent sound;
    private final String displayName;

    protected ItemRecord(String recordName, SoundEvent soundIn) {
        this.displayName = "item.record." + recordName + ".desc";
        this.sound = soundIn;
        this.maxStackSize = 1;
        setCreativeTab(legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs.MISC);
        synchronized (RECORDS) {
            RECORDS.put(soundIn, this);
        }
    }

    public static java.util.List<ItemRecord> mcc$all() {
        synchronized (RECORDS) {
            return new java.util.ArrayList<>(RECORDS.values());
        }
    }

    public String mcc$descriptionKey() {
        return displayName;
    }

    public String getRecordNameLocal() {
        return legacyconnector.v1_12_2.net.minecraft.util.text.translation.I18n.translateToLocal(displayName);
    }

    public SoundEvent getSound() {
        return sound;
    }

    public static ItemRecord getBySound(SoundEvent soundIn) {
        synchronized (RECORDS) {
            return RECORDS.get(soundIn);
        }
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.RARE;
    }

    /** Puts a mod's disc into an empty vanilla jukebox and starts its song (1.20.1 jukeboxes only take RecordItem themselves). */
    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult onItemUse(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player,
            legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos,
            legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing facing, float hitX, float hitY, float hitZ) {
        var level = world.mcc$level();
        var at = pos.mcc$modern();
        if (level == null || !(level.getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.JukeboxBlockEntity jukebox) || !jukebox.getFirstItem().isEmpty()) {
            return legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.PASS;
        }
        if (world.isRemote) return legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.SUCCESS;
        ItemStack held = player.getHeldItem(hand);
        jukebox.setRecordWithoutPlaying(org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(held).copyWithCount(1));
        level.setBlock(at, level.getBlockState(at).setValue(net.minecraft.world.level.block.JukeboxBlock.HAS_RECORD, true), 3);
        if (sound != null && sound.mcc$event() != null) org.kylebeep.legacyconnector.v1_7_10.bridge.Records1710.playLoose(level, at, sound.mcc$event());
        held.shrink(1);
        return legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.SUCCESS;
    }
}
