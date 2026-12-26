package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;

/** 1.12.2 {@code ItemStack}: an item, a count, a damage/metadata value and a tag. Converted to the modern stack at the boundaries. */
@com.google.gson.annotations.JsonAdapter(org.kylebeep.legacyconnector.v1_12_2.bridge.LegacyGson1122.ItemStackAdapter.class)
public final class ItemStack implements legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.ICapabilitySerializable<NBTTagCompound> {
    public static final ItemStack EMPTY = new ItemStack((Item) null);

    private Item item;
    private int stackSize;
    private int itemDamage;
    private NBTTagCompound stackTagCompound;
    /**
     * The modern stack this one is a live view of (a stack in a hand, an inventory slot, ...), or null. Count and damage changes are
     * written through at once, tag changes when the bridges flush the views after a legacy callback ({@link
     * org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122#flushViews}).
     */
    private net.minecraft.world.item.ItemStack mcc$backing;
    /** The stack came from a mod ore's deepslate variant: legacy code sees the ore's own item, the conversion back keeps the variant. */
    public boolean mcc$deepslate;
    /**
     * The ore block 1.12 dropped for iron or gold ore, which drops raw metal in the game ({@code OldOreDrops}). Copies keep the mark, and a dropped
     * item made of a stack that still is that ore is the raw metal.
     */
    public boolean mcc$shownAsOre;
    /** The capabilities the item attached to this stack ({@code Item.initCapabilities}), made on first use. */
    private legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.ICapabilityProvider mcc$capabilities;
    private boolean mcc$capabilitiesMade;
    /** Phantom: the item's registry delegate (1.12 kept it on the stack). */
    @Deprecated private legacyconnector.v1_12_2.net.minecraftforge.registries.IRegistryDelegate<Item> delegate;

    public static legacyconnector.v1_12_2.net.minecraftforge.registries.IRegistryDelegate<Item> mcc$get$delegate(ItemStack stack) {
        Item item = stack.getItem();
        return item == null ? null : item.delegate;
    }
    /** Forge's decimal format for attribute tooltips. */
    public static final java.text.DecimalFormat DECIMALFORMAT = new java.text.DecimalFormat("#.##");

    public ItemStack(Item item) {
        this(item, 1);
    }

    public ItemStack(Item item, int amount) {
        this(item, amount, 0);
    }

    public ItemStack(Item item, int amount, int meta) {
        this.item = item;
        this.stackSize = item == null ? 0 : amount;
        this.itemDamage = meta;
        if (meta > 0 && meta != 32767 && item != null && item.mcc$vanillaModern == net.minecraft.world.item.Items.POTION) mcc$potion18(meta);
    }

    /**
     * 1.8 kept a potion's kind in its damage value (8193 regeneration, 16384 and up: splash; the low bits alone name the effect); a 1.9+ potion's is
     * 0, or the recipe wildcard 32767, which stays. The stack becomes the potion 1.9+ names in the {@code Potion} tag.
     */
    private void mcc$potion18(int meta) {
        if ((meta & 0x4000) != 0) this.item = legacyconnector.v1_12_2.net.minecraft.init.Items.SPLASH_POTION;
        this.itemDamage = 0;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Potion", "minecraft:" + org.kylebeep.legacyconnector.v1_8_9.bridge.PotionMeta189.type(meta));
        this.stackTagCompound = tag;
    }

    public ItemStack(legacyconnector.v1_12_2.net.minecraft.block.Block block) {
        this(block, 1);
    }

    public ItemStack(legacyconnector.v1_12_2.net.minecraft.block.Block block, int amount) {
        this(block, amount, 0);
    }

    public ItemStack(legacyconnector.v1_12_2.net.minecraft.block.Block block, int amount, int meta) {
        this(org.kylebeep.legacyconnector.v1_12_2.bridge.Registries1122.itemOf(block), amount, meta);
    }

    public ItemStack(NBTTagCompound tag) {
        this((Item) null);
        var present = tag == null ? null : org.kylebeep.legacyconnector.core.OldStackTags.present(tag.mcc$modern(), org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122::registries);
        if (present != null) { // the present game's shape: a mod reads the save of one of the game's entities or chests
            ItemStack read = org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.fromModern(present);
            if (read.isEmpty()) return;
            this.item = read.item;
            this.stackSize = read.getCount();
            this.itemDamage = read.getMetadata();
            this.stackTagCompound = read.getTagCompound();
            this.mcc$deepslate = read.mcc$deepslate;
        } else if (tag != null && tag.hasKey("id")) {
            var found = org.kylebeep.legacyconnector.v1_12_2.bridge.SavedItems1122.read(tag, org.kylebeep.legacyconnector.v1_12_2.bridge.Registries1122.ITEMS.getValue(
                    new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation(tag.getString("id"))));
            if (found != null) {
                this.item = found;
                this.stackSize = tag.getByte("Count");
                this.itemDamage = Math.max(0, tag.getShort("Damage"));
                if (tag.hasKey("tag", 10)) this.stackTagCompound = tag.getCompoundTag("tag");
                if (tag.hasKey("ForgeCaps", 10)) this.mcc$capNbt = tag.getCompoundTag("ForgeCaps");
                this.mcc$deepslate = tag.getBoolean("mcc$deepslate");
            }
        }
    }

    public boolean isEmpty() {
        if (mcc$backing != null) stackSize = mcc$backing.getCount();
        return this == EMPTY || item == null || item == legacyconnector.v1_12_2.net.minecraft.init.Items.AIR || stackSize <= 0;
    }

    /** Binds this stack as a live view of a modern stack (see {@link #mcc$backing}). */
    public void mcc$bind(net.minecraft.world.item.ItemStack backing) {
        mcc$shareCaps(backing);
        this.mcc$backing = backing;
        this.mcc$seenTag = stackTagCompound == null ? null : stackTagCompound.mcc$modern().copy();
    }

    /** The tag as last read or written, so an unchanged tag is not written back. */
    private net.minecraft.nbt.CompoundTag mcc$seenTag;

    public net.minecraft.world.item.ItemStack mcc$backing() {
        return mcc$backing;
    }

    /** Re-reads the tag when modern code changed the backing stack's data since the last read; marks the view for flushing. */
    private void mcc$refreshTag() { mcc$refreshTag(true); }

    // Forge 1.20.1 port: a 1.20.1 stack still carries one NBT tag, so the legacy tag is that tag, copied both ways (NeoForge 1.21.1
    // split it into data components and synced each one; see build.neoforge history).
    // ench is mirrored to the modern Enchantments list on commit (Enchantments1122.toModern).
    // shortcut: other keys whose format changed since 1.12 (display.Name as JSON,
    // book pages as JSON) pass through unconverted; upgrade when a tested mod relies on written books or names on stacks.
    private void mcc$refreshTag(boolean markTouched) {
        var b = mcc$backing;
        if (b == null) return;
        var maker = mcc$capMaker == null ? null : mcc$capMaker.get();
        if (maker != null && maker != this && maker.mcc$backing == b) maker.mcc$commit(); // what the capabilities changed is the stack's too
        var modern = b.getTag();
        if (modern != null && modern.isEmpty()) modern = null;
        if (!java.util.Objects.equals(modern, mcc$seenTag)) {
            mcc$hold(mcc$merge(mcc$seenTag, stackTagCompound == null ? null : stackTagCompound.mcc$modern(), modern));
            mcc$seenTag = modern == null ? null : modern.copy();
            if (item != null && item.mcc$stackView != null && stackTagCompound != null) item.mcc$stackView.read(stackTagCompound.mcc$modern());
        }
        if (markTouched) org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.touched(this);
    }

