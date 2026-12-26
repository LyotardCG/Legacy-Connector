package legacyconnector.v1_12_2.net.minecraft.village;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * 1.12.2 village, mapped onto the modern village structure of points of interest: its center is a meeting point (village bell), its
 * doors are the beds (homes) around it, its villagers and iron golems the ones within its radius. Player reputation and the time villagers last
 * stopped breeding are kept here and saved with the world.
 */
public class Village {
    @Deprecated
    public World world;
    private World mcc$world;
    private BlockPos center = BlockPos.ORIGIN;
    private int villageRadius = 32;
    @Deprecated
    public int numIronGolems;
    private final Map<java.util.UUID, Integer> playerReputation = new HashMap<>();
    private int tickCounter;
    private int noBreedTicks;

    public Village() {
    }

    public Village(World world) {
        this.mcc$world = world;
    }

    public static Village mcc$at(World world, BlockPos center) {
        Village v = new Village(world);
        v.center = center;
        return v;
    }

    public static World mcc$get$world(Village v) {
        return v.mcc$world;
    }

    public static void mcc$set$world(Village v, World w) {
        v.mcc$world = w;
    }

    public static int mcc$get$numIronGolems(Village v) {
        return v.mcc$count(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityIronGolem.class);
    }

    public static void mcc$set$numIronGolems(Village v, int n) {
    }

    public void setWorld(World world) {
        this.mcc$world = world;
    }

    private net.minecraft.server.level.ServerLevel mcc$level() {
        return mcc$world != null && mcc$world.mcc$level() instanceof net.minecraft.server.level.ServerLevel s ? s : null;
    }

    /** Mods' own villagers and golems included. */
    private int mcc$count(Class<? extends legacyconnector.v1_12_2.net.minecraft.entity.Entity> type) {
        if (mcc$level() == null) return 0;
        return mcc$world.getEntitiesWithinAABB(type, new legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB(center.getX() - villageRadius, center.getY() - 4,
                center.getZ() - villageRadius, center.getX() + villageRadius, center.getY() + 4, center.getZ() + villageRadius)).size();
    }

