package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * The 1.20.1 item NBT API ({@code getTag}, {@code getOrCreateTag}, {@code setTag}, {@code ItemStack.of}, {@code save}, ...) over 1.21.1 data components.
 * The loader redirects every call of these methods here.
 *
 * <p>Mapping: everything a mod stores is the {@code minecraft:custom_data} component; the keys vanilla gave a component of their own are converted in both
 * directions: {@code Damage}, {@code RepairCost}, {@code Unbreakable}, {@code CustomModelData}, a map item's {@code map}, {@code display.Name}/{@code display.Lore},
 * {@code Enchantments}/{@code StoredEnchantments}, {@code BlockEntityTag} and {@code EntityTag}. Components with no 1.20.1 key stay in the stack and survive
 * {@link #save} through the component form that {@link #of} reads back.</p>
 *
 * <p>Limits (lossy at the edges, on purpose): {@link #getOrCreateTag} returns the custom data (a live tag that writes through) with the number keys
 * {@code Damage}, {@code RepairCost}, {@code Unbreakable} and {@code CustomModelData} read from and written to their components ({@link LiveItemTag}),
 * {@link #getTag} the same live tag, with the compound or list keys that are components now ({@code display}, enchantments, block entity data) shown
 * in it: putting or removing one of those keys writes its component, but a write into the nested tag it hands out is not seen (a stack with such keys
 * and no custom data gets a detached copy, so asking for a tag does not add an empty custom data to it). Component values are immutable and shared between stack copies, so a stack gets a private copy of its custom data the first time a tag is
 * handed out; that copy stays the stack's live tag (1.20.1 code writes {@code stack.getOrCreateTag().putInt(k, stack.getOrCreateTag().getInt(k) + 1)} and
 * expects both calls to give the same object), and {@link #unshareCopy} gives a copied stack its own.</p>
 */
public final class ItemStackNbt {
    private ItemStackNbt() {}

    // ------------------------------------------------------------------ item parser results (1.20.1: item + nbt, 1.21.1: item holder + component patch)

    /** {@code ItemParser.parseForItem(HolderLookup<Item>, StringReader)}: the parser is an object over the registries now. */
    public static net.minecraft.commands.arguments.item.ItemParser.ItemResult parseForItem(net.minecraft.core.HolderLookup lookup, com.mojang.brigadier.StringReader reader)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        net.minecraft.core.HolderLookup.Provider provider = MigrateContext.provider();
        if (provider == null || provider == net.minecraft.core.RegistryAccess.EMPTY) // before any server or level: a provider of the built-in registries
            provider = net.minecraft.core.HolderLookup.Provider.create(java.util.stream.Stream.of(net.minecraft.core.registries.BuiltInRegistries.ITEM.asLookup(),
                    net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.asLookup()));
        return new net.minecraft.commands.arguments.item.ItemParser(provider).parse(reader);
    }

    /** {@code ItemResult.nbt()}: the tag a 1.20.1 stack of this result would have carried (null when none). */
    public static CompoundTag itemResultNbt(net.minecraft.commands.arguments.item.ItemParser.ItemResult result) {
        return getTag(new ItemStack(result.item(), 1, result.components()));
    }

    // ------------------------------------------------------------------ reading

    /** The 1.20.1 {@code getTag}: null when the stack carries no data a 1.20.1 stack would have had a tag for. */
    /**
     * {@code NbtUtils.compareNbt(a, b, partial)} for legacy code: {@link #getTag} hands out a live view (a {@code CompoundTag} subclass), and 1.21.1's
     * compare first requires both tags to be of the very same class, so a stack's tag never matched a plain one (a partial NBT ingredient matched no
     * potion). The live view is compared as its plain copy.
     */
    public static boolean compareNbt(net.minecraft.nbt.Tag a, net.minecraft.nbt.Tag b, boolean partial) {
        return net.minecraft.nbt.NbtUtils.compareNbt(plain(a), plain(b), partial);
    }

    private static net.minecraft.nbt.Tag plain(net.minecraft.nbt.Tag t) {
        return t instanceof LiveItemTag live ? live.copy() : t;
    }

    public static CompoundTag getTag(ItemStack stack) {
        if (stack.isEmpty()) return null;
        CompoundTag extra = converted(stack);
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (extra == null) {
            // an explicitly empty custom data is an empty tag, as in 1.20.1 (`if (!hasTag()) setTag(new CompoundTag()); getTag().put(...)` is a common pattern)
            if (data == null) {
                // a damageable item: 1.20.1's constructor gave every such stack a tag ({Damage:0}), so getTag never answered null for one (a flask's
                // effect list read from it). The view writes no data until the mod puts a key of its own (LiveItemTag.pending)
                return depletable(stack) ? LiveItemTag.pending(stack, null) : null;
            }
            return new LiveItemTag(stack, detach(stack, data)); // live: a mod that mutates what hasTag/getTag handed out keeps working
        }
        // the number keys read through to their components; the compound keys (a named or enchanted stack) are shown, and a mod's own keys still write
        // through, as they did into the 1.20.1 tag (weapon experience, settings saved by a menu packet)
        if (data != null) return new LiveItemTag(stack, detach(stack, data), compoundKeys(extra));
        // no custom data yet (a damaged or named stack): the same live view, which takes custom data only when the mod writes a key of its own (a write
        // into the former detached copy was lost, unlike the 1.20.1 tag)
        return LiveItemTag.pending(stack, compoundKeys(extra));
    }

    private static final java.lang.reflect.Constructor<CustomData> SHARING = sharingConstructor();

    private static java.lang.reflect.Constructor<CustomData> sharingConstructor() {
        try {
            java.lang.reflect.Constructor<CustomData> c = CustomData.class.getDeclaredConstructor(CompoundTag.class);
            org.kylepitcock.legacyconnector.compat.jdk.ReflectionCompat.setAccessible(c, true);
            return c;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /**
     * A pending view's first write: the stack's custom data becomes a tag sharing the view's map (later writes through the view land in the stack, as
     * into the 1.20.1 tag). If the stack got custom data meanwhile, the view's keys are merged into it instead.
     */
    static void attachShared(ItemStack stack, CompoundTag view) {
        CustomData current = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag plain = LiveItemTag.sharing(view);
        if (current != null || SHARING == null) {
            CompoundTag live = detach(stack, current == null ? CustomData.EMPTY : current);
            for (String key : plain.getAllKeys()) live.put(key, plain.get(key));
            return;
        }
        try {
            CustomData shared = SHARING.newInstance(plain);
            stack.set(DataComponents.CUSTOM_DATA, shared);
            LIVE.put(shared, new java.lang.ref.WeakReference<>(stack));
        } catch (ReflectiveOperationException e) {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(plain));
        }
    }

    /**
     * A detached legacy tag view using the supplied registry context. Unlike {@link #getTag(ItemStack)}, this method never detaches
     * or replaces CUSTOM_DATA on the source stack, so it is safe for read-only compatibility projections.
     */
    public static CompoundTag getTagCopy(ItemStack stack, HolderLookup.Provider provider) {
        if (stack.isEmpty()) return null;
        CompoundTag extra = converted(stack, provider);
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (extra == null) {
            if (data == null || data.isEmpty()) return null;
            return data.copyTag();
        }
        CompoundTag merged = data == null ? new CompoundTag() : data.copyTag();
        merged.merge(extra);
        return merged;
    }

    /**
     * Reconstructs the complete 1.20.1 ItemStack tag visible to MobBucketItem after entity spawning.
     *
     * <p>The normal legacy tag view restores vanilla componentized keys and residual CUSTOM_DATA. Bucket entity data is then
     * overlaid key-by-key, and ENTITY_DATA is restored under EntityTag. Every returned compound is detached; the stack is not
     * modified. Dedicated components win over colliding residual custom data.</p>
     */
    public static CompoundTag getBucketTag(ItemStack stack, HolderLookup.Provider provider) {
        if (stack.isEmpty()) return new CompoundTag();
        CompoundTag legacy = getTagCopy(stack, provider);
        if (legacy == null) legacy = new CompoundTag();
        return appendEntityStackComponents(stack, legacy);
    }

    /**
     * Reconstructs the nullable 1.20.1 ItemStack root tag used by EntityType.spawn(ItemStack).
     *
     * <p>Unlike MobBucketItem's post-spawn getOrCreateTag path, EntityType.spawn(ItemStack)
     * called getTag(), which returned null when the stack had no legacy root data. Preserve
     * that distinction while also projecting BUCKET_ENTITY_DATA and ENTITY_DATA into their
     * old root-tag locations. The returned tag is detached and the stack is never mutated.</p>
     */
    public static CompoundTag getSpawnTag(ItemStack stack, HolderLookup.Provider provider) {
        if (stack.isEmpty()) return null;

        CompoundTag legacy = getTagCopy(stack, provider);
        CustomData bucketData = stack.get(DataComponents.BUCKET_ENTITY_DATA);
        CustomData entityData = stack.get(DataComponents.ENTITY_DATA);
        boolean hasBucketData = bucketData != null && !bucketData.isEmpty();
        boolean hasEntityData = entityData != null && !entityData.isEmpty();

        if (legacy == null && !hasBucketData && !hasEntityData) return null;
        if (legacy == null) legacy = new CompoundTag();
        return appendEntityStackComponents(stack, legacy);
    }

    /** Applies dedicated bucket/entity data components to a detached legacy root-tag view. */
    private static CompoundTag appendEntityStackComponents(ItemStack stack, CompoundTag legacy) {
        CustomData bucketData = stack.get(DataComponents.BUCKET_ENTITY_DATA);
        if (bucketData != null && !bucketData.isEmpty()) {
            CompoundTag bucket = bucketData.copyTag();
            for (String key : bucket.getAllKeys()) {
                Tag value = bucket.get(key);
                if (value != null) legacy.put(key, value.copy());
            }
        }

        CustomData entityData = stack.get(DataComponents.ENTITY_DATA);
        if (entityData != null && !entityData.isEmpty()) {
            legacy.put("EntityTag", entityData.copyTag());
        }
        return legacy;
    }

    public static boolean hasTag(ItemStack stack) {
        return getTag(stack) != null;
    }

    /** A private custom data tag that writes through to the stack; the number keys that are components now go to them ({@link LiveItemTag}). */
    public static CompoundTag getOrCreateTag(ItemStack stack) {
        if (stack.isEmpty()) return new CompoundTag();
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        LiveItemTag tag = new LiveItemTag(stack, detach(stack, data == null ? CustomData.EMPTY : data));
        tag.absorb(); // asking for a tag to write into: number keys left in the custom data move to their components now (getTag only reads)
        return tag;
    }

    /** The converted keys that are compounds or lists ({@code display}, enchantments, block entity data); null when there are none. */
    private static CompoundTag compoundKeys(CompoundTag extra) {
        CompoundTag out = null;
        for (String key : extra.getAllKeys()) {
            if (LiveItemTag.isRoutedKey(key)) continue;
            if (out == null) out = new CompoundTag();
            out.put(key, extra.get(key));
        }
        return out;
    }

    /** Writes the compound keys a live tag shows back to their components (the number components are left as they are). */
    static void writeCompoundKeys(ItemStack stack, CompoundTag shown) {
        stack.remove(DataComponents.CUSTOM_NAME);
        stack.remove(DataComponents.LORE);
        stack.remove(DataComponents.ENCHANTMENTS);
        stack.remove(DataComponents.STORED_ENCHANTMENTS);
        stack.remove(DataComponents.BLOCK_ENTITY_DATA);
        stack.remove(DataComponents.ENTITY_DATA);
        // the contents show as BlockEntityTag.Items: written back from there (an item whose default has a container keeps an empty one)
        if (holdsContainer(stack)) {
            if (stack.getItem().components().has(DataComponents.CONTAINER)) stack.set(DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.EMPTY);
            else stack.remove(DataComponents.CONTAINER);
        }
        applyCompoundKeys(stack, shown.copy());
    }

    /** Custom data instances made live for one stack (weak keys compare by identity). */
    private static final java.util.Map<CustomData, java.lang.ref.WeakReference<ItemStack>> LIVE = new com.google.common.collect.MapMaker().weakKeys().makeMap();

    private static boolean isLive(ItemStack stack, CustomData data) {
        java.lang.ref.WeakReference<ItemStack> owner = LIVE.get(data);
        return owner != null && owner.get() == stack;
    }

    private static CompoundTag detach(ItemStack stack, CustomData data) {
        if (stack.get(DataComponents.CUSTOM_DATA) == data && isLive(stack, data)) return data.getUnsafe();
        CustomData fresh = CustomData.of(data.getUnsafe());
        stack.set(DataComponents.CUSTOM_DATA, fresh);
        LIVE.put(fresh, new java.lang.ref.WeakReference<>(stack));
        return fresh.getUnsafe();
    }

    /** After {@code ItemStack.copy()}: a source stack with a live tag keeps writing into it, so the copy gets the data as its own, as 1.20.1 deep-copied the tag. */
    public static void unshareCopy(ItemStack source, ItemStack copy) {
        if (LIVE.isEmpty() || copy == source || copy.isEmpty()) return;
        CustomData data = source.get(DataComponents.CUSTOM_DATA);
        if (data != null && copy.get(DataComponents.CUSTOM_DATA) == data && isLive(source, data))
            copy.set(DataComponents.CUSTOM_DATA, CustomData.of(data.getUnsafe()));
    }

    public static CompoundTag getTagElement(ItemStack stack, String key) {
        CompoundTag tag = getTag(stack);
        return tag != null && tag.contains(key, Tag.TAG_COMPOUND) ? tag.getCompound(key) : null;
    }

    public static CompoundTag getOrCreateTagElement(ItemStack stack, String key) {
        CompoundTag tag = getOrCreateTag(stack);
        if (tag.contains(key, Tag.TAG_COMPOUND)) return tag.getCompound(key);
        CompoundTag fresh = new CompoundTag();
        tag.put(key, fresh);
        return fresh;
    }

    // ------------------------------------------------------------------ writing

    /** The 1.20.1 {@code setTag}: null clears; converted keys go to their components, the rest to custom data. */
    public static void setTag(ItemStack stack, CompoundTag tag) {
        if (stack.isEmpty()) return;
        stack.remove(DataComponents.CUSTOM_DATA);
        if (tag == null) {
            clearConverted(stack);
            return;
        }
        CompoundTag rest = tag.copy();
        applyConverted(stack, rest);
        if (!rest.isEmpty() || tag.isEmpty()) stack.set(DataComponents.CUSTOM_DATA, CustomData.of(rest));   // setTag(new CompoundTag()) leaves an empty tag, not none
    }

    public static void addTagElement(ItemStack stack, String key, Tag value) {
        if (stack.isEmpty()) return;
        CompoundTag whole = getTag(stack);
        whole = whole == null ? new CompoundTag() : whole.copy();
        whole.put(key, value);
        setTag(stack, whole);
    }

    public static void removeTagKey(ItemStack stack, String key) {
        CompoundTag whole = getTag(stack);
        if (whole == null || !whole.contains(key)) return;
        whole = whole.copy();
        whole.remove(key);
        setTag(stack, whole);
    }

    // ------------------------------------------------------------------ whole stacks

    /** The 1.20.1 {@code ItemStack.save(CompoundTag)}: {@code id}, {@code Count}, {@code tag} for readers of the old form, plus the full component form. */
    public static CompoundTag save(ItemStack stack, CompoundTag out) {
        if (stack.isEmpty()) return out;
        HolderLookup.Provider provider = MigrateContext.provider();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!registered(stack.getItem())) {
            // never registered: the registry's default name, as 1.16/1.20.1 wrote it (1.21.1's codec throws on the unbound holder)
            out.putString("id", id.toString());
            out.putByte("Count", (byte) Math.min(stack.getCount(), 127));
            out.putInt("count", stack.getCount());
            return out;
        }
        out.putString("id", id.toString());
        out.putByte("Count", (byte) Math.min(stack.getCount(), 127));
        out.putInt("count", stack.getCount());
        CompoundTag legacy = getTag(stack);
        if (legacy != null) out.put("tag", legacy);
        Tag modern = stack.save(provider);
        if (modern instanceof CompoundTag m && m.contains("components", Tag.TAG_COMPOUND)) out.put("components", m.getCompound("components"));
        return out;
    }

    /** Whether {@code item} is in the item registry (an item a mod made but never registered has an unbound holder). */
    public static boolean registered(net.minecraft.world.item.Item item) {
        if (BuiltInRegistries.ITEM.getResourceKey(item).isPresent()) return true;
        reportUnregistered(item);
        return false;
    }

    private static final java.util.Set<Class<?>> UNREGISTERED_REPORTED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * Once per item class: a legacy mod wrote a stack of an item no registration names. Written as 1.16 did (air), but the item itself was never
     * registered, which is the defect to find: the class and the stack trace of the first write say whose it is.
     */
    private static void reportUnregistered(net.minecraft.world.item.Item item) {
        if (item == null || !UNREGISTERED_REPORTED.add(item.getClass())) return;
        org.slf4j.LoggerFactory.getLogger("LegacyConnector/Items").warn(
                "A legacy mod wrote a stack of an item that was never registered ({}); it is written as air, as 1.16 did",
                item.getClass().getName(), new Throwable("where the stack was written"));
    }

    /** The 1.20.1 {@code ItemStack.of(CompoundTag)}: reads the component form when present, else the 1.20.1 {@code id}/{@code Count}/{@code tag}. */
    public static ItemStack of(CompoundTag tag) {
        if (tag == null || !tag.contains("id", Tag.TAG_STRING)) return ItemStack.EMPTY;
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("id"));
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) return ItemStack.EMPTY;
        Item item = org.kylepitcock.legacyconnector.core.host.HostRegistries.get(BuiltInRegistries.ITEM, id);
        if (tag.contains("components", Tag.TAG_COMPOUND)) {
            CompoundTag modern = new CompoundTag();
            modern.putString("id", id.toString());
            modern.putInt("count", Math.max(1, tag.contains("count", Tag.TAG_ANY_NUMERIC) ? tag.getInt("count") : tag.getByte("Count")));
            modern.put("components", tag.getCompound("components"));
            ItemStack parsed = ItemStack.parseOptional(MigrateContext.provider(), modern);
            if (!parsed.isEmpty()) return parsed;
        }
        int count = tag.contains("count", Tag.TAG_ANY_NUMERIC) ? tag.getInt("count") : tag.contains("Count", Tag.TAG_ANY_NUMERIC) ? tag.getByte("Count") : 1;
        ItemStack stack = new ItemStack(item, count);
        if (tag.contains("tag", Tag.TAG_COMPOUND)) setTag(stack, tag.getCompound("tag"));
        return stack;
    }

    public static boolean isSameItemSameTags(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameComponents(a, b);
    }

    // ------------------------------------------------------------------ display name

    public static boolean hasCustomHoverName(ItemStack stack) {
        return stack.has(DataComponents.CUSTOM_NAME);
    }

    public static ItemStack setHoverName(ItemStack stack, Component name) {
        if (name == null) stack.remove(DataComponents.CUSTOM_NAME);
        else stack.set(DataComponents.CUSTOM_NAME, name);
        return stack;
    }

    /** 1.20.1 {@code ItemStack.resetHoverName()}. */
    public static void resetHoverName(ItemStack stack) {
        stack.remove(DataComponents.CUSTOM_NAME);
    }

    // ------------------------------------------------------------------ converted keys

    /** The keys 1.20.1 kept in the stack tag that 1.21.1 has components for; null when the stack has none of them. */
    private static CompoundTag converted(ItemStack stack) {
        return converted(stack, MigrateContext.provider());
    }

    private static CompoundTag converted(ItemStack stack, HolderLookup.Provider provider) {
        CompoundTag out = null;
        int damage = stack.getOrDefault(DataComponents.DAMAGE, 0);
        if (damage > 0) (out = nonNull(out)).putInt("Damage", damage);
        Integer repair = stack.get(DataComponents.REPAIR_COST);
        if (repair != null && repair > 0) (out = nonNull(out)).putInt("RepairCost", repair);
        if (stack.has(DataComponents.UNBREAKABLE)) (out = nonNull(out)).putBoolean("Unbreakable", true);
        CustomModelData cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (cmd != null) (out = nonNull(out)).putInt("CustomModelData", cmd.value());
        net.minecraft.world.level.saveddata.maps.MapId mapId = stack.get(DataComponents.MAP_ID);
        if (mapId != null && stack.getItem() instanceof net.minecraft.world.item.MapItem) (out = nonNull(out)).putInt("map", mapId.id());
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        ItemLore lore = stack.get(DataComponents.LORE);
        if (name != null || (lore != null && !lore.lines().isEmpty())) {
            CompoundTag display = new CompoundTag();
            if (name != null) display.putString("Name", Component.Serializer.toJson(name, provider));
            if (lore != null && !lore.lines().isEmpty()) {
                ListTag lines = new ListTag();
                for (Component line : lore.lines()) lines.add(StringTag.valueOf(Component.Serializer.toJson(line, provider)));
                display.put("Lore", lines);
            }
            (out = nonNull(out)).put("display", display);
        }
        ListTag ench = enchantments(stack.get(DataComponents.ENCHANTMENTS));
        if (ench != null) (out = nonNull(out)).put("Enchantments", ench);
        ListTag stored = enchantments(stack.get(DataComponents.STORED_ENCHANTMENTS));
        if (stored != null) (out = nonNull(out)).put("StoredEnchantments", stored);
        CompoundTag beTag = blockEntityTag(stack);
        if (beTag != null) (out = nonNull(out)).put("BlockEntityTag", beTag);
        // a spawn egg's, painting's or armor stand's entity data (1.20.1: EntityTag, read by mods' tooltips and placement code)
        CustomData entity = stack.get(DataComponents.ENTITY_DATA);
        if (entity != null && !entity.isEmpty()) (out = nonNull(out)).put("EntityTag", entity.copyTag());
        return out;
    }

    /**
     * The 1.20.1 {@code BlockEntityTag} of a stack (a copy; null when it has none): the block entity data, and a container item's contents (a shulker
     * box: 1.20.1 {@code BlockEntityTag.Items}, 1.21.1 the container component) as its {@code Items}, which mods' tooltips and previews read.
     */
    public static CompoundTag blockEntityTag(ItemStack stack) {
        CustomData be = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        CompoundTag beTag = be != null && !be.isEmpty() ? be.copyTag() : null;
        ListTag items = containerItems(stack.get(DataComponents.CONTAINER));
        if (items != null && (beTag == null || !beTag.contains("Items", Tag.TAG_LIST))) (beTag = nonNull(beTag)).put("Items", items);
        return beTag;
    }

    /** The 1.20.1 {@code Items} list of a container component ({@code Slot} + the 1.20.1 item form per filled slot); null when it holds nothing. */
    static ListTag containerItems(net.minecraft.world.item.component.ItemContainerContents contents) {
        if (contents == null || contents == net.minecraft.world.item.component.ItemContainerContents.EMPTY) return null;
        net.minecraft.core.NonNullList<ItemStack> slots = net.minecraft.core.NonNullList.withSize(contents.getSlots(), ItemStack.EMPTY);
        contents.copyInto(slots);
        ListTag list = new ListTag();
        for (int i = 0; i < slots.size(); i++) {
            ItemStack s = slots.get(i);
            if (s.isEmpty()) continue;
            CompoundTag t = new CompoundTag();
            t.putByte("Slot", (byte) i);
            list.add(save(s, t));
        }
        return list.isEmpty() ? null : list;
    }

    /** The container component of a 1.20.1 {@code Items} list ({@code Slot} per entry; an entry without one takes the next slot). */
    static net.minecraft.world.item.component.ItemContainerContents containerOf(ListTag items) {
        List<ItemStack> slots = new ArrayList<>();
        int next = 0;
        for (int i = 0; i < items.size(); i++) {
            CompoundTag t = items.getCompound(i);
            int slot = t.contains("Slot", Tag.TAG_ANY_NUMERIC) ? t.getByte("Slot") & 255 : next;
            next = slot + 1;
            ItemStack s = of(t);
            if (s.isEmpty()) continue;
            while (slots.size() <= slot) slots.add(ItemStack.EMPTY);
            slots.set(slot, s);
        }
        return net.minecraft.world.item.component.ItemContainerContents.fromItems(slots);
    }

    /** Whether the item keeps its contents in the container component (shulker boxes, chests, barrels... and any item a mod gave one). */
    private static boolean holdsContainer(ItemStack stack) {
        return stack.has(DataComponents.CONTAINER) || stack.getItem().components().has(DataComponents.CONTAINER);
    }

    private static CompoundTag nonNull(CompoundTag t) {
        return t != null ? t : new CompoundTag();
    }

    private static ListTag enchantments(ItemEnchantments e) {
        if (e == null || e.isEmpty()) return null;
        ListTag list = new ListTag();
        for (var entry : e.entrySet()) {
            CompoundTag c = new CompoundTag();
            entry.getKey().unwrapKey().ifPresent(k -> c.putString("id", k.location().toString()));
            c.putShort("lvl", (short) entry.getIntValue());
            list.add(c);
        }
        return list;
    }

    private static void clearConverted(ItemStack stack) {
        stack.remove(DataComponents.REPAIR_COST);
        stack.remove(DataComponents.UNBREAKABLE);
        stack.remove(DataComponents.CUSTOM_MODEL_DATA);
        if (stack.getItem() instanceof net.minecraft.world.item.MapItem) stack.remove(DataComponents.MAP_ID);
        stack.remove(DataComponents.CUSTOM_NAME);
        stack.remove(DataComponents.LORE);
        stack.remove(DataComponents.ENCHANTMENTS);
        stack.remove(DataComponents.STORED_ENCHANTMENTS);
        stack.remove(DataComponents.BLOCK_ENTITY_DATA);
        stack.remove(DataComponents.ENTITY_DATA);
        stack.remove(DataComponents.DAMAGE);
        if (depletable(stack)) stack.set(DataComponents.DAMAGE, 0);
    }

    /**
     * 1.20.1's {@code getItem().canBeDepleted()} (max damage above 0), which gave a stack its {@code Damage} tag: the item's max_damage component. Not
     * {@code isDamageableItem()}: that also asks for the damage component (just removed while converting) and the unbreakable flag, and mods inject
     * into it with handlers that read the stack's tag through this class (a modifier that makes a tool unbreakable), which would recurse.
     */
    private static boolean depletable(ItemStack stack) {
        return stack.has(DataComponents.MAX_DAMAGE);
    }

    /** Moves the converted keys out of {@code tag} (what stays is custom data) into components. */
    private static void applyConverted(ItemStack stack, CompoundTag tag) {
        clearConverted(stack);
        if (tag.contains("Damage", Tag.TAG_ANY_NUMERIC)) {
            if (depletable(stack)) stack.set(DataComponents.DAMAGE, tag.getInt("Damage"));
            tag.remove("Damage");
        }
        if (tag.contains("RepairCost", Tag.TAG_ANY_NUMERIC)) {
            stack.set(DataComponents.REPAIR_COST, tag.getInt("RepairCost"));
            tag.remove("RepairCost");
        }
        if (tag.contains("Unbreakable", Tag.TAG_ANY_NUMERIC)) {
            if (tag.getBoolean("Unbreakable")) stack.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
            tag.remove("Unbreakable");
        }
        if (tag.contains("CustomModelData", Tag.TAG_ANY_NUMERIC)) {
            stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(tag.getInt("CustomModelData")));
            tag.remove("CustomModelData");
        }
        if (stack.getItem() instanceof net.minecraft.world.item.MapItem && tag.contains("map", Tag.TAG_ANY_NUMERIC)) {
            stack.set(DataComponents.MAP_ID, new net.minecraft.world.level.saveddata.maps.MapId(tag.getInt("map")));
            tag.remove("map");
        }
        applyCompoundKeys(stack, tag);
    }

    /** Moves {@code display}, the enchantment lists, {@code BlockEntityTag} and {@code EntityTag} out of {@code tag} into their components. */
    private static void applyCompoundKeys(ItemStack stack, CompoundTag tag) {
        if (tag.contains("display", Tag.TAG_COMPOUND)) {
            CompoundTag display = tag.getCompound("display");
            HolderLookup.Provider provider = MigrateContext.provider();
            if (display.contains("Name", Tag.TAG_STRING)) {
                try {
                    stack.set(DataComponents.CUSTOM_NAME, Component.Serializer.fromJson(display.getString("Name"), provider));
                } catch (RuntimeException ignored) {
                    // malformed old name: dropped
                }
                display.remove("Name");
            }
            if (display.contains("Lore", Tag.TAG_LIST)) {
                List<Component> lines = new ArrayList<>();
                ListTag lore = display.getList("Lore", Tag.TAG_STRING);
                for (int i = 0; i < lore.size(); i++) {
                    try {
                        lines.add(Component.Serializer.fromJson(lore.getString(i), provider));
                    } catch (RuntimeException ignored) {
                        // malformed line: dropped
                    }
                }
                if (!lines.isEmpty()) stack.set(DataComponents.LORE, new ItemLore(lines));
                display.remove("Lore");
            }
            if (display.isEmpty()) tag.remove("display");
        }
        enchantmentsFrom(stack, tag, "Enchantments", false);
        enchantmentsFrom(stack, tag, "StoredEnchantments", true);
        if (tag.contains("BlockEntityTag", Tag.TAG_COMPOUND)) {
            CompoundTag be = tag.getCompound("BlockEntityTag").copy();
            if (be.contains("Items", Tag.TAG_LIST) && holdsContainer(stack)) {
                // the contents of a container item are its container component in 1.21.1 (the block entity reads them from there when placed)
                stack.set(DataComponents.CONTAINER, containerOf(be.getList("Items", Tag.TAG_COMPOUND)));
                be.remove("Items");
                if (be.isEmpty() || be.size() == 1 && be.contains("id", Tag.TAG_STRING)) {
                    stack.remove(DataComponents.BLOCK_ENTITY_DATA);
                    tag.remove("BlockEntityTag");
                    be = null;
                }
            }
            if (be == null) {
                // nothing but the contents: the container component holds them
            } else if (be.contains("id", Tag.TAG_STRING)) stack.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(be));
            else if (stack.getItem() instanceof net.minecraft.world.item.BlockItem bi) {
                var type = bi.getBlock() instanceof net.minecraft.world.level.block.EntityBlock eb
                        ? eb.newBlockEntity(net.minecraft.core.BlockPos.ZERO, bi.getBlock().defaultBlockState()) : null;
                if (type != null) {
                    ResourceLocation key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type.getType());
                    if (key != null) be.putString("id", key.toString());
                }
                stack.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(be));
            }
            tag.remove("BlockEntityTag");
        }
        if (tag.contains("EntityTag", Tag.TAG_COMPOUND)) {
            // 1.21.1's entity data needs the entity id, which 1.20.1's EntityTag often left out (a painting's {variant:...}): taken from the item;
            // without one the tag stays custom data, as before
            CompoundTag entity = tag.getCompound("EntityTag").copy();
            if (!entity.contains("id", Tag.TAG_STRING)) {
                net.minecraft.world.entity.EntityType<?> type = entityTypeOf(stack);
                if (type != null) entity.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
            }
            if (entity.contains("id", Tag.TAG_STRING)) {
                stack.set(DataComponents.ENTITY_DATA, CustomData.of(entity));
                tag.remove("EntityTag");
            }
        }
    }

    /** The entity an item places, for an EntityTag written without an id: a spawn egg's own type, a painting, an item frame, an armor stand. */
    private static net.minecraft.world.entity.EntityType<?> entityTypeOf(ItemStack stack) {
        net.minecraft.world.item.Item item = stack.getItem();
        if (item instanceof net.minecraft.world.item.SpawnEggItem egg) return egg.getType(new ItemStack(item));
        if (item == net.minecraft.world.item.Items.PAINTING) return net.minecraft.world.entity.EntityType.PAINTING;
        if (item == net.minecraft.world.item.Items.ITEM_FRAME) return net.minecraft.world.entity.EntityType.ITEM_FRAME;
        if (item == net.minecraft.world.item.Items.GLOW_ITEM_FRAME) return net.minecraft.world.entity.EntityType.GLOW_ITEM_FRAME;
        if (item instanceof net.minecraft.world.item.ArmorStandItem) return net.minecraft.world.entity.EntityType.ARMOR_STAND;
        return null;
    }

    private static void enchantmentsFrom(ItemStack stack, CompoundTag tag, String key, boolean stored) {
        if (!tag.contains(key, Tag.TAG_LIST)) return;
        ListTag list = tag.getList(key, Tag.TAG_COMPOUND);
        var lookup = MigrateContext.registries().lookup(Registries.ENCHANTMENT);
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        if (lookup.isPresent()) {
            for (int i = 0; i < list.size(); i++) {
                CompoundTag c = list.getCompound(i);
                ResourceLocation id = ResourceLocation.tryParse(c.getString("id"));
                if (id == null) continue;
                Holder<Enchantment> h = lookup.get().get(net.minecraft.resources.ResourceKey.create(Registries.ENCHANTMENT, id)).orElse(null);
                if (h != null) m.set(h, c.getShort("lvl"));
            }
        }
        stack.set(stored ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS, m.toImmutable());
        tag.remove(key);
    }
}