    /** Makes the tag say {@code content}, in place: legacy code keeps the tag object it got from getTagCompound and goes on editing it. */
    private void mcc$hold(net.minecraft.nbt.CompoundTag content) {
        if (content == null || content.isEmpty()) stackTagCompound = null;
        else if (stackTagCompound == null) stackTagCompound = new NBTTagCompound(content.copy());
        else mcc$become(stackTagCompound.mcc$modern(), content);
    }

    private static void mcc$become(net.minecraft.nbt.CompoundTag held, net.minecraft.nbt.CompoundTag content) {
        for (String k : new java.util.ArrayList<>(held.getAllKeys())) if (!content.contains(k)) held.remove(k);
        for (String k : content.getAllKeys()) {
            net.minecraft.nbt.Tag was = held.get(k), now = content.get(k);
            if (java.util.Objects.equals(was, now)) continue;
            if (was instanceof net.minecraft.nbt.CompoundTag a && now instanceof net.minecraft.nbt.CompoundTag c) mcc$become(a, c);
            else held.put(k, now.copy());
        }
    }

    /** {@code current} with what legacy code changed in {@code now} against {@code before}; in the compounds vanilla shares with mods key by key. */
    private static net.minecraft.nbt.CompoundTag mcc$merge(net.minecraft.nbt.CompoundTag before, net.minecraft.nbt.CompoundTag now, net.minecraft.nbt.CompoundTag current) {
        net.minecraft.nbt.CompoundTag merged = current == null ? new net.minecraft.nbt.CompoundTag() : current.copy();
        java.util.Set<String> keys = new java.util.HashSet<>();
        if (before != null) keys.addAll(before.getAllKeys());
        if (now != null) keys.addAll(now.getAllKeys());
        for (String k : keys) {
            net.minecraft.nbt.Tag was = before == null ? null : before.get(k), mine = now == null ? null : now.get(k);
            if (java.util.Objects.equals(was, mine)) continue;
            if ((k.equals("display") || k.equals("BlockEntityTag")) && merged.get(k) instanceof net.minecraft.nbt.CompoundTag there
                    && (was == null || was instanceof net.minecraft.nbt.CompoundTag) && (mine == null || mine instanceof net.minecraft.nbt.CompoundTag)) {
                var both = mcc$merge((net.minecraft.nbt.CompoundTag) was, (net.minecraft.nbt.CompoundTag) mine, there);
                if (both.isEmpty() && mine == null) merged.remove(k);
                else merged.put(k, both);
            } else if (mine == null) merged.remove(k);
            else merged.put(k, mine.copy());
        }
        return merged;
    }

    /** What {@link #mcc$commitWrites} last wrote: nothing to do while the tag, its writes and the modern stack are these. */
    private NBTTagCompound mcc$quietTag;
    private int mcc$quietWrites;
    private net.minecraft.world.item.ItemStack mcc$quietBacking;

    /**
     * {@link #mcc$commit} for a stack read again and again: only when something was written to the tag since the last call. A byte or int array
     * changed inside the tag is not seen here, the full comparison of {@link #mcc$commit} finds it.
     */
    public void mcc$commitWrites() {
        var tag = stackTagCompound;
        int writes = tag == null ? 0 : tag.mcc$writes();
        if (tag == mcc$quietTag && writes == mcc$quietWrites && mcc$backing == mcc$quietBacking
                && (item == null || item.mcc$stackView == null)) return;
        mcc$commit();
        mcc$quietTag = stackTagCompound;
        mcc$quietWrites = tag == stackTagCompound ? writes : stackTagCompound == null ? 0 : stackTagCompound.mcc$writes();
        mcc$quietBacking = mcc$backing;
    }

    /** Writes the tag of a view back into its modern stack. */
    public void mcc$commit() {
        var b = mcc$backing;
        if (b == null || b.isEmpty()) return;
        if (stackTagCompound != null) stackTagCompound.mcc$owner = this;
        if (item != null && item.mcc$stackView != null && stackTagCompound != null) item.mcc$stackView.write(stackTagCompound.mcc$modern());
        if (stackTagCompound != null) org.kylebeep.legacyconnector.v1_12_2.bridge.Enchantments1122.toModern(stackTagCompound.mcc$modern());
        net.minecraft.nbt.CompoundTag now = stackTagCompound == null || stackTagCompound.isEmpty() ? null : stackTagCompound.mcc$modern();
        if (java.util.Objects.equals(now, mcc$seenTag == null || mcc$seenTag.isEmpty() ? null : mcc$seenTag)) return;
        var before = mcc$seenTag;
        var current = b.getTag();
        if (!java.util.Objects.equals(current == null || current.isEmpty() ? null : current, before == null || before.isEmpty() ? null : before)) {
            // the stack's tag changed since this view read it (modern code, another view): only the keys the legacy code changed go over
            // it, as the 1.7.10 view does; writing the whole stale tag put old values back (rerolled affixes, lost charges)
            var merged = mcc$merge(before, now, current);
            now = merged.isEmpty() ? null : merged;
            // in place: legacy code keeps the tag object it got from getTagCompound and goes on editing it
            if (stackTagCompound == null) mcc$hold(merged);
            else mcc$become(stackTagCompound.mcc$modern(), merged);
        }
        mcc$seenTag = now == null ? null : now.copy();
        b.setTag(now == null ? null : now.copy());
    }

    private void mcc$writeCount() {
        if (mcc$backing != null) mcc$backing.setCount(Math.max(0, stackSize));
    }

    /** Minecraft 1.9 to 1.10: replaces the stack's item. */
    public void setItem(Item item) {
        if (item != this.item) mcc$resetCaps(null); // Forge 1.8.9 to 1.10.2 made new providers for another item
        this.item = item;
        if (mcc$backing != null && item != null) org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.followItem(this, mcc$backing);
        mcc$changed();
    }

    /** The item of the stack; an empty stack has the air item (mods read the registry name of any stack's item). */
    public Item getItem() {
        return item != null ? item : legacyconnector.v1_12_2.net.minecraft.init.Items.AIR;
    }

    public int getCount() {
        return isEmpty() ? 0 : stackSize;
    }

    public void setCount(int count) {
        this.stackSize = count;
        mcc$changed();
        mcc$writeCount();
    }

    public void grow(int count) {
        if (mcc$backing != null) stackSize = mcc$backing.getCount();
        this.stackSize += count;
        mcc$changed();
        mcc$writeCount();
    }

    public void shrink(int count) {
        if (mcc$backing != null) stackSize = mcc$backing.getCount();
        this.stackSize -= count;
        mcc$changed();
        mcc$writeCount();
    }

    /**
     * Where a stack read from a modern inventory goes back to when it changes (a player's held item, an inventory slot): the
     * legacy code holds the very stack the slot had in 1.12.2 and shrinks or damages it in place.
     */
    private transient java.util.function.Consumer<ItemStack> mcc$sink;

    public ItemStack mcc$bind(java.util.function.Consumer<ItemStack> sink) {
        if (this != EMPTY) this.mcc$sink = sink;
        return this;
    }

    private void mcc$changed() {
        var sink = mcc$sink;
        if (sink != null) sink.accept(this);
    }

    public int getMetadata() {
        return mcc$rawDamage();
    }

