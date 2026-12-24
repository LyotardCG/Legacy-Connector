package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.Unbreakable;

/**
 * The tag {@code getOrCreateTag} (and a live {@code getTag}) hands a 1.20.1 mod: the stack's live custom data, plus the number keys 1.20.1 kept
 * in the same tag that are components now ({@code Damage}, {@code RepairCost}, {@code Unbreakable}, {@code CustomModelData}, a map item's {@code map}). Reading or writing one
 * of those goes to its component, so {@code stack.getOrCreateTag().putInt("Damage", n)} still damages the item and {@code putInt("CustomModelData", n)}
 * still picks the model, as they did in 1.20.1; every other key is the custom data itself (the map is shared, writes land in the stack).
 *
 * <p>{@code Damage} is a component only for items built with durability; on other items it stays plain custom data, as 1.20.1 kept it. A tag
 * {@code getTag} hands out for a stack that also has the compound or list keys that are components now ({@code display}, {@code Enchantments},
 * {@code StoredEnchantments}, {@code BlockEntityTag}, {@code EntityTag}) shows them: reading them works, putting or removing one writes its component, and so does a write into
 * the nested tag {@code getCompound} hands out (and a list inside it changed in place: Lore). A number key a mod wrote before this view existed (in custom data) reads as itself and moves to its component on the next
 * write or merge.</p>
 */
final class LiveItemTag extends CompoundTag {
    private static final String DAMAGE = "Damage";
    private static final String REPAIR_COST = "RepairCost";
    private static final String UNBREAKABLE = "Unbreakable";
    private static final String CUSTOM_MODEL_DATA = "CustomModelData";
    /** A filled map's id (1.20.1 and older: {@code map} in the stack tag; 1.21.1: the map id component); routed only on a map item. */
    private static final String MAP = "map";
    private static final String[] ROUTED = {DAMAGE, REPAIR_COST, UNBREAKABLE, CUSTOM_MODEL_DATA, MAP};

    private static final Set<String> SHOWN_KEYS = Set.of("display", "Enchantments", "StoredEnchantments", "BlockEntityTag", "EntityTag");

    private final ItemStack stack;
    /** The compound keys that are components now, as the 1.20.1 tag held them; null for a tag that does not show them ({@code getOrCreateTag}). */
    private final CompoundTag shown;

    LiveItemTag(ItemStack stack, CompoundTag live) {
        this(stack, live, null);
    }

    LiveItemTag(ItemStack stack, CompoundTag live, CompoundTag shown) {
        super(live.tags);
        this.stack = stack;
        this.shown = shown;
    }

    /**
     * A view of a stack that has no custom data yet (a damageable item, whose 1.20.1 tag always held at least {@code Damage}): it reads like the
     * 1.20.1 tag, and the stack gets custom data only once the mod writes a key of its own into it, sharing this view's map. A read adds nothing, so
     * the stack still stacks and compares with a fresh one, as it did before the mod looked.
     */
    static LiveItemTag pending(ItemStack stack, CompoundTag shown) {
        LiveItemTag tag = new LiveItemTag(stack, new CompoundTag(), shown);
        tag.pendingAttach = true;
        return tag;
    }

    private boolean pendingAttach;

    /** A plain tag over the same map as {@code tag} (the custom data a pending view attaches to its stack). */
    static CompoundTag sharing(CompoundTag tag) {
        return new Shared(tag);
    }

    private static final class Shared extends CompoundTag {
        Shared(CompoundTag tag) {
            super(tag.tags);
        }
    }

    /** After a write into the map: a pending view whose map now holds something becomes the stack's custom data. */
    private void settle() {
        if (!pendingAttach || super.isEmpty()) return;
        pendingAttach = false;
        ItemStackNbt.attachShared(stack, this);
    }

    /** The stack this view reads and writes. */
    ItemStack stack() {
        return stack;
    }

    private boolean shows(String key) {
        return shown != null && SHOWN_KEYS.contains(key);
    }

