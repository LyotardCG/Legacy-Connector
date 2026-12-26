package legacyconnector.v1_7_10.net.minecraft.world;

import legacyconnector.v1_7_10.net.minecraft.util.Direction;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;

/**
 * Places an entity that arrives in a dimension (vanilla: finds or builds a nether portal). Mods subclass it for
 * their own portals; {@code ServerConfigurationManager.transferPlayerToDimension} calls {@link #placeInPortal} after
 * moving the entity into the target world, as 1.7.10 did.
 */
public class Teleporter {
    protected final WorldServer worldServerInstance;
    protected final Random random;
    /** Portals found or built, by chunk-coordinate key (mods cache their own portals here, as vanilla did). */
    public final legacyconnector.v1_7_10.net.minecraft.util.LongHashMap destinationCoordinateCache = new legacyconnector.v1_7_10.net.minecraft.util.LongHashMap();
    /** The keys of {@link #destinationCoordinateCache}, for removing stale portals. */
    public final java.util.List destinationCoordinateKeys = new java.util.ArrayList();

    public Teleporter(WorldServer world) {
        this.worldServerInstance = world;
        this.random = new Random(world == null ? 0L : world.getSeed());
    }

    public void placeInPortal(Entity entity, double x, double y, double z, float yaw) {
        // A 1.2.5 mod teleporter (Twilight Forest, Tropicraft) overrides the three hooks below, which the 1.2.5 game called with the world and the entity; the layer's dimension travel reaches them here.
        // 1.2.5's teleporter was made without a world (`new Teleporter()`): the hooks get the one the entity has been moved to.
        // One that has none of them gets the flow below: the nether portal search of the game itself.
        World world = worldServerInstance != null || entity == null || entity.mcc$entity == null ? worldServerInstance : World.mcc$wrap(entity.mcc$entity.level());
        mcc125$onDimensionChanged(world, entity);
        if (mcc$has125Hooks()) return;
        // 1.7.10's own flow (a mod teleporter that extends this class and overrides only the two hooks relies on it)
        if (worldServerInstance != null && World.mcc$get$provider(worldServerInstance).dimensionId != 1) {
            if (!placeInExistingPortal(entity, x, y, z, yaw)) {
                makePortal(entity);
                placeInExistingPortal(entity, x, y, z, yaw);
            }
        } else if (worldServerInstance != null && entity != null && entity.mcc$entity != null
                && worldServerInstance.mcc$fullLevel() instanceof net.minecraft.server.level.ServerLevel end && end.dimension() == net.minecraft.world.level.Level.END) {
            // no portal search in the End: its platform is built under who has just arrived at the entrance
            var place = worldServerInstance.getEntrancePortalLocation();
            if (place != null) org.kylebeep.legacyconnector.core.LegacyTravel.onEndPlatform(end, entity.mcc$entity,
                    new net.minecraft.core.BlockPos(place.posX, place.posY, place.posZ));
        }
    }

    /** Whether the class brings one of the three 1.2.5 hooks: it places its travellers by them alone. */
    private boolean mcc$has125Hooks() {
        for (Class<?> c = getClass(); c != null && c != Teleporter.class; c = c.getSuperclass()) {
            for (var m : c.getDeclaredMethods()) if (m.getName().startsWith("mcc125$")) return true;
        }
        return false;
    }

    /** 1.2.5's {@code placeInPortal(world, entity)}: find a portal, else make one and find it. A mod's override is emitted by the loader under this name. */
    public void mcc125$onDimensionChanged(World world, Entity entity) {
        if (!mcc125$findNetherPortal(world, entity)) {
            mcc125$generateNetherPortal(world, entity);
            mcc125$findNetherPortal(world, entity);
        }
    }

    /** 1.2.5's {@code placeInExistingPortal(world, entity)}: true when the entity was put at a portal. */
    public boolean mcc125$findNetherPortal(World world, Entity entity) {
        return false;
    }