    /** Forge: the item decides where a stack's damage lives ({@code Item.getDamage}). */
    public int getItemDamage() {
        return item == null ? mcc$rawDamage() : item.getDamage(this);
    }

    public void setItemDamage(int damage) {
        if (item == null) mcc$setRawDamage(damage);
        else item.setDamage(this, damage);
    }

    /** The stored damage/metadata value (read through to a view's modern stack for damageable items). */
    public int mcc$rawDamage() {
        if (item != null && item.mcc$stackView != null && getTagCompound() != null) {
            int shown = item.mcc$stackView.damage(stackTagCompound.mcc$modern());
            if (shown >= 0) return shown;
        }
        var b = mcc$backing;
        if (b != null && (mcc$worn(b) || mcc$stackDurability())) itemDamage = b.getDamageValue();
        return itemDamage;
    }

    /** The modern stack's damage is wear; an unbreakable one keeps what it had, though the game no longer calls it damageable. */
    private static boolean mcc$worn(net.minecraft.world.item.ItemStack b) {
        return b.has(net.minecraft.core.component.DataComponents.MAX_DAMAGE);
    }

    /** The item's durability depends on the stack: its damage lives in the modern stack's damage value although that item has no durability. */
    private boolean mcc$stackDurability() {
        return item != null && org.kylebeep.legacyconnector.v1_12_2.bridge.ItemBridge1122.stackDurability(item);
    }

    public void mcc$setRawDamage(int damage) {
        if (item != null && item.mcc$stackView != null && getTagCompound() != null
                && item.mcc$stackView.setDamage(stackTagCompound.mcc$modern(), Math.max(0, damage))) {
            mcc$changed();
            return;
        }
        this.itemDamage = damage;
        mcc$changed();
        var b = mcc$backing;
        if (b != null && (mcc$worn(b) || mcc$stackDurability())) b.setDamageValue(Math.max(0, damage));
        else if (b != null && !b.isEmpty() && item != null) org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.followSubtype(this, b, damage);
    }

    public int getMaxStackSize() {
        return item == null ? 64 : item.getItemStackLimit(this);
    }

    public int getMaxDamage() {
        return item == null ? 0 : item.getMaxDamage(this);
    }

    public boolean isItemStackDamageable() {
        if (item == null || item.getMaxDamage(this) <= 0) return false;
        NBTTagCompound tag = getTagCompound();
        return tag == null || !tag.getBoolean("Unbreakable");
    }

    public boolean isStackable() {
        return getMaxStackSize() > 1 && (!isItemStackDamageable() || !isItemDamaged());
    }

    public boolean isItemDamaged() {
        return isItemStackDamageable() && item.isDamaged(this); // Forge asks the item (default: its damage is above 0)
    }

    public boolean hasTagCompound() {
        mcc$refreshTag();
        return stackTagCompound != null;
    }

    public NBTTagCompound getTagCompound() {
        mcc$refreshTag();
        return stackTagCompound;
    }

    public void setTagCompound(NBTTagCompound tag) {
        this.stackTagCompound = tag;
        mcc$changed();
        if (mcc$backing != null) mcc$commit();
    }

    public void setTagInfo(String key, legacyconnector.v1_12_2.net.minecraft.nbt.NBTBase value) {
        mcc$refreshTag();
        if (stackTagCompound == null) stackTagCompound = new NBTTagCompound();
        stackTagCompound.setTag(key, value);
        mcc$changed();
        if (mcc$backing != null) mcc$commit();
    }

    public NBTTagCompound getSubCompound(String key) {
        mcc$refreshTag();
        return stackTagCompound != null && stackTagCompound.hasKey(key, 10) ? stackTagCompound.getCompoundTag(key) : null;
    }

    public void removeSubCompound(String key) {
        mcc$refreshTag();
        if (stackTagCompound != null && stackTagCompound.hasKey(key, 10)) stackTagCompound.removeTag(key);
        if (mcc$backing != null) mcc$commit();
    }

    public boolean hasDisplayName() {
        NBTTagCompound display = getSubCompound("display");
        return display != null && display.hasKey("Name", 8) || mcc$modernName() != null;
    }

    /**
     * A name given by modern code (anvil, rename command) lives in the custom name component, not in the legacy {@code display} tag; 1.12 code
     * that checks a stack's display name (a ritual wanting a sword renamed) reads it from here (#695). Null when the stack has none.
     */
    public String mcc$modernName() {
        // Forge 1.20.1: the name is in display.Name in both, but as JSON text when modern code wrote it
        NBTTagCompound display = getSubCompound("display");
        String text = display != null && display.hasKey("Name", 8) ? display.getString("Name") : "";
        if (!text.startsWith("{") && !text.startsWith("\"")) return null;
        try {
            var name = net.minecraft.network.chat.Component.Serializer.fromJson(text);
            return name == null ? null : name.getString();
        } catch (com.google.gson.JsonParseException e) {
            return null; // a legacy name that only looks like JSON
        }
    }

    public ItemStack setStackDisplayName(String name) {
        getOrCreateSubCompound("display").setString("Name", name);
        if (mcc$backing != null) mcc$commit();
        return this;
    }

    public void clearCustomName() {
        NBTTagCompound display = getSubCompound("display");
        if (display != null) {
            display.removeTag("Name");
            if (display.isEmpty()) removeSubCompound("display");
        }
        if (mcc$backing != null) mcc$commit();
    }

    public int getRepairCost() {
        NBTTagCompound tag = getTagCompound();
        return tag != null && tag.hasKey("RepairCost", 3) ? tag.getInteger("RepairCost") : 0;
    }

    public void setRepairCost(int cost) {
        mcc$refreshTag();
        if (stackTagCompound == null) stackTagCompound = new NBTTagCompound();
        stackTagCompound.setInteger("RepairCost", cost);
        if (mcc$backing != null) mcc$commit();
    }

    public EnumRarity getRarity() {
        return getItem().getRarity(this);
    }

    public boolean hasEffect() {
        return getItem().hasEffect(this);
    }

    public boolean isItemEnchantable() {
        return getItem().isEnchantable(this) && !isItemEnchanted();
    }

    public int getMaxItemUseDuration() {
        return getItem().getMaxItemUseDuration(this);
    }

    public EnumAction getItemUseAction() {
        return getItem().getItemUseAction(this);
    }

    public float getDestroySpeed(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state) {
        return getItem().getDestroySpeed(this, state);
    }

    public boolean canHarvestBlock(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state) {
        return getItem().canHarvestBlock(state, this);
    }

    public legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult onItemUse(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player,
            legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos,
            legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing side, float hitX, float hitY,
            float hitZ) {
        return getItem().onItemUse(player, world, pos, hand, side, hitX, hitY, hitZ);
    }

    public legacyconnector.v1_12_2.net.minecraft.util.ActionResult<ItemStack> useItemRightClick(legacyconnector.v1_12_2.net.minecraft.world.World world,
            legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand) {
        return getItem().onItemRightClick(world, player, hand);
    }

    /** The player let go of the use key (bow release): the item's own handler runs. */
    public void onPlayerStoppedUsing(legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase entity,
            int timeLeft) {
        getItem().onPlayerStoppedUsing(this, world, entity, timeLeft);
    }

    public ItemStack onItemUseFinish(legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase entity) {
        return getItem().onItemUseFinish(this, world, entity);
    }

    public void onBlockDestroyed(legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state,
            legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player) {
        getItem().onBlockDestroyed(this, world, state, pos, player);
    }

    public void hitEntity(legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase target, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player) {
        getItem().hitEntity(this, target, player);
    }