    /** The number keys that are components on 1.21.1 (true also when the stack lacks the value). */
    static boolean isRoutedKey(String key) {
        return DAMAGE.equals(key) || REPAIR_COST.equals(key) || UNBREAKABLE.equals(key) || CUSTOM_MODEL_DATA.equals(key) || MAP.equals(key);
    }

    private boolean routes(String key) {
        if (!isRoutedKey(key)) return false;
        if (MAP.equals(key)) return stack.getItem() instanceof net.minecraft.world.item.MapItem;
        return !DAMAGE.equals(key) || stack.has(DataComponents.MAX_DAMAGE) || LegacyDurability1201.declares(stack.getItem());
    }

    /** The component's value as the 1.20.1 tag held it; null when 1.20.1 would have had no such key. */
    private Integer read(String key) {
        Integer component = readComponent(key);
        // a number key still sitting in the shared custom data (written before this view existed) reads as itself: a read changes nothing
        if ((component == null || (DAMAGE.equals(key) && component == 0)) && super.get(key) instanceof NumericTag n) return n.getAsInt();
        return component;
    }

    private Integer readComponent(String key) {
        switch (key) {
            case DAMAGE -> {
                return stack.getOrDefault(DataComponents.DAMAGE, 0);
            }
            case REPAIR_COST -> {
                int cost = stack.getOrDefault(DataComponents.REPAIR_COST, 0);
                return cost > 0 ? cost : null;
            }
            case UNBREAKABLE -> {
                return stack.has(DataComponents.UNBREAKABLE) ? 1 : null;
            }
            case MAP -> {
                net.minecraft.world.level.saveddata.maps.MapId id = stack.get(DataComponents.MAP_ID);
                return id == null ? null : id.id();
            }
            default -> {
                CustomModelData cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
                return cmd == null ? null : cmd.value();
            }
        }
    }