    /** 1.2.5's {@code makePortal(world, entity)}. */
    public boolean mcc125$generateNetherPortal(World world, Entity entity) {
        return false;
    }

    private net.minecraft.server.level.ServerLevel mcc$level() {
        return worldServerInstance != null && worldServerInstance.mcc$fullLevel() instanceof net.minecraft.server.level.ServerLevel level ? level : null;
    }

    /** The original's measure: from the middle of the portal block to the entity. */
    private static double mcc$distance(net.minecraft.core.BlockPos portal, double x, double y, double z) {
        double dx = portal.getX() + 0.5D - x, dy = portal.getY() + 0.5D - y, dz = portal.getZ() + 0.5D - z;
        return dx * dx + dy * dy + dz * dz;
    }

    private void mcc$remember(long key, net.minecraft.core.BlockPos portal) {
        destinationCoordinateCache.add(key, new PortalPosition(portal.getX(), portal.getY(), portal.getZ(), worldServerInstance.getTotalWorldTime()));
        destinationCoordinateKeys.add(key);
    }

    /** Puts the entity in front of the nearest nether portal within 128 blocks, its motion and view turned with the portal; false when there is none. */
    public boolean placeInExistingPortal(Entity entity, double x, double y, double z, float yaw) {
        var level = mcc$level();
        if (level == null || entity == null) return false;
        double ex = Entity.mcc$get$posX(entity), ey = Entity.mcc$get$posY(entity), ez = Entity.mcc$get$posZ(entity);
        long key = ChunkCoordIntPair.chunkXZ2Int(net.minecraft.util.Mth.floor(ex), net.minecraft.util.Mth.floor(ez));
        int px, py, pz;
        if (destinationCoordinateCache.containsItem(key)) {
            PortalPosition known = (PortalPosition) destinationCoordinateCache.getValueByKey(key);
            px = known.posX;
            py = known.posY;
            pz = known.posZ;
            known.lastUpdateTime = worldServerInstance.getTotalWorldTime();
        } else {
            var found = org.kylebeep.legacyconnector.core.LegacyPortals.nearest(level, net.minecraft.core.BlockPos.containing(ex, ey, ez), p -> mcc$distance(p, ex, ey, ez));
            if (found == null) return false;
            mcc$remember(key, found);
            px = found.getX();
            py = found.getY();
            pz = found.getZ();
        }
        double toX = px + 0.5D, toY = py + 0.5D, toZ = pz + 0.5D;
        int out = -1;
        if (mcc$portal(level, px - 1, py, pz)) out = 2;
        if (mcc$portal(level, px + 1, py, pz)) out = 0;
        if (mcc$portal(level, px, py, pz - 1)) out = 3;
        if (mcc$portal(level, px, py, pz + 1)) out = 1;
        int in = entity.getTeleportDirection();
        if (out > -1) {
            int left = Direction.rotateLeft[out];
            int outX = Direction.offsetX[out], outZ = Direction.offsetZ[out], leftX = Direction.offsetX[left], leftZ = Direction.offsetZ[left];
            boolean sideShut = mcc$shut(px + outX + leftX, py, pz + outZ + leftZ), frontShut = mcc$shut(px + outX, py, pz + outZ);
            if (sideShut && frontShut) {
                // walled up on this side: out at the other
                out = Direction.rotateOpposite[out];
                left = Direction.rotateOpposite[left];
                outX = Direction.offsetX[out];
                outZ = Direction.offsetZ[out];
                leftX = Direction.offsetX[left];
                leftZ = Direction.offsetZ[left];
                px -= leftX;
                toX -= leftX;
                pz -= leftZ;
                toZ -= leftZ;
                sideShut = mcc$shut(px + outX + leftX, py, pz + outZ + leftZ);
                frontShut = mcc$shut(px + outX, py, pz + outZ);
            }
            float along = 0.5F, forward = 0.5F;
            if (!sideShut && frontShut) along = 1.0F;
            else if (sideShut && !frontShut) along = 0.0F;
            else if (sideShut) forward = 0.0F;
            toX += leftX * along + forward * outX;
            toZ += leftZ * along + forward * outZ;
            float xx = 0.0F, zz = 0.0F, xz = 0.0F, zx = 0.0F;
            if (out == in) {
                xx = 1.0F;
                zz = 1.0F;
            } else if (out == Direction.rotateOpposite[in]) {
                xx = -1.0F;
                zz = -1.0F;
            } else if (out == Direction.rotateRight[in]) {
                xz = 1.0F;
                zx = -1.0F;
            } else {
                xz = -1.0F;
                zx = 1.0F;
            }
            double mx = Entity.mcc$get$motionX(entity), mz = Entity.mcc$get$motionZ(entity);
            Entity.mcc$set$motionX(entity, mx * xx + mz * zx);
            Entity.mcc$set$motionZ(entity, mx * xz + mz * zz);
            Entity.mcc$set$rotationYaw(entity, yaw - in * 90 + out * 90);
        } else {
            Entity.mcc$set$motionX(entity, 0.0D);
            Entity.mcc$set$motionY(entity, 0.0D);
            Entity.mcc$set$motionZ(entity, 0.0D);
        }
        entity.setLocationAndAngles(toX, toY, toZ, Entity.mcc$get$rotationYaw(entity), Entity.mcc$get$rotationPitch(entity));
        return true;
    }

