package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.storage.MapData;

/**
 * 1.12.2 filled map: its metadata is the map id. The map's data is the modern map's ({@code MapItemSavedData}), read into a legacy
 * {@link MapData} view; new maps, biome previews (explorer maps) and drawing are the modern map item's. A mod's own map item works as in 1.12.2: held,
 * it tracks the players, draws the terrain into its {@link #getMapData data} and makes the packet that carries it to the holder.
 */
public class ItemMap extends ItemMapBase {
    protected ItemMap() {
        setHasSubtypes(true);
    }

    private static net.minecraft.world.item.ItemStack modern(ItemStack stack) {
        var m = org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.toModernLive(stack);
        if (m.isEmpty() || net.minecraft.world.item.MapItem.getMapId(m) == null) {
            m = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FILLED_MAP);
            m.getOrCreateTag().putInt("map", stack.getMetadata());
        }
        return m;
    }

    /** A new filled map centred on a position (the modern map item makes and registers its data). */
    public static ItemStack setupNewMap(World worldIn, double worldX, double worldZ, byte scale, boolean trackingPosition, boolean unlimitedTracking) {
        var level = worldIn == null ? null : worldIn.mcc$level();
        if (level == null) return ItemStack.EMPTY;
        var made = net.minecraft.world.item.MapItem.create(level, (int) Math.floor(worldX), (int) Math.floor(worldZ), scale, trackingPosition, unlimitedTracking);
        return org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.fromModern(made);
    }

    /** The data of map {@code mapId} (null when there is no such map). */
    public static MapData loadMapData(int mapId, World worldIn) {
        var level = worldIn == null ? null : worldIn.mcc$level();
        if (level == null) return null;
        Integer id = mapId;
        var data = net.minecraft.world.item.MapItem.getSavedData(id, level);
        return data == null ? null : MapData.mcc$of(net.minecraft.world.item.MapItem.makeKey(id), data);
    }

    /** The data of the map a stack shows (null when the map has none yet). */
    public MapData getMapData(ItemStack stack, World worldIn) {
        var level = worldIn == null ? null : worldIn.mcc$level();
        if (level == null || stack == null || stack.isEmpty()) return null;
        var m = modern(stack);
        var data = net.minecraft.world.item.MapItem.getSavedData(m, level);
        if (data == null && mcc$vanillaModern == null && level instanceof net.minecraft.server.level.ServerLevel server) {
            // 1.12.2 made the map of a stack that had none: scale 3, around the spawn point
            var spawn = server.getSharedSpawnPos();
            data = net.minecraft.world.level.saveddata.maps.MapItemSavedData.createFresh(spawn.getX(), spawn.getZ(), (byte) 3, false, false, server.dimension());
            var made = server.getFreeMapId();
            server.setMapData(net.minecraft.world.item.MapItem.makeKey(made), data);
            stack.setItemDamage(made);
            return MapData.mcc$of(net.minecraft.world.item.MapItem.makeKey(made), data);
        }
        if (data == null) return null;
        var id = net.minecraft.world.item.MapItem.getMapId(m);
        return MapData.mcc$of(id == null ? "map_" + stack.getMetadata() : net.minecraft.world.item.MapItem.makeKey(id), data);
    }

    /** Draws the biomes of the map's area into it (explorer maps): the modern map item's preview. */
    public static void renderBiomePreviewMap(World worldIn, ItemStack map) {
        if (worldIn == null || !(worldIn.mcc$level() instanceof net.minecraft.server.level.ServerLevel level) || map == null || map.isEmpty()) return;
        net.minecraft.world.item.MapItem.renderBiomePreviewMap(level, modern(map));
    }

    /** Redraws the part of the map around an entity holding it (the modern map item's drawing). */
    public void updateMapData(World worldIn, legacyconnector.v1_12_2.net.minecraft.entity.Entity viewer, MapData data) {
        var level = worldIn == null ? null : worldIn.mcc$level();
        if (level == null || viewer == null || viewer.mcc$entity == null || data == null) return;
        if (data.mcc$live == null && !(data.mapName != null && data.mapName.startsWith("map_"))) {
            org.kylebeep.legacyconnector.v1_12_2.bridge.Maps1122.scan(level, viewer.mcc$entity, data);
            return;
        }
        var modern = data.mcc$live != null ? data.mcc$live
                : net.minecraft.world.item.MapItem.getSavedData(Integer.valueOf(mcc$idOf(data)), level);
        if (modern != null) ((net.minecraft.world.item.MapItem) net.minecraft.world.item.Items.FILLED_MAP).update(level, viewer.mcc$entity, modern);
    }

    private static int mcc$idOf(MapData data) {
        String name = data.mapName;
        int i = name == null ? -1 : name.lastIndexOf('_');
        try {
            return i < 0 ? 0 : Integer.parseInt(name.substring(i + 1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** A map stack tracked by its holder (the modern map item ticks the tracking itself). */
    @Override
    public void onUpdate(ItemStack stack, World worldIn, legacyconnector.v1_12_2.net.minecraft.entity.Entity entityIn, int itemSlot, boolean isSelected) {
        var level = worldIn == null ? null : worldIn.mcc$level();
        if (level == null || entityIn == null || entityIn.mcc$entity == null) return;
        if (mcc$vanillaModern == null) {
            if (level.isClientSide) return;
            MapData data = getMapData(stack, worldIn);
            if (data == null) return;
            var player = entityIn instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer p ? p : null;
            if (player != null && data.mcc$live == null) data.updateVisiblePlayers(player, stack);
            if (isSelected || player != null && mcc$same(player.getHeldItemOffhand(), stack)) updateMapData(worldIn, entityIn, data);
            return;
        }
        if (stack.mcc$backing() != null) return;
        net.minecraft.world.item.Items.FILLED_MAP.inventoryTick(modern(stack), level, entityIn.mcc$entity, itemSlot, isSelected);
    }

    private static boolean mcc$same(ItemStack a, ItemStack b) {
        return a == b || a != null && b != null && a.mcc$backing() != null && a.mcc$backing() == b.mcc$backing();
    }

    /** What changed on a mod's map since the player was last told, or null (the modern map item sends the vanilla map itself). */
    @Override
    public legacyconnector.v1_12_2.net.minecraft.network.Packet<?> createMapDataPacket(ItemStack stack, World worldIn,
            legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player) {
        if (mcc$vanillaModern != null || stack == null || stack.isEmpty()) return null;
        MapData data = getMapData(stack, worldIn);
        if (data == null) return null;
        return data.mcc$live != null ? org.kylebeep.legacyconnector.v1_12_2.bridge.Maps1122.livePacket(data, stack, player) : data.getMapPacket(stack, worldIn, player);
    }

    /** Scales a map up one step (the modern map item's crafting). */
    protected static void scaleMap(ItemStack stack, World worldIn, int scale) {
        var level = worldIn == null ? null : worldIn.mcc$level();
        if (level == null) return;
        var m = modern(stack);
        m.getOrCreateTag().putInt("map_scale_direction", 1);
        m.getItem().onCraftedBy(m, level, null);
        var id = net.minecraft.world.item.MapItem.getMapId(m);
        if (id != null) stack.setItemDamage(id);
    }

    /** Turns on the player markers of a map (crafted with a compass); a modern map's tracking is fixed when it is made, so it stays. */
    protected static void enableMapTracking(ItemStack stack, World worldIn) {
    }
}