    /** Sets the component directly (never through {@code setDamageValue}: mods hook it and write back through this tag). */
    private void write(String key, int value) {
        super.remove(key);
        switch (key) {
            case DAMAGE -> stack.set(DataComponents.DAMAGE, Math.max(0, value));
            case REPAIR_COST -> {
                if (value > 0) stack.set(DataComponents.REPAIR_COST, value);
                else stack.remove(DataComponents.REPAIR_COST);
            }
            case UNBREAKABLE -> {
                if (value != 0) stack.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
                else stack.remove(DataComponents.UNBREAKABLE);
            }
            case MAP -> stack.set(DataComponents.MAP_ID, new net.minecraft.world.level.saveddata.maps.MapId(value));
            default -> stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(value));
        }
    }

    private void clear(String key) {
        super.remove(key);
        switch (key) {
            case DAMAGE -> stack.set(DataComponents.DAMAGE, 0);
            case REPAIR_COST -> stack.remove(DataComponents.REPAIR_COST);
            case UNBREAKABLE -> stack.remove(DataComponents.UNBREAKABLE);
            case MAP -> stack.remove(DataComponents.MAP_ID);
            default -> stack.remove(DataComponents.CUSTOM_MODEL_DATA);
        }
    }

    /** Moves number keys that sit in the shared map (written before, or merged in) to their components. */
    void absorb() {
        for (String key : ROUTED) {
            if (routes(key) && super.get(key) instanceof NumericTag n) write(key, n.getAsInt());
        }
    }

    private static Tag tagOf(String key, int value) {
        return UNBREAKABLE.equals(key) ? ByteTag.valueOf(value != 0) : IntTag.valueOf(value);
    }

    // ------------------------------------------------------------------ writes

    @Override
    public Tag put(String key, Tag value) {
        if (shows(key)) {
            Tag old = shown.put(key, value);
            ItemStackNbt.writeCompoundKeys(stack, shown);
            return old;
        }
        if (routes(key) && value instanceof NumericTag n) {
            Integer old = read(key);
            write(key, n.getAsInt());
            return old == null ? null : tagOf(key, old);
        }
        Tag old = super.put(key, value);
        settle();
        return old;
    }

    @Override
    public void putByte(String key, byte value) {
        if (routes(key)) write(key, value);
        else {
            super.putByte(key, value);
            settle();
        }
    }

    @Override
    public void putShort(String key, short value) {
        if (routes(key)) write(key, value);
        else {
            super.putShort(key, value);
            settle();
        }
    }

    @Override
    public void putInt(String key, int value) {
        if (routes(key)) write(key, value);
        else {
            super.putInt(key, value);
            settle();
        }
    }

    @Override
    public void putLong(String key, long value) {
        if (routes(key)) write(key, (int) value);
        else {
            super.putLong(key, value);
            settle();
        }
    }

    @Override
    public void putFloat(String key, float value) {
        if (routes(key)) write(key, (int) value);
        else {
            super.putFloat(key, value);
            settle();
        }
    }

    @Override
    public void putDouble(String key, double value) {
        if (routes(key)) write(key, (int) value);
        else {
            super.putDouble(key, value);
            settle();
        }
    }

    @Override
    public void putBoolean(String key, boolean value) {
        if (routes(key)) write(key, value ? 1 : 0);
        else {
            super.putBoolean(key, value);
            settle();
        }
    }

    @Override
    public void remove(String key) {
        if (shows(key)) {
            shown.remove(key);
            ItemStackNbt.writeCompoundKeys(stack, shown);
        } else if (routes(key)) clear(key);
        else super.remove(key);
    }

    @Override
    public CompoundTag merge(CompoundTag other) {
        super.merge(other);
        absorb();
        settle();
        if (shown != null) {
            for (String key : SHOWN_KEYS) {
                if (other.contains(key)) {  // merged into the shown copy (getCompound hands it out): write it back
                    ItemStackNbt.writeCompoundKeys(stack, shown);
                    break;
                }
            }
        }
        return this;
    }

    @Override
    public void putString(String key, String value) {
        super.putString(key, value);
        settle();
    }

    @Override
    public void putUUID(String key, java.util.UUID value) {
        super.putUUID(key, value);
        settle();
    }

    @Override
    public void putIntArray(String key, int[] value) {
        super.putIntArray(key, value);
        settle();
    }

    @Override
    public void putIntArray(String key, java.util.List<Integer> value) {
        super.putIntArray(key, value);
        settle();
    }

    @Override
    public void putByteArray(String key, byte[] value) {
        super.putByteArray(key, value);
        settle();
    }

    @Override
    public void putByteArray(String key, java.util.List<Byte> value) {
        super.putByteArray(key, value);
        settle();
    }

    @Override
    public void putLongArray(String key, long[] value) {
        super.putLongArray(key, value);
        settle();
    }

    @Override
    public void putLongArray(String key, java.util.List<Long> value) {
        super.putLongArray(key, value);
        settle();
    }

    /**
     * A plain tag with what this view reads: its own keys, the component keys it shows and the routed numbers ({@code Damage}...). For code that must not
     * see the view's class (a JSON serializer picks its adapter by the exact class, and a reflective one would walk into the stack).
     */
    CompoundTag plain() {
        CompoundTag out = new CompoundTag();
        java.util.Set<String> keys = new java.util.LinkedHashSet<>(getAllKeys());
        if (shown != null) keys.addAll(shown.getAllKeys());
        keys.addAll(java.util.Arrays.asList(ROUTED));
        for (String k : keys) {
            Tag t = get(k);
            if (t != null) out.put(k, t.copy());
        }
        return out;
    }

    // ------------------------------------------------------------------ reads

    @Override
    public Tag get(String key) {
        if (shows(key)) return shown.get(key);
        if (!routes(key)) return super.get(key);
        Integer v = read(key);
        return v == null ? null : tagOf(key, v);
    }

    @Override
    public byte getTagType(String key) {
        if (shows(key)) return shown.getTagType(key);
        if (!routes(key)) return super.getTagType(key);
        return read(key) == null ? 0 : UNBREAKABLE.equals(key) ? Tag.TAG_BYTE : Tag.TAG_INT;
    }

    @Override
    public boolean contains(String key) {
        if (shows(key)) return shown.contains(key);
        return routes(key) ? read(key) != null : super.contains(key);
    }

    @Override
    public CompoundTag getCompound(String key) {
        if (!shows(key)) return super.getCompound(key);
        // a write into the nested tag (stack.getTag().getCompound("display").putString("Name", json): a rename) writes its component back, as it
        // changed the stack in 1.20.1; a list inside it changed in place (Lore entries) is not seen
        return new WriteBack(key, shown.contains(key, Tag.TAG_COMPOUND) ? shown.getCompound(key) : null);
    }

    /** A shown compound key handed out by {@link #getCompound}: the same map, and every write puts it back into its component. */
    private final class WriteBack extends CompoundTag {
        private final String key;
        private boolean attached;

        WriteBack(String key, CompoundTag inner) {
            super(inner == null ? new java.util.HashMap<>() : inner.tags);
            this.key = key;
            this.attached = inner != null;
        }

        private void flush() {
            if (!attached) {
                shown.put(key, this);
                attached = true;
            }
            ItemStackNbt.writeCompoundKeys(stack, shown);
        }

        @Override
        public Tag put(String k, Tag value) {
            Tag old = super.put(k, value);
            flush();
            return old;
        }

        @Override
        public void putString(String k, String value) {
            super.putString(k, value);
            flush();
        }

        @Override
        public void putInt(String k, int value) {
            super.putInt(k, value);
            flush();
        }

        @Override
        public void putByte(String k, byte value) {
            super.putByte(k, value);
            flush();
        }

        @Override
        public void putBoolean(String k, boolean value) {
            super.putBoolean(k, value);
            flush();
        }

        @Override
        public void remove(String k) {
            super.remove(k);
            if (attached) flush();
        }

        @Override
        public CompoundTag merge(CompoundTag other) {
            super.merge(other);
            flush();
            return this;
        }

        @Override
        public net.minecraft.nbt.ListTag getList(String k, int type) {
            return WriteBackList.over(this, k, type, this::flush);
        }
    }

    @Override
    public net.minecraft.nbt.ListTag getList(String key, int type) {
        if (!shows(key)) return super.getList(key, type);
        // a list changed in place (Enchantments entries added) writes its component back, as it changed the stack in 1.20.1
        return WriteBackList.over(shown, key, type, () -> ItemStackNbt.writeCompoundKeys(stack, shown));
    }

    /**
     * A list handed out from a shown key (or from inside one, {@code display.Lore}): the same entries, put in place of the original, and every change
     * runs {@code flush}, which writes the components back. Every mutator of {@code ListTag} ends in one of the overridden methods.
     */
    static final class WriteBackList extends net.minecraft.nbt.ListTag {
        private final Runnable flush;
        private boolean ready;

        private WriteBackList(net.minecraft.nbt.ListTag from, Runnable flush) {
            this.flush = flush;
            for (int i = 0; i < from.size(); i++) super.addTag(i, from.get(i));
            ready = true;
        }

        /** The list under {@code key} of {@code owner} as a write-back view; an absent key gets an empty list that is added on its first change. */
        static net.minecraft.nbt.ListTag over(CompoundTag owner, String key, int type, Runnable flush) {
            // the map itself, never owner.getList (a write-back compound's getList comes back here)
            Tag stored = owner.tags.get(key);
            boolean present = stored instanceof net.minecraft.nbt.ListTag;
            if (present && !((net.minecraft.nbt.ListTag) stored).isEmpty() && ((net.minecraft.nbt.ListTag) stored).getElementType() != type) {
                return new net.minecraft.nbt.ListTag();  // a list of another element type reads as an empty list, as CompoundTag.getList answers
            }
            net.minecraft.nbt.ListTag original = present ? (net.minecraft.nbt.ListTag) stored : new net.minecraft.nbt.ListTag();
            WriteBackList[] self = new WriteBackList[1];
            self[0] = new WriteBackList(original, () -> {
                if (owner.tags.get(key) != self[0]) owner.tags.put(key, self[0]);
                flush.run();
            });
            if (present) owner.tags.put(key, self[0]);
            return self[0];
        }

        private void changed() {
            if (ready) flush.run();
        }

        @Override
        public void add(int index, Tag tag) {
            super.add(index, tag);
            changed();
        }

        @Override
        public Tag set(int index, Tag tag) {
            Tag old = super.set(index, tag);
            changed();
            return old;
        }

        @Override
        public Tag remove(int index) {
            Tag old = super.remove(index);
            changed();
            return old;
        }

        @Override
        public boolean addTag(int index, Tag tag) {
            boolean done = super.addTag(index, tag);
            if (done) changed();
            return done;
        }

        @Override
        public boolean setTag(int index, Tag tag) {
            boolean done = super.setTag(index, tag);
            if (done) changed();
            return done;
        }

        @Override
        public void clear() {
            super.clear();
            changed();
        }
    }

    @Override
    public byte getByte(String key) {
        return routes(key) ? (byte) value(key) : super.getByte(key);
    }

    @Override
    public short getShort(String key) {
        return routes(key) ? (short) value(key) : super.getShort(key);
    }

    @Override
    public int getInt(String key) {
        return routes(key) ? value(key) : super.getInt(key);
    }

    @Override
    public long getLong(String key) {
        return routes(key) ? value(key) : super.getLong(key);
    }

    @Override
    public float getFloat(String key) {
        return routes(key) ? value(key) : super.getFloat(key);
    }

    @Override
    public double getDouble(String key) {
        return routes(key) ? value(key) : super.getDouble(key);
    }

    @Override
    public boolean getBoolean(String key) {
        return routes(key) ? value(key) != 0 : super.getBoolean(key);
    }

    private int value(String key) {
        Integer v = read(key);
        return v == null ? 0 : v;
    }

    @Override
    public Set<String> getAllKeys() {
        Set<String> keys = null;
        if (shown != null && !shown.isEmpty()) {
            keys = new HashSet<>(super.getAllKeys());
            keys.addAll(shown.getAllKeys());
        }
        for (String key : ROUTED) {
            if (routes(key) && read(key) != null) {
                if (keys == null) keys = new HashSet<>(super.getAllKeys());
                keys.add(key);
            }
        }
        return keys == null ? super.getAllKeys() : keys;
    }

    @Override
    public int size() {
        return getAllKeys().size();
    }

    @Override
    public boolean isEmpty() {
        return getAllKeys().isEmpty();
    }

    /** True when the 1.20.1 tag held more than the shared map: a shown compound key or a number key that lives in a component. */
    private boolean holdsMore() {
        if (shown != null && !shown.isEmpty()) return true;
        for (String key : ROUTED) {
            if (routes(key) && super.get(key) == null && read(key) != null) return true;
        }
        return false;
    }

    /** Written (a packet, a file) and printed ({@code toString} visits) with every key the 1.20.1 tag had, {@code Damage} included. */
    @Override
    public void write(java.io.DataOutput output) throws java.io.IOException {
        if (holdsMore()) copy().write(output);
        else super.write(output);
    }

    @Override
    public void accept(net.minecraft.nbt.TagVisitor visitor) {
        if (holdsMore()) copy().accept(visitor);
        else super.accept(visitor);
    }

    @Override
    public net.minecraft.nbt.StreamTagVisitor.ValueResult accept(net.minecraft.nbt.StreamTagVisitor visitor) {
        return holdsMore() ? copy().accept(visitor) : super.accept(visitor);
    }

    /**
     * Compared as the 1.20.1 tag: with its number keys. Two swords that differ only in damage have different tags, and the tag equals its own copy
     * (mods merge or match stacks by comparing tags).
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof CompoundTag tag)) return false;
        CompoundTag theirs = tag instanceof LiveItemTag live ? live.copy() : tag;
        return copy().equals(theirs);
    }

    @Override
    public int hashCode() {
        return copy().hashCode();
    }

    /** A plain copy with the number keys in it, as a copy of the 1.20.1 tag had them. */
    @Override
    public CompoundTag copy() {
        CompoundTag out = super.copy();
        if (shown != null) for (String key : shown.getAllKeys()) out.put(key, shown.get(key).copy());
        for (String key : ROUTED) {
            if (!routes(key)) continue;
            Integer v = read(key);
            if (v != null) out.put(key, tagOf(key, v));
        }
        return out;
    }
}