    private static boolean mcc$portal(net.minecraft.server.level.ServerLevel level, int x, int y, int z) {
        return org.kylebeep.legacyconnector.core.LegacyPortals.isPortal(level, new net.minecraft.core.BlockPos(x, y, z));
    }

    /** No room for a traveller, two blocks high. */
    private boolean mcc$shut(int x, int y, int z) {
        return !worldServerInstance.isAirBlock(x, y, z) || !worldServerInstance.isAirBlock(x, y + 1, z);
    }

    /** Builds a nether portal within 16 blocks of the entity, one side or the other by chance. */
    public boolean makePortal(Entity entity) {
        var level = mcc$level();
        if (level == null || entity == null) return false;
        double ex = Entity.mcc$get$posX(entity), ey = Entity.mcc$get$posY(entity), ez = Entity.mcc$get$posZ(entity);
        var made = org.kylebeep.legacyconnector.core.LegacyPortals.build(level, net.minecraft.core.BlockPos.containing(ex, ey, ez),
                random.nextInt(4) % 2 == 0 ? net.minecraft.core.Direction.Axis.Z : net.minecraft.core.Direction.Axis.X, p -> mcc$distance(p, ex, ey, ez));
        if (made != null) mcc$remember(ChunkCoordIntPair.chunkXZ2Int(net.minecraft.util.Mth.floor(ex), net.minecraft.util.Mth.floor(ez)), made);
        return true;
    }

    /** Forgets cached portals no one used for 600 ticks (every 100 ticks). */
    public void removeStalePortalLocations(long worldTime) {
        if (worldTime % 100L != 0L) return;
        long stale = worldTime - 600L;
        var it = destinationCoordinateKeys.iterator();
        while (it.hasNext()) {
            Long key = (Long) it.next();
            Object position = destinationCoordinateCache.getValueByKey(key);
            if (position == null || position instanceof PortalPosition p && p.lastUpdateTime < stale) {
                it.remove();
                destinationCoordinateCache.remove(key);
            }
        }
    }

    /** A cached portal position and the last time an entity used it. */
    public class PortalPosition extends legacyconnector.v1_7_10.net.minecraft.util.ChunkCoordinates {
        public long lastUpdateTime;

        public PortalPosition(int x, int y, int z, long time) {
            super(x, y, z);
            this.lastUpdateTime = time;
        }
    }
}
