package legacyconnector.v1_12_2.net.minecraft.village;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * 1.12.2 village list of a world: the modern villages, found through their meeting points (bells) in the point-of-interest data. A
 * village asked for once keeps its object while its bell stands, and what the points of interest do not know of it is saved with the world.
 */
public class VillageCollection extends legacyconnector.v1_12_2.net.minecraft.world.storage.WorldSavedData {
    private World world;
    /** 1.12's village clock: counted by tick() and saved as "Tick" (mods read it by reflection for villages of their own worlds). */
    private int tickCounter;
    /** The villages asked for so far, by their bell. */
    private final java.util.Map<BlockPos, Village> mcc$known = new java.util.LinkedHashMap<>();

    public VillageCollection(String name) {
        super(name);
    }

    public VillageCollection(World world) {
        super(world == null ? "villages" : fileNameForProvider(World.mcc$get$provider(world)));
        this.world = world;
    }

    public void setWorldsForAll(World world) {
        this.world = world;
        mcc$known.values().forEach(village -> village.setWorld(world));
    }

    private Village mcc$village(BlockPos bell) {
        return mcc$known.computeIfAbsent(bell, at -> {
            Village village = Village.mcc$at(world, at);
            village.tick(tickCounter);
            return village;
        });
    }

    private net.minecraft.server.level.ServerLevel mcc$level() {
        return world != null && world.mcc$level() instanceof net.minecraft.server.level.ServerLevel s ? s : null;
    }

    /** 1.12 collected villager positions to find doors; the modern game finds its own homes. */
    public void addToVillagerPositionList(BlockPos pos) {
    }

    public void tick() {
        ++tickCounter;
        mcc$known.values().forEach(village -> village.tick(tickCounter));
        if (tickCounter % 400 != 0) return;
        var level = mcc$level();
        if (level != null) mcc$known.keySet().removeIf(bell -> level.isLoaded(bell.mcc$modern())
                && !level.getPoiManager().existsAtPosition(net.minecraft.world.entity.ai.village.poi.PoiTypes.MEETING, bell.mcc$modern()));
        markDirty();
    }

    public List<Village> getVillageList() {
        List<Village> out = new ArrayList<>();
        var level = mcc$level();
        if (level == null) return out;
        for (var player : level.players()) {
            level.getPoiManager().findAll(h -> h.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.MEETING), p -> true, player.blockPosition(), 128,
                    net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).forEach(p -> {
                        BlockPos center = BlockPos.mcc$of(p);
                        for (Village v : out) if (v.getCenter().equals(center)) return;
                        out.add(mcc$village(center));
                    });
        }
        return out;
    }

    /** The village whose center is nearest {@code pos} within {@code radius} of its edge, or null. */
    public Village getNearestVillage(BlockPos pos, int radius) {
        var level = mcc$level();
        if (level == null || pos == null) return null;
        var found = level.getPoiManager().findClosest(h -> h.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.MEETING), pos.mcc$modern(), radius + 32,
                net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY);
        return found.map(p -> mcc$village(BlockPos.mcc$of(p))).orElse(null);
    }

    @Override
    public void readFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        tickCounter = tag.getInteger("Tick");
        var villages = tag.getTagList("Villages", 10);
        for (int i = 0; i < villages.tagCount(); ++i) {
            Village village = new Village();
            village.readVillageDataFromNBT(villages.getCompoundTagAt(i));
            mcc$known.put(village.getCenter(), village);
        }
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound writeToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        tag.setInteger("Tick", tickCounter);
        var villages = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList();
        for (Village village : mcc$known.values()) {
            if (!village.mcc$hasState()) continue;
            var saved = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound();
            village.writeVillageDataToNBT(saved);
            villages.appendTag(saved);
        }
        tag.setTag("Villages", villages);
        return tag;
    }

    public static String fileNameForProvider(legacyconnector.v1_12_2.net.minecraft.world.WorldProvider provider) {
        return "villages" + provider.getDimensionType().getSuffix();
    }
}
