package legacyconnector.v1_12_2.net.minecraft.entity;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataParameter;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataSerializer;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataSerializers;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.Rotations;

/**
 * The 1.8.9 {@code DataWatcher} (ids 0 to 31 with a value of a few types) over the entity's {@link EntityDataManager}: each id a mod adds becomes a typed key
 * (id {@value #BASE} + its id, clear of the vanilla ones), so the values sync and persist as 1.12's do. Mods reach it through {@code entity.dataWatcher}, which the
 * loader turns into {@code Redirects189.dataWatcher(entity)} (forward/1.8.9/member-manual.tsv). The ids 1.8's own entity classes used read and write the
 * modern entity ({@link #vanilla}); other ids the mod never added read as the type's zero.
 */
public class DataWatcher {
    /** Key id of the mod's id 0. */
    public static final int BASE = 100;

    private final Entity owner;
    private final Map<Integer, DataParameter<Object>> keys = new HashMap<>();
    private final Map<Integer, Class<?>> kinds = new HashMap<>();
    /** The watched objects by id, each the same object as long as the entity lives. */
    private final Map<Integer, WatchableObject> watched = new TreeMap<>();

    public DataWatcher(Entity owner) {
        this.owner = owner;
    }

    public Entity mcc$owner() {
        return owner;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static DataSerializer serializerOf(Object value) {
        if (value instanceof Byte) return DataSerializers.BYTE;
        if (value instanceof Short || value instanceof Integer) return DataSerializers.VARINT;
        if (value instanceof Float) return DataSerializers.FLOAT;
        if (value instanceof String) return DataSerializers.STRING;
        if (value instanceof Boolean) return DataSerializers.BOOLEAN;
        if (value instanceof ItemStack) return DataSerializers.ITEM_STACK;
        if (value instanceof BlockPos) return DataSerializers.BLOCK_POS;
        if (value instanceof Rotations) return DataSerializers.ROTATIONS;
        return null;
    }

    private static Object stored(Object value) {
        return value instanceof Short s ? (Object) Integer.valueOf(s) : value;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public synchronized void addObject(int id, Object value) {
        DataSerializer serializer = serializerOf(value);
        if (serializer == null) throw new IllegalArgumentException("Unknown data type: " + (value == null ? "null" : value.getClass()));
        if (id < 0 || id > 31) throw new IllegalArgumentException("Data value id is too big with " + id + "! (Max is 31)");
        DataParameter<Object> key = new DataParameter<>(BASE + id, serializer);
        keys.put(id, key);
        kinds.put(id, value instanceof Short ? Short.class : value instanceof BlockPos ? BlockPos.class : value.getClass());
        owner.getDataManager().register(key, stored(value));
    }

    /** A value of a kind (0 byte, 1 short, 2 int, 3 float, 4 string, 5 stack, 6 position, 7 rotations) that is not known yet. */
    public void addObjectByDataType(int id, int type) {
        addObject(id, switch (type) {
            case 0 -> (Object) (byte) 0;
            case 1 -> (short) 0;
            case 2 -> 0;
            case 3 -> 0.0F;
            case 4 -> "";
            case 5 -> ItemStack.EMPTY;
            case 6 -> BlockPos.ORIGIN;
            case 7 -> new Rotations(0.0F, 0.0F, 0.0F);
            default -> throw new IllegalArgumentException("Unknown data type: " + type);
        });
    }

    public synchronized void updateObject(int id, Object value) {
        DataParameter<Object> key = keys.get(id);
        if (key == null) {
            Object now = vanilla(id);
            if (now != null && value != null && !now.equals(value)) setVanilla(id, value);
            return;
        }
        if (value == null && ItemStack.class == kinds.get(id)) value = ItemStack.EMPTY;
        Object now = stored(value);
        boolean changed = !Objects.equals(now, owner.getDataManager().get(key));
        owner.getDataManager().set(key, now);
        if (changed) owner.onDataWatcherUpdate(id); // on both sides, as in 1.8
    }

    private synchronized Object value(int id) {
        DataParameter<Object> key = keys.get(id);
        return key == null ? vanilla(id) : owner.getDataManager().get(key);
    }

    // ------------------------------------------------------------------ the ids of 1.8's own classes

    /** The ids Entity, EntityLivingBase, EntityLiving, EntityAgeable and EntityPlayer added in 1.8.9 (their entityInit), as the types they had. */
    private static final int[] VANILLA = {0, 1, 2, 3, 4, 6, 7, 8, 9, 10, 12, 15, 16, 17, 18};

    private static byte bit(boolean value) {
        return (byte) (value ? 1 : 0);
    }

    /**
     * What 1.8's own classes kept under the id, from the modern entity: 0 flags, 1 air, 2 name, 3 name always shown, 4 silent; living: 6 health, 7 potion
     * colour, 8 ambient potions, 9 arrows; 12 the age's sign, 15 no AI; players: 10 the shown skin parts, 16 nothing (always 0), 17 absorption, 18 score. Null for an id the entity's class did not have (the ids
     * further classes added are not told apart: they read as the type's zero, as before).
     */
    private Object vanilla(int id) {
        EntityDataManager data = owner.getDataManager();
        if (data == null || owner.mcc$modern() == null) return null;
        EntityLivingBase living = owner instanceof EntityLivingBase l ? l : null;
        return switch (id) {
            case 0 -> (byte) (data.get(Entity.FLAGS) | (owner.isEating() ? 1 << 4 : 0));
            case 1 -> (short) owner.getAir();
            case 2 -> owner.getCustomNameTag();
            case 3 -> bit(owner.getAlwaysRenderNameTag());
            case 4 -> bit(owner.isSilent());
            case 6 -> living == null ? null : (Object) living.getHealth();
            case 7 -> living == null ? null : (Object) data.get(EntityLivingBase.POTION_EFFECTS);
            case 8 -> living == null ? null : (Object) bit(data.get(EntityLivingBase.HIDE_PARTICLES));
            case 9 -> living == null ? null : (Object) (byte) living.getArrowCountInEntity();
            case 12 -> owner instanceof EntityAgeable a ? (Object) (byte) Integer.signum(a.getGrowingAge()) : null;
            case 15 -> owner instanceof EntityLiving l ? (Object) bit(l.isAIDisabled()) : null;
            case 10 -> owner.mcc$modern() instanceof net.minecraft.world.entity.player.Player p ? (Object) skinParts(p) : null;
            case 16 -> owner instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer ? (Object) (byte) 0 : null;
            case 17 -> owner instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer p ? (Object) p.getAbsorptionAmount() : null;
            case 18 -> owner instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer p ? (Object) p.getScore() : null;
            default -> null;
        };
    }

    private static byte skinParts(net.minecraft.world.entity.player.Player player) {
        int mask = 0;
        for (var part : net.minecraft.world.entity.player.PlayerModelPart.values()) if (player.isModelPartShown(part)) mask |= part.getMask();
        return (byte) mask;
    }

    /** The values the modern entity takes. The potion values, the sign of the age and the skin parts are worked out there: writing them has no effect. */
    private void setVanilla(int id, Object value) {
        Number n = value instanceof Number number ? number : 0;
        boolean on = n.intValue() != 0;
        switch (id) {
            case 0 -> {
                owner.getDataManager().set(Entity.FLAGS, n.byteValue());
                if (owner.isEating() != ((n.intValue() & 1 << 4) != 0)) owner.setEating(!owner.isEating());
            }
            case 1 -> owner.setAir(n.shortValue());
            case 2 -> owner.setCustomNameTag(String.valueOf(value));
            case 3 -> owner.setAlwaysRenderNameTag(on);
            case 4 -> owner.setSilent(on);
            case 6 -> ((EntityLivingBase) owner).setHealth(n.floatValue());
            case 9 -> ((EntityLivingBase) owner).setArrowCountInEntity(n.intValue());
            case 15 -> ((EntityLiving) owner).setNoAI(on);
            case 17 -> ((EntityLivingBase) owner).setAbsorptionAmount(n.floatValue());
            case 18 -> ((legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer) owner).setScore(n.intValue());
            default -> {
            }
        }
    }

    public byte getWatchableObjectByte(int id) {
        return value(id) instanceof Number n ? n.byteValue() : 0;
    }

    public short getWatchableObjectShort(int id) {
        return value(id) instanceof Number n ? n.shortValue() : 0;
    }

    public int getWatchableObjectInt(int id) {
        return value(id) instanceof Number n ? n.intValue() : 0;
    }

    public float getWatchableObjectFloat(int id) {
        return value(id) instanceof Number n ? n.floatValue() : 0f;
    }

    public String getWatchableObjectString(int id) {
        return value(id) instanceof String s ? s : "";
    }

    public ItemStack getWatchableObjectItemStack(int id) {
        return value(id) instanceof ItemStack s ? s : ItemStack.EMPTY;
    }

    public Rotations getWatchableObjectRotations(int id) {
        return value(id) instanceof Rotations r ? r : new Rotations(0.0F, 0.0F, 0.0F);
    }

    /** Whether the id was added (1.8 {@code DataWatcher.isBlank} only told for none at all). */
    public synchronized boolean getIsBlank() {
        return keys.isEmpty();
    }

    // ------------------------------------------------------------------ the watched objects

    /** Phantom (private in the game): the watched objects by id; redirected to {@link #mcc$get$watchedObjects}. */
    @Deprecated
    public Map<Integer, WatchableObject> watchedObjects;

    /** Id to watched object; a new map of the live objects each time (the only writer was the watcher itself). */
    public static Map<Integer, WatchableObject> mcc$get$watchedObjects(DataWatcher watcher) {
        synchronized (watcher) {
            for (int id : VANILLA) {
                if (watcher.keys.containsKey(id)) continue;
                Object now = watcher.vanilla(id);
                if (now != null) watcher.watched.computeIfAbsent(id, i -> watcher.new Live(typeOf(now.getClass()), i));
            }
            for (Map.Entry<Integer, Class<?>> e : watcher.kinds.entrySet()) {
                int type = typeOf(e.getValue());
                WatchableObject known = watcher.watched.get(e.getKey());
                if (known == null || known.getObjectType() != type) watcher.watched.put(e.getKey(), watcher.new Live(type, e.getKey()));
            }
            return new TreeMap<>(watcher.watched);
        }
    }

    /** The number 1.8 gave a type; a boolean, which only this layer takes, counts as a byte. */
    private static int typeOf(Class<?> kind) {
        return kind == Byte.class || kind == Boolean.class ? 0 : kind == Short.class ? 1 : kind == Integer.class ? 2 : kind == Float.class ? 3 : kind == String.class ? 4
                : ItemStack.class.isAssignableFrom(kind) ? 5 : kind == BlockPos.class ? 6 : 7;
    }

    /** Client: values came from the server; 1.8 counted that as a change until someone took the changes. */
    private volatile boolean received;

    public void mcc$received() {
        received = true;
    }

    /** Whether a value changed or was received since the changes were last taken ({@link #getChanged} or, on a server, the entity's sync). */
    public boolean hasObjectChanged() {
        return received || owner.getDataManager().isDirty();
    }

    /** Marks the value as changed without changing it. */
    public synchronized void setObjectWatched(int id) {
        DataParameter<Object> key = keys.get(id);
        if (key != null) owner.getDataManager().setDirty(key);
    }

    /** Every watched object, or null when there is none. */
    public List<WatchableObject> getAllWatched() {
        Map<Integer, WatchableObject> all = mcc$get$watchedObjects(this);
        return all.isEmpty() ? null : new ArrayList<>(all.values());
    }

    /** The objects that changed since the last call, whose marks are taken away; null when there is none. */
    public List<WatchableObject> getChanged() {
        if (!hasObjectChanged()) return null;
        List<WatchableObject> changed = null;
        for (WatchableObject o : mcc$get$watchedObjects(this).values()) {
            if (!o.isWatched()) continue;
            o.setWatched(false);
            if (changed == null) changed = new ArrayList<>();
            changed.add(o);
        }
        received = false;
        owner.getDataManager().mcc$settle();
        return changed;
    }

    /** Takes over received values, for the ids this entity has. */
    public void updateWatchedObjectsFromList(List<WatchableObject> list) {
        Map<Integer, WatchableObject> all = mcc$get$watchedObjects(this);
        for (WatchableObject o : list) {
            WatchableObject own = all.get(o.getDataValueId());
            if (own == null) continue;
            own.setObject(o.getObject());
            owner.onDataWatcherUpdate(o.getDataValueId());
        }
        received = true;
    }

    /** The changed objects, whose marks stay (see {@code SPacketEntityMetadata}); null when there is none. */
    public List<WatchableObject> mcc$peekChanged() {
        if (!hasObjectChanged()) return null;
        List<WatchableObject> changed = new ArrayList<>();
        for (WatchableObject o : mcc$get$watchedObjects(this).values()) if (o.isWatched()) changed.add(o);
        return changed.isEmpty() ? null : changed;
    }

    /** 1.8's {@code func_111144_e}: forgets that something changed. The marks of the values stay and go out with the next change. */
    public void func_111144_e() {
        received = false;
        owner.getDataManager().mcc$forget();
    }

    public void writeTo(PacketBuffer buffer) throws IOException {
        writeWatchedListToPacketBuffer(getAllWatched(), buffer);
    }

    /** 1.8's wire form: type and id in one byte, the value, at the end 127. */
    public static void writeWatchedListToPacketBuffer(List<WatchableObject> list, PacketBuffer buffer) throws IOException {
        if (list != null) for (WatchableObject o : list) write(buffer, o);
        buffer.writeByte(127);
    }

    private static void write(PacketBuffer buffer, WatchableObject o) {
        buffer.writeByte((o.getObjectType() << 5 | o.getDataValueId() & 31) & 255);
        Object value = o.getObject();
        switch (o.getObjectType()) {
            case 0 -> buffer.writeByte(value instanceof Boolean b ? bit(b) : (Byte) value);
            case 1 -> buffer.writeShort((Short) value);
            case 2 -> buffer.writeInt((Integer) value);
            case 3 -> buffer.writeFloat((Float) value);
            case 4 -> buffer.writeString((String) value);
            case 5 -> buffer.writeItemStack(value == null ? ItemStack.EMPTY : (ItemStack) value);
            case 6 -> {
                BlockPos pos = (BlockPos) value;
                buffer.writeInt(pos.getX());
                buffer.writeInt(pos.getY());
                buffer.writeInt(pos.getZ());
            }
            case 7 -> {
                Rotations r = (Rotations) value;
                buffer.writeFloat(r.getX());
                buffer.writeFloat(r.getY());
                buffer.writeFloat(r.getZ());
            }
            default -> {
            }
        }
    }

    /** The list {@link #writeWatchedListToPacketBuffer} wrote; null for an empty one. */
    public static List<WatchableObject> readWatchedListFromPacketBuffer(PacketBuffer buffer) throws IOException {
        List<WatchableObject> list = null;
        for (byte head = buffer.readByte(); head != 127; head = buffer.readByte()) {
            if (list == null) list = new ArrayList<>();
            int type = (head & 224) >> 5;
            Object value = switch (type) {
                case 0 -> (Object) buffer.readByte();
                case 1 -> buffer.readShort();
                case 2 -> buffer.readInt();
                case 3 -> buffer.readFloat();
                case 4 -> buffer.readString(32767);
                case 5 -> buffer.readItemStack();
                case 6 -> new BlockPos(buffer.readInt(), buffer.readInt(), buffer.readInt());
                default -> new Rotations(buffer.readFloat(), buffer.readFloat(), buffer.readFloat());
            };
            list.add(new WatchableObject(type, head & 31, value));
        }
        return list;
    }

    /** One value with its id, its type's number (see {@link #addObjectByDataType}) and whether it changed. No stack is null, as in 1.8. */
    public static class WatchableObject {
        private final int objectType;
        private final int dataValueId;
        private Object watchedObject;
        private boolean watched = true;

        public WatchableObject(int type, int id, Object value) {
            this.objectType = type;
            this.dataValueId = id;
            this.watchedObject = value;
        }

        public int getDataValueId() {
            return dataValueId;
        }

        public void setObject(Object value) {
            this.watchedObject = value;
        }

        /** The value; the callers cast it, so nothing converts an empty stack for them. */
        public Object getObject() {
            return watchedObject instanceof ItemStack s && s.isEmpty() ? null : watchedObject;
        }

        public int getObjectType() {
            return objectType;
        }

        public boolean isWatched() {
            return watched;
        }

        public void setWatched(boolean value) {
            this.watched = value;
        }
    }

    /** The watched object of an entity: the value is the entity's own. */
    private final class Live extends WatchableObject {
        Live(int type, int id) {
            super(type, id, null);
        }

        private EntityDataManager.DataEntry<Object> entry() {
            synchronized (DataWatcher.this) {
                DataParameter<Object> key = keys.get(getDataValueId());
                return key == null ? null : owner.getDataManager().mcc$entry(key);
            }
        }

        @Override
        public Object getObject() {
            Object value = value(getDataValueId());
            if (getObjectType() == 1 && value instanceof Number n) return n.shortValue();
            return value instanceof ItemStack s && s.isEmpty() ? null : value;
        }

        /** Without a mark, as in 1.8: {@link DataWatcher#updateObject} makes the mark. */
        @Override
        public void setObject(Object value) {
            var entry = entry();
            if (entry != null) entry.setValue(value == null && getObjectType() == 5 ? ItemStack.EMPTY : stored(value));
            else if (value != null && !Objects.equals(value, getObject())) setVanilla(getDataValueId(), value);
        }

        /** The game's own values have no mark here: the modern entity sends them itself. */
        @Override
        public boolean isWatched() {
            var entry = entry();
            return entry != null && entry.isDirty();
        }

        @Override
        public void setWatched(boolean value) {
            var entry = entry();
            if (entry != null) entry.setDirty(value);
        }
    }
}