    private List<net.minecraft.core.BlockPos> mcc$homes() {
        var level = mcc$level();
        if (level == null) return List.of();
        return level.getPoiManager().findAll(h -> h.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.HOME), p -> true, center.mcc$modern(),
                villageRadius, net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).toList();
    }

    /**
     * One village tick: forgets aggressors that are dead or older than 300 ticks, and every 20 ticks what it thinks of the players once no villager
     * is left. Doors and the golems of a village of doors are the game's own matter (the class comment).
     */
    public void tick(int tickCounter) {
        this.tickCounter = tickCounter;
        mcc$forgetAggressors();
        if (tickCounter % 20 == 0 && !playerReputation.isEmpty() && getNumVillagers() == 0) {
            var level = mcc$level();
            if (level == null || !org.kylebeep.legacyconnector.core.PendingEntities.around(level, center.getX(), center.getZ(), villageRadius)) playerReputation.clear();
        }
    }

    private void mcc$forgetAggressors() {
        if (mcc$aggressors.isEmpty()) return;
        var level = mcc$level();
        long now = level == null ? 0L : level.getGameTime();
        mcc$aggressors.removeIf(rec -> now - (Long) rec[1] > 300L || !((legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase) rec[0]).isEntityAlive());
    }

    public BlockPos getCenter() {
        return center;
    }

    public int getVillageRadius() {
        return villageRadius;
    }

    public int getNumVillageDoors() {
        return mcc$homes().size();
    }

    public int getTicksSinceLastDoorAdding() {
        return 0;
    }

    public int getNumVillagers() {
        return mcc$count(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityVillager.class);
    }

    public boolean isBlockPosWithinSqVillageRadius(BlockPos pos) {
        return center.distanceSq(pos) < (double) (villageRadius * villageRadius);
    }

    public List<VillageDoorInfo> getVillageDoorInfoList() {
        List<VillageDoorInfo> out = new ArrayList<>();
        for (var p : mcc$homes()) out.add(new VillageDoorInfo(BlockPos.mcc$of(p), legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.NORTH, tickCounter));
        return out;
    }

    public VillageDoorInfo getNearestDoor(BlockPos pos) {
        VillageDoorInfo best = null;
        int bestDist = Integer.MAX_VALUE;
        for (VillageDoorInfo d : getVillageDoorInfoList()) {
            int dist = d.getDistanceToDoorBlockSq(pos);
            if (dist < bestDist) {
                best = d;
                bestDist = dist;
            }
        }
        return best;
    }

    public VillageDoorInfo getDoorInfo(BlockPos pos) {
        return getNearestDoor(pos);
    }

    public VillageDoorInfo getExistedDoor(BlockPos pos) {
        if (center.distanceSq(pos) > (double) (villageRadius * villageRadius)) return null;
        for (VillageDoorInfo d : getVillageDoorInfoList()) {
            if (d.getDoorBlockPos().getX() == pos.getX() && d.getDoorBlockPos().getZ() == pos.getZ() && Math.abs(d.getDoorBlockPos().getY() - pos.getY()) <= 1) return d;
        }
        return null;
    }

    /** A random spot in the village where an entity of that size fits (1.12: ten tries). */
    public legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d findRandomSpawnPos(BlockPos pos, int x, int y, int z) {
        var level = mcc$level();
        java.util.Random rand = new java.util.Random();
        for (int i = 0; i < 10; ++i) {
            BlockPos p = pos.add(rand.nextInt(16) - 8, rand.nextInt(6) - 3, rand.nextInt(16) - 8);
            if (isBlockPosWithinSqVillageRadius(p) && level != null && level.noCollision(new net.minecraft.world.phys.AABB(p.getX(), p.getY(), p.getZ(),
                    p.getX() + x, p.getY() + y, p.getZ() + z)) && level.getBlockState(p.mcc$modern().below()).isSolid()) {
                return new legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d(p.getX(), p.getY(), p.getZ());
            }
        }
        return null;
    }

    /** Entities that attacked the village or its villagers and when (game time); they are forgotten after 300 ticks (1.12). */
    private final java.util.List<Object[]> mcc$aggressors = new java.util.ArrayList<>();

    /** The aggressor of the village nearest to the defender (1.12: the village's recorded attackers that are still alive and recent), or null. */
    public legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase findNearestVillageAggressor(legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase defender) {
        mcc$forgetAggressors();
        double best = Double.MAX_VALUE;
        legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase found = null;
        for (var rec : mcc$aggressors) {
            var who = (legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase) rec[0];
            double d = who.getDistanceSq(defender);
            if (d <= best) {
                found = who;
                best = d;
            }
        }
        return found;
    }

    /** The nearest player whose reputation in the village is low enough to be attacked on sight by the village's defender, or null. */
    public legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer getNearestTargetPlayer(legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase defender) {
        World w = mcc$world;
        if (w == null || defender == null) return null;
        double best = Double.MAX_VALUE;
        legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer found = null;
        for (var p : World.mcc$get$playerEntities(w)) {
            if (p == null || !isPlayerReputationTooLow(p.getName()) && !isPlayerReputationTooLow(p.getUniqueID())) continue;
            double d = p.getDistanceSq(defender);
            if (d <= best) {
                found = p;
                best = d;
            }
        }
        return found;
    }

    public boolean isPlayerReputationTooLow(java.util.UUID id) {
        return getPlayerReputation(id) <= -15;
    }

    public void addOrRenewAgressor(legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase entity) {
        var m = entity == null ? null : entity.mcc$entity;
        var level = mcc$level();
        if (entity != null && level != null) {
            mcc$aggressors.removeIf(rec -> rec[0] == entity);
            mcc$aggressors.add(new Object[] {entity, level.getGameTime()});
        }
        if (m instanceof net.minecraft.world.entity.LivingEntity l && level != null) {
            var c = center.mcc$modern();
            for (var golem : level.getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, new net.minecraft.world.phys.AABB(c).inflate(villageRadius))) {
                if (golem.getTarget() == null) golem.setTarget(l);
            }
        }
    }

    /** The player's id by the server's name list, or the id an offline player of that name has. */
    private java.util.UUID findUUID(String name) {
        var server = mcc$world == null ? null : mcc$world.getMinecraftServer();
        var profile = server == null ? null : server.getPlayerProfileCache().getGameProfileForUsername(name);
        return profile == null ? legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer.getOfflineUUID(name) : profile.getId();
    }

    public int getPlayerReputation(String name) {
        return getPlayerReputation(findUUID(name));
    }

    public int getPlayerReputation(java.util.UUID id) {
        Integer r = playerReputation.get(id);
        return r == null ? 0 : r;
    }

    public int modifyPlayerReputation(String name, int amount) {
        return modifyPlayerReputation(findUUID(name), amount);
    }

    public int modifyPlayerReputation(java.util.UUID id, int amount) {
        int r = net.minecraft.util.Mth.clamp(getPlayerReputation(id) + amount, -30, 10);
        playerReputation.put(id, r);
        return r;
    }

    public boolean isPlayerReputationTooLow(String name) {
        return isPlayerReputationTooLow(findUUID(name));
    }

    public void setDefaultPlayerReputation(int reputation) {
        for (java.util.UUID id : playerReputation.keySet()) modifyPlayerReputation(id, reputation);
    }

    /** Villagers breed, except in the 3600 ticks after {@link #endMatingSeason} (a villager was killed by a monster). */
    public boolean isMatingSeason() {
        return noBreedTicks == 0 || tickCounter - noBreedTicks >= 3600;
    }

    public void endMatingSeason() {
        noBreedTicks = tickCounter;
    }

    /** Whether the village holds something the world's points of interest do not know. */
    boolean mcc$hasState() {
        return noBreedTicks != 0 || !playerReputation.isEmpty();
    }

    /** 1.12.2's keys, without the counts and doors, which are taken from the world each time. */
    public void writeVillageDataToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound compound) {
        compound.setInteger("Radius", villageRadius);
        compound.setInteger("Tick", tickCounter);
        compound.setInteger("MTick", noBreedTicks);
        compound.setInteger("CX", center.getX());
        compound.setInteger("CY", center.getY());
        compound.setInteger("CZ", center.getZ());
        var players = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList();
        playerReputation.forEach((id, reputation) -> {
            var player = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound();
            player.setString("UUID", id.toString());
            player.setInteger("S", reputation);
            players.appendTag(player);
        });
        compound.setTag("Players", players);
    }

    public void readVillageDataFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound compound) {
        villageRadius = compound.getInteger("Radius");
        tickCounter = compound.getInteger("Tick");
        noBreedTicks = compound.getInteger("MTick");
        center = new BlockPos(compound.getInteger("CX"), compound.getInteger("CY"), compound.getInteger("CZ"));
        var players = compound.getTagList("Players", 10);
        for (int i = 0; i < players.tagCount(); ++i) {
            var player = players.getCompoundTagAt(i);
            playerReputation.put(player.hasKey("UUID") ? java.util.UUID.fromString(player.getString("UUID")) : findUUID(player.getString("Name")), player.getInteger("S"));
        }
    }

    public boolean isAnnihilated() {
        return getNumVillageDoors() == 0;
    }

    public <T> T getCapability(legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.Capability<T> capability,
            legacyconnector.v1_12_2.net.minecraft.util.EnumFacing facing) {
        return null;
    }

    public boolean hasCapability(legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.Capability<?> capability,
            legacyconnector.v1_12_2.net.minecraft.util.EnumFacing facing) {
        return false;
    }
}