    public boolean interactWithEntity(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player,
            legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase target, legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand) {
        return getItem().itemInteractionForEntity(this, player, target, hand);
    }

    public void onCrafting(legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, int amount) {
        getItem().onCreated(this, world, player);
    }

    public void updateAnimation(legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.entity.Entity entity, int slot,
            boolean selected) {
        getItem().onUpdate(this, world, entity, slot, selected);
    }

    public com.google.common.collect.Multimap<String, legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.AttributeModifier> getAttributeModifiers(
            legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot slot) {
        mcc$refreshTag();
        com.google.common.collect.Multimap<String, legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.AttributeModifier> map;
        if (stackTagCompound != null && stackTagCompound.hasKey("AttributeModifiers", 9)) {
            // modifiers written to the stack replace the item's own (1.12)
            map = com.google.common.collect.HashMultimap.create();
            var list = stackTagCompound.getTagList("AttributeModifiers", 10);
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound e = list.getCompoundTagAt(i);
                if (e.hasKey("Slot", 8) && !e.getString("Slot").equals(slot.getName())) continue;
                java.util.UUID id = e.getUniqueId("UUID");
                if (id == null || id.getLeastSignificantBits() == 0L || id.getMostSignificantBits() == 0L) continue;
                map.put(e.getString("AttributeName"), new legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.AttributeModifier(id,
                        e.getString("Name"), e.getDouble("Amount"), e.getInteger("Operation")));
            }
        } else {
            map = getItem().getAttributeModifiers(slot, this);
        }
        // Legacy return injectors capture this result local on both paths.
        return map;
    }

    /** Writes an attribute modifier on the stack (its {@code AttributeModifiers} list), for one equipment slot or any when null. */
    public void addAttributeModifier(String attributeName, legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.AttributeModifier modifier,
            legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot equipmentSlot) {
        mcc$refreshTag();
        if (stackTagCompound == null) stackTagCompound = new NBTTagCompound();
        if (!stackTagCompound.hasKey("AttributeModifiers", 9)) stackTagCompound.setTag("AttributeModifiers", new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList());
        legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList list = stackTagCompound.getTagList("AttributeModifiers", 10);
        NBTTagCompound e = new NBTTagCompound();
        e.setString("Name", modifier.getName());
        e.setDouble("Amount", modifier.getAmount());
        e.setInteger("Operation", modifier.getOperation());
        e.setUniqueId("UUID", modifier.getID());
        e.setString("AttributeName", attributeName);
        if (equipmentSlot != null) e.setString("Slot", equipmentSlot.getName());
        list.appendTag(e);
    }

    public boolean isItemEqualIgnoreDurability(ItemStack other) {
        return !isItemStackDamageable() ? isItemEqual(other) : !other.isEmpty() && item == other.item;
    }

    public static boolean areItemsEqualIgnoreDurability(ItemStack a, ItemStack b) {
        if (a == b) return true;
        return !a.isEmpty() && !b.isEmpty() && a.isItemEqualIgnoreDurability(b);
    }

    /** 1.8, client only: the same count, item, damage and tag. */
    public boolean getIsItemStackEqual(ItemStack other) {
        return other != null && !other.isEmpty() && getCount() == other.getCount() && getItem() == other.getItem()
                && getItemDamage() == other.getItemDamage() && areItemStackTagsEqual(this, other);
    }

    /** Forge: the tags each stack's item sends to clients. */
    public static boolean areItemStackShareTagsEqual(ItemStack a, ItemStack b) {
        NBTTagCompound mine = a.getItem().getNBTShareTag(a), other = b.getItem().getNBTShareTag(b);
        return mine == null ? other == null : other != null && mine.equals(other);
    }

    /** Forge: equal as the client sees them (the share tag instead of the full tag). */
    public static boolean areItemStacksEqualUsingNBTShareTag(ItemStack a, ItemStack b) {
        if (a.isEmpty() && b.isEmpty()) return true;
        return !a.isEmpty() && !b.isEmpty() && a.getCount() == b.getCount() && a.getItem() == b.getItem() && a.getItemDamage() == b.getItemDamage()
                && mcc$sameVariant(a, b) && areItemStackShareTagsEqual(a, b);
    }

    /**
     * Whether the capability data of two stacks match (Forge): equal when both stacks' serializable capabilities save the same data, or
     * neither has any.
     */
    public boolean areCapsCompatible(ItemStack other) {
        var mine = mcc$capabilities() instanceof legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.CapabilityDispatcher d ? d : null;
        var theirs = other != null && other.mcc$capabilities() instanceof legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.CapabilityDispatcher d
                ? d : null;
        if (mine == null) return theirs == null || theirs.areCompatible(null);
        return mine.areCompatible(theirs);
    }

    /** The modern player behind a legacy entity, when it is one in creative mode. */
    private static boolean mcc$creative(legacyconnector.v1_12_2.net.minecraft.entity.Entity entity) {
        return entity != null && entity.mcc$entity instanceof net.minecraft.world.entity.player.Player p && p.getAbilities().instabuild;
    }

    /**
     * Damages the stack as 1.12 did: unbreaking may save the damage and a stack that breaks shrinks by one. A held view is damaged
     * through the modern stack (break animation, stats); creative players' stacks are not damaged.
     */
    public void damageItem(int amount, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase entity) {
        if (mcc$creative(entity) || !isItemStackDamageable()) return;
        var b = mcc$backing;
        if (b != null && entity != null && entity.mcc$entity instanceof net.minecraft.world.entity.LivingEntity l
                && l.level() instanceof net.minecraft.server.level.ServerLevel) {
            net.minecraft.world.entity.EquipmentSlot slot = l.getMainHandItem() == b ? net.minecraft.world.entity.EquipmentSlot.MAINHAND
                    : l.getOffhandItem() == b ? net.minecraft.world.entity.EquipmentSlot.OFFHAND : null;
            if (slot != null) {
                b.hurtAndBreak(mcc$cappedDamage(amount), l, mcc$e -> mcc$e.broadcastBreakEvent(slot));
                return;
            }
        }
        if (attemptDamageItem(amount, new java.util.Random(), null)) {
            shrink(1);
            setItemDamage(0);
        }
    }

    /** Adds damage after unbreaking's chance to save each point; true when the stack broke. */
    public boolean attemptDamageItem(int amount, java.util.Random random, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP player) {
        if (!isItemStackDamageable()) return false;
        if (amount > 0) {
            int unbreaking = legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(
                    legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment.getEnchantmentByLocation("unbreaking"), this);
            // never more points than can still matter: a huge hit (an instant-kill source through ISpecialArmor) looped billions of times
            amount = (int) Math.min(amount, ((long) getMaxDamage() - getItemDamage() + 1) * (unbreaking + 1));
            int saved = 0;
            for (int i = 0; unbreaking > 0 && i < amount; i++) {
                if (random.nextInt(unbreaking + 1) > 0) saved++;
            }
            amount -= saved;
            if (amount <= 0) return false;
        }
        setItemDamage((int) Math.min((long) getItemDamage() + amount, (long) getMaxDamage() + 1));
        return getItemDamage() > getMaxDamage();
    }

    /** A damage amount cut to what can still matter for this stack (modern per-point loops stay short). */
    private int mcc$cappedDamage(int amount) {
        return (int) Math.max(0, Math.min(amount, ((long) getMaxDamage() - getItemDamage() + 1) * 4));
    }

    public boolean hasCapability(legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.Capability<?> capability,
            legacyconnector.v1_12_2.net.minecraft.util.EnumFacing facing) {
        var caps = mcc$capabilities();
        return caps != null && caps.hasCapability(capability, facing);
    }

    public <T> T getCapability(legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.Capability<T> capability,
            legacyconnector.v1_12_2.net.minecraft.util.EnumFacing facing) {
        var caps = mcc$capabilities();
        return caps == null ? null : caps.getCapability(capability, facing);
    }

    /** {@link #mcc$caps} of stacks that cannot carry them (no mixin runs in a unit test). */
    private static final java.util.Map<net.minecraft.world.item.ItemStack, Object[]> CAPS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * A modern stack's item, capability provider and the legacy stack it was made for, or null: every legacy object made for the same modern stack
     * answers with the same instances (Forge: one ItemStack object). They live in the modern stack and go with it.
     */
    private static Object[] mcc$caps(net.minecraft.world.item.ItemStack modern) {
        return (Object) modern instanceof org.kylebeep.legacyconnector.core.LegacyViewHolder h ? h.legacyconnector$legacyCaps() : CAPS.get(modern);
    }

    private static void mcc$caps(net.minecraft.world.item.ItemStack modern, Object[] caps) {
        if (modern.isEmpty()) return; // the shared empty stack is nobody's
        if ((Object) modern instanceof org.kylebeep.legacyconnector.core.LegacyViewHolder h) h.legacyconnector$legacyCaps(caps);
        else CAPS.put(modern, caps);
    }

    /** The modern stack this legacy one stands for (weak: a throw-away legacy stack must not keep it alive); capabilities are keyed on it. */
    private java.lang.ref.WeakReference<net.minecraft.world.item.ItemStack> mcc$capKey;
    /** Capability data handed over by {@link #copy()} (Forge: copy = serialise + deserialise the capabilities). */
    private NBTTagCompound mcc$capNbt;
    /** What {@link #mcc$caps} said of {@link #mcc$capKey}'s stack when this one was made from it: still true when that stack is gone. */
    private Object[] mcc$capKnown;

    static {
        org.kylebeep.legacyconnector.core.LegacyStackData.keeper(new org.kylebeep.legacyconnector.core.LegacyStackData.Keeper() {
            @Override
            public void keep(net.minecraft.world.item.ItemStack stack) {
                mcc$keepCaps(stack);
            }

            @Override
            public void beforeComparing(net.minecraft.world.item.ItemStack a, net.minecraft.world.item.ItemStack b) {
                if (a == b || a.isEmpty() || b.isEmpty() || a.getItem() != b.getItem()) return;
                mcc$keepCaps(a);
                mcc$keepCaps(b);
                if (a.isComponentsPatchEmpty() && b.isComponentsPatchEmpty()) return;
                var type = org.kylebeep.legacyconnector.core.LegacyStackData.capsType();
                if (type == null) return;
                boolean has = a.has(type);
                if (has == b.has(type)) return;
                // Forge made the providers with the stack: one nobody asked for holds what a new one holds
                var other = has ? b : a;
                var view = org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.fromModern(other);
                if (!view.mcc$mayKeepCaps()) return;
                view.mcc$capabilities();
                mcc$keepCaps(other);
            }
        });
    }

    /** Brings the component of a modern stack up to date with its live provider. One nobody asked for its capabilities has nothing newer. */
    private static void mcc$keepCaps(net.minecraft.world.item.ItemStack modern) {
        Object[] known = modern.isEmpty() ? null : mcc$caps(modern);
        if (known == null) return;
        var type = org.kylebeep.legacyconnector.core.LegacyStackData.capsType();
        if (type == null) return;
        try {
            var data = mcc$write(known[1]);
            if (data == null) {
                if (modern.has(type)) modern.remove(type);
            } else if (!data.mcc$modern().equals(modern.get(type))) {
                modern.set(type, data.mcc$modern().copy());
            }
        } catch (RuntimeException | LinkageError e) {
            mcc$capsFailed(modern.getItem(), e); // what was saved before stays
        }
    }

    /** What a provider saves (Forge's {@code ForgeCaps}), null when nothing. */
    private static NBTTagCompound mcc$write(Object provider) {
        if (!(provider instanceof legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.CapabilityDispatcher d) || !d.mcc$saves()) return null;
        NBTTagCompound data = d.serializeNBT();
        return data == null || data.getKeySet().isEmpty() ? null : data;
    }

    private static int mcc$capFailures;

    private static void mcc$capsFailed(Object item, Throwable e) {
        if (mcc$capFailures++ < 5) org.slf4j.LoggerFactory.getLogger("LegacyConnector/Stacks").warn("The capability data of a stack of {} could not be handled", item, e);
    }

    /** {@link Item#mcc$capKinds}: this many failures and more in a row count as {@link #CAPS_NONE}. */
    private static final int CAPS_FAILED = 3, CAPS_NONE = 100, CAPS_SAVED = 101;

    private int mcc$capKind() {
        return item.getHasSubtypes() ? itemDamage : 0;
    }

    /** Remembers whether stacks like this one have something to save, so the others are not all asked. */
    private void mcc$learnCaps(boolean saves) {
        if (saves) item.mcc$capKinds.put(mcc$capKind(), CAPS_SAVED);
        else item.mcc$capKinds.merge(mcc$capKind(), CAPS_NONE, (was, now) -> was == CAPS_SAVED ? was : now);
    }

    /** Whether the capabilities of this stack can hold data that is saved, compared and copied. */
    private boolean mcc$mayKeepCaps() {
        if (item == null) return false;
        if (mcc$capabilitiesMade && mcc$capabilities != null)
            return mcc$capabilities instanceof legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.CapabilityDispatcher d && d.mcc$saves();
        int kind = item.mcc$capKinds.getOrDefault(mcc$capKind(), 0);
        return kind == CAPS_SAVED || kind < CAPS_FAILED || mcc$storedCaps() != null;
    }

    /** The modern stack this one stands for, or null. */
    private net.minecraft.world.item.ItemStack mcc$capStack() {
        if (mcc$backing != null && !mcc$backing.isEmpty()) return mcc$backing;
        var key = mcc$capKey == null ? null : mcc$capKey.get();
        return key == null || key.isEmpty() ? null : key;
    }

    /** The data a new provider of this stack starts with: the modern stack's, else what the stack was made with. Not to be changed. */
    private NBTTagCompound mcc$storedCaps() {
        var type = org.kylebeep.legacyconnector.core.LegacyStackData.capsType();
        var key = type == null ? null : mcc$capStack();
        var data = key == null ? null : key.get(type);
        if (data != null) return new NBTTagCompound(data);
        return mcc$capNbt == null || mcc$capNbt.getKeySet().isEmpty() ? null : mcc$capNbt;
    }

    /** Forgets the providers and their data: the stack starts again with {@code data} (its own from here on, or null). */
    private void mcc$resetCaps(NBTTagCompound data) {
        mcc$capabilitiesMade = false;
        mcc$capabilities = null;
        mcc$capMaker = null;
        mcc$capKnown = null;
        mcc$capNbt = data;
        if (mcc$backing == null) {
            mcc$capKey = null;
            return;
        }
        if (mcc$backing.isEmpty()) return;
        mcc$caps(mcc$backing, null);
        var type = org.kylebeep.legacyconnector.core.LegacyStackData.capsType();
        if (type == null) return;
        if (data == null || data.getKeySet().isEmpty()) mcc$backing.remove(type);
        else mcc$backing.set(type, data.mcc$modern().copy());
    }

    /** Makes the capabilities this stack already made the ones every legacy view of {@code modern} answers with (Forge: one ItemStack object). */
    public void mcc$shareCaps(net.minecraft.world.item.ItemStack modern) {
        if (mcc$capabilitiesMade && mcc$capabilities != null && modern != null && !modern.isEmpty()) {
            Object[] known = mcc$caps(modern);
            if (known == null || known[0] != item) mcc$caps(modern, new Object[] {item, mcc$capabilities, mcc$capMaker});
        }
    }

    /** The capability providers of a modern stack that is replaced by another one standing for the same legacy stack. */
    public static void mcc$moveCaps(net.minecraft.world.item.ItemStack from, net.minecraft.world.item.ItemStack to) {
        if (from == to || from == null || to == null || to.isEmpty()) return;
        Object[] known = mcc$caps(from);
        if (known != null) mcc$caps(to, known);
    }

    public void mcc$capKey(net.minecraft.world.item.ItemStack modern) {
        boolean none = modern == null || modern.isEmpty();
        this.mcc$capKey = none ? null : new java.lang.ref.WeakReference<>(modern);
        this.mcc$capKnown = none ? null : mcc$caps(modern);
        var type = none ? null : org.kylebeep.legacyconnector.core.LegacyStackData.capsType();
        var data = type == null ? null : modern.get(type);
        if (data != null) this.mcc$capNbt = new NBTTagCompound(data); // the component's own, only read
    }

    /** The legacy stack {@link #mcc$capabilities} was made for, when that is another one. */
    private java.lang.ref.WeakReference<ItemStack> mcc$capMaker;

    /**
     * Many providers keep their state (energy, a tank) in the tag of the stack they were made for. That stack may have been a throw-away copy, or the view of a modern
     * stack that was replaced since: it stands for {@code key} from now on, so what the provider reads and writes is the stack in the game. Two copies stay copies.
     */
    private void mcc$follow(net.minecraft.world.item.ItemStack key) {
        ItemStack maker = mcc$capMaker == null ? null : mcc$capMaker.get();
        if (maker == null || maker == this || key == null || key.isEmpty() || maker.item != item) return;
        if (mcc$backing == key) mcc$commit(); // what this view changed is what the provider reads
        if (maker.mcc$backing == key) return;
        if (maker.mcc$backing != null || mcc$backing != null) maker.mcc$rebind(key);
    }

    /** Makes this stack, whatever it says, the live view of a modern stack. What it still had to write goes to the stack it was the view of. */
    public void mcc$rebind(net.minecraft.world.item.ItemStack modern) {
        if (mcc$backing != modern) mcc$commit();
        mcc$bind(modern);
        mcc$seenData = this; // nothing the stack holds: it is read again before the next use
        mcc$seenPatch = null;
    }

    /** The provider {@code Item.initCapabilities} and {@code AttachCapabilitiesEvent<ItemStack>} attach to the stack, made once per stack as Forge did. */
    @SuppressWarnings("unchecked")
    private legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.ICapabilityProvider mcc$capabilities() {
        if (mcc$capabilitiesMade && mcc$capabilities != null && mcc$backing != null) mcc$follow(mcc$backing);
        if (!mcc$capabilitiesMade && !isEmpty()) {
            mcc$capabilitiesMade = true;
            net.minecraft.world.item.ItemStack key = mcc$backing != null && !mcc$backing.isEmpty() ? mcc$backing : mcc$capKey == null ? null : mcc$capKey.get();
            if (key != null) {
                Object[] known = mcc$caps(key);
                if (known != null) {
                    mcc$capKnown = known;
                    if (known[0] == item) {
                        mcc$capabilities = (legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.ICapabilityProvider) known[1];
                        mcc$capMaker = (java.lang.ref.WeakReference<ItemStack>) known[2];
                        mcc$follow(key);
                    }
                    return mcc$capabilities;
                }
            }
            if (key == null && mcc$capKnown != null && mcc$capKnown[0] == item) {
                mcc$capMaker = (java.lang.ref.WeakReference<ItemStack>) mcc$capKnown[2];
                return mcc$capabilities = (legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.ICapabilityProvider) mcc$capKnown[1];
            }
            try {
                NBTTagCompound tag = getTagCompound();
                NBTTagCompound stored = mcc$storedCaps();
                NBTTagCompound capNbt = stored != null ? (NBTTagCompound) stored.copy() : tag != null && tag.hasKey("ForgeCaps", 10) ? tag.getCompoundTag("ForgeCaps") : null;
                var provider = item.initCapabilities(this, capNbt);
                // vanilla's buckets and the generated buckets had Forge's FluidBucketWrapper
                if (provider == null) provider = legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidUtil.bucketCapabilities(this);
                var bus = legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge.EVENT_BUS;
                java.util.Map<legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation, legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.ICapabilityProvider> attached = java.util.Map.of();
                if (bus.mcc$hasListeners(legacyconnector.v1_12_2.net.minecraftforge.event.AttachCapabilitiesEvent.Item.class)) {
                    var event = new legacyconnector.v1_12_2.net.minecraftforge.event.AttachCapabilitiesEvent.Item(getItem(), this);
                    bus.post(event);
                    attached = event.getCapabilities();
                }
                if (!attached.isEmpty() || provider instanceof legacyconnector.v1_12_2.net.minecraftforge.common.util.INBTSerializable<?>) {
                    var d = new legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.CapabilityDispatcher(attached, provider);
                    if (capNbt != null) {
                        Throwable failed = d.mcc$load(capNbt);
                        if (failed != null) mcc$capsFailed(item.getRegistryName(), failed);
                    }
                    provider = d;
                }
                mcc$capabilities = provider;
                mcc$learnCaps(provider instanceof legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.CapabilityDispatcher d && d.mcc$saves());
                if (provider != null) {
                    mcc$capMaker = new java.lang.ref.WeakReference<>(this);
                    if (key != null) mcc$caps(key, new Object[] {item, provider, mcc$capMaker});
                }
            } catch (RuntimeException | LinkageError e) {
                mcc$capabilities = null;
                item.mcc$capKinds.merge(mcc$capKind(), 1, (was, one) -> was >= CAPS_NONE ? was : was + one);
                mcc$capsFailed(item.getRegistryName(), e);
            }
        }
        return mcc$capabilities;
    }

    /**
     * The capability data of this stack as Forge saved it ({@code ForgeCaps}), null when there is none: what its providers hold, or, while nobody asked for
     * them, the data the stack came with. Forge also wrote what new providers hold; without that they start the same way.
     */
    public NBTTagCompound mcc$capsToNbt() {
        if (item == null) return null;
        Object p = mcc$capabilitiesMade ? mcc$capabilities : null;
        if (p == null) {
            var key = mcc$capStack();
            Object[] known = key == null ? mcc$capKnown : mcc$caps(key);
            if (known != null && known[0] == item) p = known[1];
        }
        if (p != null) {
            try {
                NBTTagCompound c = mcc$write(p);
                return c == null ? null : (NBTTagCompound) c.copy();
            } catch (RuntimeException | LinkageError e) {
                mcc$capsFailed(item.getRegistryName(), e);
            }
        }
        NBTTagCompound stored = mcc$storedCaps();
        return stored == null ? null : (NBTTagCompound) stored.copy();
    }

    /** The display name as a translation key (display.LocName), translated where it is shown. */
    public ItemStack setTranslatableName(String key) {
        getOrCreateSubCompound("display").setString("LocName", key);
        return this;
    }

    /** The {@code ench} list: compounds of a numeric enchantment id and a level. */
    public legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList getEnchantmentTagList() {
        mcc$refreshTag();
        return stackTagCompound != null ? stackTagCompound.getTagList("ench", 10) : new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList();
    }

    public void addEnchantment(legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment enchantment, int level) {
        if (stackTagCompound == null) stackTagCompound = new NBTTagCompound();
        if (!stackTagCompound.hasKey("ench", 9)) stackTagCompound.setTag("ench", new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList());
        legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList list = stackTagCompound.getTagList("ench", 10);
        NBTTagCompound e = new NBTTagCompound();
        e.setShort("id", (short) legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment.getEnchantmentID(enchantment));
        e.setShort("lvl", (short) (byte) level);
        list.appendTag(e);
    }

    public NBTTagCompound getOrCreateSubCompound(String key) {
        mcc$refreshTag();
        if (stackTagCompound == null) stackTagCompound = new NBTTagCompound();
        if (!stackTagCompound.hasKey(key, 10)) stackTagCompound.setTag(key, new NBTTagCompound());
        return stackTagCompound.getCompoundTag(key);
    }

    /** Bounded snapshot for read-only diagnostics. Returns null when an exact lightweight copy cannot be made. */
    public ItemStack mcc$diagnosticCopy(int maxTagBytes) {
        if (isEmpty() || mcc$backing != null || mcc$capNbt != null || mcc$capKey != null || mcc$capabilitiesMade) return null;
        NBTTagCompound tag = getTagCompound();
        if (tag != null && tag.mcc$modern().sizeInBytes() > maxTagBytes) return null;
        ItemStack snapshot = new ItemStack(item, stackSize, mcc$rawDamage());
        if (tag != null) snapshot.setTagCompound(tag.copy());
        return snapshot;
    }

    public ItemStack copy() {
        if (isEmpty()) return EMPTY;
        mcc$refreshTag();
        // Copy the stored metadata, not the item's potentially computed damage. Item.getDamage
        // may itself copy the stack (for example to inspect a fluid capability).
        ItemStack copy = new ItemStack(item, stackSize, mcc$rawDamage());
        if (stackTagCompound != null) copy.stackTagCompound = (NBTTagCompound) stackTagCompound.copy();
        copy.mcc$capNbt = mcc$capsToNbt();
        copy.mcc$deepslate = mcc$deepslate;
        copy.mcc$shownAsOre = mcc$shownAsOre;
        return copy;
    }

    public ItemStack splitStack(int amount) {
        int n = Math.min(amount, stackSize);
        ItemStack out = copy();
        out.setCount(n);
        shrink(n);
        return out;
    }

    public boolean isItemEqual(ItemStack other) {
        return !other.isEmpty() && item == other.item && itemDamage == other.itemDamage;
    }

    public static boolean areItemsEqual(ItemStack a, ItemStack b) {
        return a.isEmpty() ? b.isEmpty() : !b.isEmpty() && a.isItemEqual(b);
    }

    public static boolean areItemStackTagsEqual(ItemStack a, ItemStack b) {
        if (a.isEmpty() && b.isEmpty()) return true;
        if (a.isEmpty() || b.isEmpty()) return false;
        if (!mcc$sameVariant(a, b)) return false;
        if (!(a.stackTagCompound == null ? b.stackTagCompound == null : a.stackTagCompound.equals(b.stackTagCompound))) return false;
        return mcc$sameCaps(a, b);
    }

    /**
     * {@link #areCapsCompatible} without making the providers of stacks known to have nothing to save. 1.8.9 did not compare the capabilities and merged two
     * bags into one: its mods get the later rule, which loses nothing.
     */
    public static boolean mcc$sameCaps(ItemStack a, ItemStack b) {
        return !a.mcc$mayKeepCaps() && !b.mcc$mayKeepCaps() || a.areCapsCompatible(b);
    }

    /**
     * Whether two stacks of the same item and metadata are one modern item: a deepslate ore reads as the ore's own item to legacy code
     * (recipes accept it), but it must not stack onto the stone one. Asked wherever stacks are compared for merging, with the tags.
     */
    public static boolean mcc$sameVariant(ItemStack a, ItemStack b) {
        return a.mcc$deepslate == b.mcc$deepslate || a.item != b.item || a.itemDamage != b.itemDamage
                || org.kylebeep.legacyconnector.core.flatten.RecipeCallers.matching();
    }

    public static boolean areItemStacksEqual(ItemStack a, ItemStack b) {
        if (a.isEmpty() && b.isEmpty()) return true;
        return !a.isEmpty() && !b.isEmpty() && a.stackSize == b.stackSize && a.item == b.item && a.itemDamage == b.itemDamage && areItemStackTagsEqual(a, b);
    }

    public String getUnlocalizedName() {
        return item == null ? "" : item.getUnlocalizedName(this);
    }

    public String getTranslationKey() {
        return item == null ? "" : item.getTranslationKey(this);
    }

    public boolean getHasSubtypes() {
        return getItem().getHasSubtypes();
    }

    /** Whether the stack carries a non-empty {@code ench} list. */
    public boolean isItemEnchanted() {
        return stackTagCompound != null && stackTagCompound.hasKey("ench", 9) && stackTagCompound.getTagList("ench", 10).tagCount() > 0;
    }

    public String getDisplayName() {
        String renamed = mcc$modernName();
        if (renamed != null) return renamed;
        NBTTagCompound display = getSubCompound("display");
        if (display != null && display.hasKey("Name", 8)) return display.getString("Name");
        if (item == null) return "";
        String n = item.getItemStackDisplayName(this);
        return n != null ? n : getUnlocalizedName();
    }

    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        var name = item == null ? null : item.getRegistryName();
        tag.setString("id", name == null ? "minecraft:air" : name.toString());
        org.kylebeep.legacyconnector.v1_12_2.bridge.SavedItems1122.write(tag, item);
        tag.setByte("Count", (byte) stackSize);
        tag.setShort("Damage", (short) itemDamage);
        if (stackTagCompound != null) tag.setTag("tag", stackTagCompound);
        NBTTagCompound caps = mcc$capsToNbt();
        if (caps != null) tag.setTag("ForgeCaps", caps);
        if (mcc$deepslate) tag.setBoolean("mcc$deepslate", true);
        return tag;
    }

    @Override
    public String toString() {
        return stackSize + "x" + (item == null ? "air" : item.getUnlocalizedName()) + "@" + itemDamage;
    }

    @Override
    public NBTTagCompound serializeNBT() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public void deserializeNBT(NBTTagCompound tag) {
        ItemStack parsed = new ItemStack(tag);
        this.item = parsed.item;
        this.stackSize = parsed.stackSize;
        this.itemDamage = parsed.itemDamage;
        this.stackTagCompound = parsed.stackTagCompound;
        this.mcc$deepslate = parsed.mcc$deepslate;
        this.mcc$capNbt = parsed.mcc$capNbt; // for providers not made yet, as in Forge
    }

    /**
     * Up to 1.10.2 (1.11 made it the constructor): reads the item, count, damage and tag into this stack. Data without a tag leaves the tag the stack has;
     * an unknown item leaves the stack without one, with the count and damage of the data. The item may change the tag it was given.
     */
    public void readFromNBT(NBTTagCompound nbt) {
        mcc$readFromNBT(nbt, Item.getByNameOrId(nbt.getString("id")));
    }

    /** {@link #readFromNBT} with the item already looked up (1.8 also knew numeric ids). */
    public void mcc$readFromNBT(NBTTagCompound nbt, Item byName) {
        Item found = org.kylebeep.legacyconnector.v1_12_2.bridge.SavedItems1122.read(nbt, byName);
        setItem(found);
        setCount(nbt.getByte("Count"));
        int damage = Math.max(0, nbt.getShort("Damage"));
        // an item that keeps its damage in the tag: not into the tag that is replaced below
        if (found != null && found.mcc$stackView != null) this.itemDamage = damage;
        else mcc$setRawDamage(damage);
        // what writeToNBT and the constructor of this class keep beside them
        mcc$resetCaps(nbt.hasKey("ForgeCaps", 10) ? nbt.getCompoundTag("ForgeCaps") : null);
        this.mcc$deepslate = nbt.getBoolean("mcc$deepslate");
        if (nbt.hasKey("tag", 10)) {
            NBTTagCompound tag = nbt.getCompoundTag("tag");
            setTagCompound(tag);
            if (found != null) {
                found.updateItemStackNBT(tag); // the answer was dropped
                if (mcc$backing != null) mcc$commit();
            }
        }
    }

    // ------------------------------------------------------------------ more 1.12.2 / Forge stack API

    /** Forge: a stack whose capabilities start with this data ({@code ForgeCaps}). */
    public ItemStack(Item item, int amount, int meta, NBTTagCompound capNBT) {
        this(item, amount, meta);
        this.mcc$capNbt = capNBT;
    }

    private int mcc$animationsToGo;

    public int getAnimationsToGo() {
        return mcc$animationsToGo;
    }

    public void setAnimationsToGo(int animations) {
        this.mcc$animationsToGo = animations;
    }

    /** The name as a chat component: "[name]", italic when renamed. */
    public legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent getTextComponent() {
        var name = new legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString(getDisplayName());
        if (hasDisplayName()) name.getStyle().setItalic(true);
        return new legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString("[").appendSibling(name).appendText("]");
    }

    /** The item frame showing this stack (set by legacy frames; a view of a modern stack asks its modern frame). */
    private legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItemFrame mcc$itemFrame;

    public boolean isOnItemFrame() {
        return getItemFrame() != null;
    }

    public legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItemFrame getItemFrame() {
        if (mcc$itemFrame != null) return mcc$itemFrame;
        var b = mcc$backing;
        if (b != null && b.getFrame() != null
                && org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122.wrap(b.getFrame()) instanceof legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItemFrame f) {
            return f;
        }
        return null;
    }

    public void setItemFrame(legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItemFrame frame) {
        this.mcc$itemFrame = frame;
        var b = mcc$backing;
        if (b != null && (frame == null || frame.mcc$entity instanceof net.minecraft.world.entity.decoration.ItemFrame)) b.setEntityRepresentation(frame == null ? null : frame.mcc$entity);
    }

    /** Adventure mode: whether the stack's {@code CanDestroy} list names the block. */
    public boolean canDestroy(legacyconnector.v1_12_2.net.minecraft.block.Block blockIn) {
        NBTTagCompound tag = getTagCompound();
        if (blockIn == null || tag == null || !tag.hasKey("CanDestroy", 9)) return false;
        var list = tag.getTagList("CanDestroy", 8);
        for (int i = 0; i < list.tagCount(); ++i) {
            if (legacyconnector.v1_12_2.net.minecraft.block.Block.getBlockFromName(list.getStringTagAt(i)) == blockIn) return true;
        }
        return false;
    }

    /** Adventure mode: whether the stack's {@code CanPlaceOn} list names the block. */
    public boolean canPlaceOn(legacyconnector.v1_12_2.net.minecraft.block.Block blockIn) {
        NBTTagCompound tag = getTagCompound();
        if (blockIn == null || tag == null || !tag.hasKey("CanPlaceOn", 9)) return false;
        var list = tag.getTagList("CanPlaceOn", 8);
        for (int i = 0; i < list.tagCount(); ++i) {
            if (legacyconnector.v1_12_2.net.minecraft.block.Block.getBlockFromName(list.getStringTagAt(i)) == blockIn) return true;
        }
        return false;
    }

    /** Forge: whether a sneaking player still activates the clicked block with this stack. */
    public boolean doesSneakBypassUse(legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess world, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos,
            legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player) {
        return isEmpty() || getItem().doesSneakBypassUse(this, world, pos, player);
    }

    public legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult onItemUseFirst(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer playerIn,
            legacyconnector.v1_12_2.net.minecraft.world.World worldIn, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos,
            legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing side, float hitX, float hitY, float hitZ) {
        return getItem().onItemUseFirst(playerIn, worldIn, pos, side, hitX, hitY, hitZ, hand);
    }

    /**
     * The tooltip as 1.12.2 built it: the name (italic when renamed), the item's own lines, the enchantments, and with advanced
     * tooltips the durability and registry name. Server-safe (translations through the shim's I18n).
     */
    public java.util.List<String> getTooltip(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer playerIn,
            legacyconnector.v1_12_2.net.minecraft.client.util.ITooltipFlag advanced) {
        java.util.List<String> list = new java.util.ArrayList<>();
        String s = getDisplayName();
        if (hasDisplayName()) s = "\u00a7o" + s;
        list.add(s + "\u00a7r");
        if (item != null) {
            try {
                item.addInformation(this, playerIn == null ? null : playerIn.getEntityWorld(), list, advanced);
            } catch (RuntimeException | LinkageError e) {
                // a tooltip that needs the client shows without the item's lines
            }
        }
        for (var e : legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentHelper.getEnchantments(this).entrySet()) {
            if (e.getKey() != null) list.add(e.getKey().getTranslatedName(e.getValue()));
        }
        if (advanced != null && advanced.isAdvanced()) {
            if (isItemDamaged()) list.add("Durability: " + (getMaxDamage() - getItemDamage()) + " / " + getMaxDamage());
            var name = getItem().getRegistryName();
            if (name != null) list.add("\u00a78" + name);
        }
        return list;
    }

    /**
     * 1.8: uses the stack on a block. 1.12 items read the stack from the player's hand, so it is put there for the call when it is another one (mods use
     * stacks of their own through a fake player); what the hand holds after the call is what is left of it.
     */
    public boolean onItemUse(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing side, float hitX, float hitY, float hitZ) {
        if (isEmpty() || player == null) return false;
        var hand = legacyconnector.v1_12_2.net.minecraft.util.EnumHand.MAIN_HAND;
        ItemStack held = player.getHeldItem(hand);
        boolean swap = held != this;
        if (swap) player.setHeldItem(hand, this);
        try {
            return onItemUse(player, world, pos, hand, side, hitX, hitY, hitZ) == legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.SUCCESS;
        } finally {
            if (swap) {
                ItemStack left = player.getHeldItem(hand);
                if (left != this) setCount(left.isEmpty() ? 0 : left.getItem() == getItem() ? left.getCount() : getCount());
                player.setHeldItem(hand, held);
            }
        }
    }

    /** 1.8 had one list for every slot: here the one of the slot the item is made for. */
    public com.google.common.collect.Multimap<String, legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.AttributeModifier> getAttributeModifiers() {
        return getAttributeModifiers(legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving.getSlotForItemStack(this));
    }
}
