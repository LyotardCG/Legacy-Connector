package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockItem;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Item;

/** Converts between 1.12.2 stacks (item, count, metadata, tag) and modern ones (flattened item, count, components). */
public final class Stacks1122 {
    private Stacks1122() {}

    /** The modern stack to put into the world: the raw metal for an ore block that only stands for it ({@link ItemStack#mcc$shownAsOre}). */
    public static net.minecraft.world.item.ItemStack dropped(ItemStack stack) {
        var modern = toModern(stack);
        return stack != null && stack.mcc$shownAsOre ? org.kylebeep.legacyconnector.core.OldOreDrops.asNow(modern) : modern;
    }

    public static net.minecraft.world.item.ItemStack toModern(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return net.minecraft.world.item.ItemStack.EMPTY;
        Item item = stack.getItem();
        net.minecraft.world.item.Item modern = ItemBridge1122.modern(item, stack.getMetadata());
        // a mod's own plain item of later vanilla is the vanilla item (LaterVanilla1122)
        net.minecraft.world.item.Item later = LaterVanilla1122.ITEMS.modern(item);
        if (later != null) modern = later;
        // Forge's universal bucket (not a registered item): the modern bucket of the fluid in its tag
        if (modern == null && item instanceof legacyconnector.v1_12_2.net.minecraftforge.fluids.UniversalBucket) return FluidBridge1122.modernUniversalBucket(stack);
        if (modern == null) return net.minecraft.world.item.ItemStack.EMPTY;
        if (stack.mcc$deepslate) {
            var twin = TwinOres1122.deepslateForm(modern);
            if (twin != null) modern = twin;
        }
        // an item that never reached the registry (a dropped duplicate): Forge's ItemStack constructor throws on it, so it has no modern stack
        if (net.minecraftforge.registries.ForgeRegistries.ITEMS.getDelegate(modern).isEmpty()) return net.minecraft.world.item.ItemStack.EMPTY;
        var out = new net.minecraft.world.item.ItemStack(modern, stack.getCount());
        // a subtype item that merely claims isDamageable (CoFH's multi-tier items, for the charge bar) has its metadata in the item, not in a damage the
        // modern item would clamp to its durability (every tier above Hardened became Hardened, #311)
        boolean subtypeItem = item.mcc$vanillaModern == null && item.getHasSubtypes() && ItemBridge1122.hasVariant(item, stack.getMetadata());
        if (item.mcc$stackView != null) {
            if (stack.getTagCompound() != null) item.mcc$stackView.write(stack.getTagCompound().mcc$modern());
        } else if ((item.isDamageable() || item.mcc$vanillaModern != null && modern.canBeDepleted()) && stack.getMetadata() > 0
                && !(subtypeItem && !modern.canBeDepleted())) {
            out.setDamageValue(stack.getMetadata());
        }
        // Forge 1.20.1 port: a 1.20.1 stack keeps one NBT tag laid out much like 1.12's (Potion, CustomPotionColor, CustomPotionEffects,
        // display, pages, StoredEnchantments...), so the legacy tag becomes that tag; NeoForge 1.21.1 needed a data component per key.
        // shortcut: keys whose format changed since 1.12 (display.Name as JSON text, signed book
        // pages) are not converted; upgrade when a tested mod relies on custom names or books.
        NBTTagCompound tag = stack.getTagCompound();
        net.minecraft.nbt.CompoundTag data = tag == null ? new net.minecraft.nbt.CompoundTag() : tag.mcc$modern().copy();
        Enchantments1122.toModern(data);
        // 1.12 kept a filled map's id in its metadata; 1.20.1 in the tag
        if (modern == net.minecraft.world.item.Items.FILLED_MAP) data.putInt("map", stack.getMetadata());
        // an item with subtypes that also uses its damage as a value (Galacticraft's canisters: damage = how empty, 0-1001, with two listed
        // subtypes): the modern variant stands for the listed subtype nearest the base, so the actual value rides along in the stack's data
        if (item.mcc$vanillaModern == null && item.getHasSubtypes() && item.getMaxDamage() > 0 && stack.getMetadata() > 0
                && !ItemBridge1122.hasVariant(item, stack.getMetadata())) {
            data.putInt(DAMAGE_VALUE, stack.getMetadata());
        }
        // the damage is the stack's own (setDamageValue above), not a second copy from the legacy tag
        data.remove("Damage");
        if (!data.isEmpty()) {
            var damage = out.getDamageValue();
            out.setTag(data);
            if (damage > 0) out.setDamageValue(damage);
        }
        // a metadata value no subtype stands for on an item without durability (IC2 Classic's mower: getSubItems lists only the off state, the
        // mod sets damage 1 for on): the value rides along as the legacy meta (in the tag on 1.20.1), 1.12's stack kept any damage
        if (item.mcc$vanillaModern == null && stack.getMetadata() > 0 && stack.getMetadata() < Short.MAX_VALUE && !ItemBridge1122.hasVariant(item, stack.getMetadata())
                && item.getMaxDamage() <= 0 && !item.isDamageable() && !out.isDamageableItem())
            org.kylebeep.legacyconnector.core.data.CompatComponents.set(out, stack.getMetadata());
        if (tag != null && out.getItem() instanceof net.minecraft.world.item.SpawnEggItem) out = spawnEggToModern(tag.mcc$modern(), out);
        if (item.mcc$vanillaModern != null) out = org.kylebeep.legacyconnector.core.crossversion.CrossVersion.withForeignDamage("1.12.2", out, stack.getMetadata());
        tagToModern(tag == null ? new net.minecraft.nbt.CompoundTag() : tag.mcc$modern(), out);
        var capsType = org.kylebeep.legacyconnector.core.LegacyStackData.capsType();
        var caps = capsType == null ? null : stack.mcc$capsToNbt();
        if (caps != null) out.set(capsType, caps.mcc$modern());
        for (Hook hook : HOOKS) out = hook.toModern(stack, out);
        return out;
    }

    /**
     * 1.12's spawn egg was one item whose {@code EntityTag} named the entity (ItemMonsterPlacer.applyEntityIdToItemStack): the modern egg of that
     * entity, or, for an entity without one, the egg with the entity in its EntityTag (which the 1.20.1 egg spawns).
     */
    static net.minecraft.world.item.ItemStack spawnEggToModern(net.minecraft.nbt.CompoundTag data, net.minecraft.world.item.ItemStack out) {
        if (!data.contains("EntityTag", 10)) return out;
        var entityTag = data.getCompound("EntityTag").copy();
        String id = entityTag.getString("id");
        if (id.isEmpty()) return out;
        String modernId = Registries1122.modernEntityId(id);
        var key = net.minecraft.resources.ResourceLocation.tryParse(modernId);
        var type = key == null ? null : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null);
        if (type == null) return out;
        var egg = net.minecraft.world.item.SpawnEggItem.byId(type);
        if (egg != null && egg != out.getItem()) {
            var copy = new net.minecraft.world.item.ItemStack(egg, out.getCount());
            copy.setTag(out.getTag());
            out = copy;
        }
        entityTag.remove("id");
        var tag = out.getOrCreateTag();
        if (egg == null || !entityTag.isEmpty()) {
            entityTag.putString("id", modernId);
            tag.put("EntityTag", entityTag);
        } else {
            tag.remove("EntityTag");
            if (tag.isEmpty()) out.setTag(null);
        }
        return out;
    }

    /** The data key under which a subtype item keeps a damage value no variant stands for. */
    private static final String DAMAGE_VALUE = "mcc$damageValue";

    /** Stack conversion for items of modern mods that stand in for a legacy library (Patchouli's guide book keeps its book as a data component). */
    public interface Hook {
        /** The modern stack for a legacy one; {@code converted} is the default conversion (the hook may return another stack). */
        net.minecraft.world.item.ItemStack toModern(ItemStack legacy, net.minecraft.world.item.ItemStack converted);

        /** Called with the legacy stack made for a modern one. */
        void fromModern(net.minecraft.world.item.ItemStack modern, ItemStack legacy);
    }

    private static final java.util.List<Hook> HOOKS = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static void addHook(Hook hook) {
        HOOKS.add(hook);
    }

    /** A string with section-sign formatting codes as a styled component. */
    public static net.minecraft.network.chat.Component legacyText(String text) {
        if (org.kylebeep.legacyconnector.core.PrivateUseColors.has(text)) return org.kylebeep.legacyconnector.core.PrivateUseColors.decode(text);
        if (text.indexOf('§') < 0) return net.minecraft.network.chat.Component.literal(text);
        var root = net.minecraft.network.chat.Component.empty();
        net.minecraft.network.chat.Style style = net.minecraft.network.chat.Style.EMPTY;
        StringBuilder run = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '§' && i + 1 < text.length()) {
                var f = net.minecraft.ChatFormatting.getByCode(Character.toLowerCase(text.charAt(++i)));
                if (f == null) continue;
                if (run.length() > 0) {
                    root.append(net.minecraft.network.chat.Component.literal(run.toString()).withStyle(style));
                    run.setLength(0);
                }
                style = f == net.minecraft.ChatFormatting.RESET ? net.minecraft.network.chat.Style.EMPTY
                        : f.isColor() ? net.minecraft.network.chat.Style.EMPTY.applyFormat(f) : style.applyFormat(f);
            } else {
                run.append(c);
            }
        }
        if (run.length() > 0) root.append(net.minecraft.network.chat.Component.literal(run.toString()).withStyle(style));
        return root;
    }

    /** Views of stacks that cannot carry them ({@link org.kylebeep.legacyconnector.core.LegacyViewHolder}): only in a unit test, where no mixin runs. */
    private static final java.util.Map<net.minecraft.world.item.ItemStack, ItemStack> VIEWS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static ItemStack known(net.minecraft.world.item.ItemStack stack) {
        return (Object) stack instanceof org.kylebeep.legacyconnector.core.LegacyViewHolder h ? (ItemStack) h.legacyconnector$legacyView() : VIEWS.get(stack);
    }

    private static void know(net.minecraft.world.item.ItemStack stack, ItemStack view) {
        if ((Object) stack instanceof org.kylebeep.legacyconnector.core.LegacyViewHolder h) h.legacyconnector$legacyView(view);
        else VIEWS.put(stack, view);
    }

    /** Views whose tag legacy code may have changed since the last flush. */
    private static final java.util.Set<ItemStack> TOUCHED = java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));

    /**
     * A live view of a modern stack: the same legacy object for the same modern stack, so a mod that changes the count, damage or tag
     * of a held or stored stack changes the real one (counts and damage at once, tags at the next {@link #flushViews}).
     */
    public static ItemStack view(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack view = known(stack);
        if (view != null && view.getItem() == legacyOf(stack.getItem())) {
            if (view.mcc$backing() != stack) view.mcc$rebind(stack); // it followed another stack (its capabilities)
            return view;
        }
        view = fromModern(stack);
        if (view.isEmpty()) return view;
        view.mcc$bind(stack);
        know(stack, view);
        return view;
    }

    /** Makes a legacy stack the live view of a modern one: what {@link #view} answers for it from now on, unless another legacy stack is already. */
    public static void bind(ItemStack legacy, net.minecraft.world.item.ItemStack stack) {
        var old = legacy.mcc$backing();
        if (old != null && old != stack) {
            legacy.mcc$commit();
            if (known(old) == legacy) know(old, null); // that stack gets a view of its own when it is asked for again
        }
        legacy.mcc$bind(stack);
        if (known(stack) == null) know(stack, legacy);
    }

    /** The legacy item a modern item stands for (null when it has none). */
    private static Item legacyOf(net.minecraft.world.item.Item item) {
        Item later = LaterVanilla1122.ITEMS.legacy(item);
        if (later != null) return later;
        if (item instanceof Legacy1122Item i) return i.legacy();
        if (item instanceof Legacy1122BlockItem b) return b.legacy();
        Object[] variant = Vanilla1122.legacyVariant(item);
        return variant != null ? (Item) variant[0] : Vanilla1122.legacyOf(item);
    }

    /** The modern stack for a legacy one: a view's own modern stack (its tag written back first), a new stack otherwise. */
    public static net.minecraft.world.item.ItemStack toModernLive(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return net.minecraft.world.item.ItemStack.EMPTY;
        var backing = stack.mcc$backing();
        if (backing != null && !backing.isEmpty()) {
            stack.mcc$commit();
            return backing;
        }
        return toModern(stack);
    }

    /** {@link #toModernLive} for slots the game reads many times per tick and frame: a view's tag is looked at only when something was written to it. */
    public static net.minecraft.world.item.ItemStack toModernRead(ItemStack stack) {
        var backing = stack == null ? null : stack.mcc$backing();
        if (backing == null || backing.isEmpty() || stack.isEmpty()) return toModernLive(stack);
        stack.mcc$commitWrites();
        return backing;
    }

    /**
     * A legacy mod that sets the damage of a stack of a subtype item (IC2 Classic's mower and Nano saber switch on and off that way) selects
     * another subtype, which is another modern item: the stack the view stands for becomes that item in place (1.12 changed the stack
     * the slot held, and the modern stack's item is final, so it goes through the accessor, as 1.7.10's ItemStack.setItem does).
     */
    public static void followSubtype(ItemStack view, net.minecraft.world.item.ItemStack backing, int meta) {
        Item item = view.getItem();
        if (item == null || item.mcc$vanillaModern != null || item.isDamageable() || item.getMaxDamage() > 0) return;
        if (!ItemBridge1122.hasVariant(item, meta)) {
            // no subtype for this value: it stays on the stack as the legacy meta
            if (meta > 0 && meta < Short.MAX_VALUE) org.kylebeep.legacyconnector.core.data.CompatComponents.set(backing, meta);
            else org.kylebeep.legacyconnector.core.data.CompatComponents.remove(backing);
            return;
        }
        org.kylebeep.legacyconnector.core.data.CompatComponents.remove(backing);
        net.minecraft.world.item.Item variant = ItemBridge1122.modern(item, meta);
        if (variant == null || variant == backing.getItem()) return;
        var access = (org.kylebeep.legacyconnector.mixin.ItemStackItemAccess) (Object) backing;
        access.legacyconnector$setItem(variant);
        access.legacyconnector$setDelegate(net.minecraftforge.registries.ForgeRegistries.ITEMS.getDelegateOrThrow(variant));
    }

    /**
     * A mod of 1.8 to 1.11.2 gave the stack a slot holds another item ({@code stack.setItem}): the modern stack becomes that item in place and keeps its
     * tag and other components, also while the mod has its count at 0 (used up, turned into the other item, count raised again).
     */
    public static void followItem(ItemStack view, net.minecraft.world.item.ItemStack backing) {
        if (backing == net.minecraft.world.item.ItemStack.EMPTY) return;
        int count = backing.getCount();
        if (count <= 0) backing.setCount(1); // a stack of 0 hides its item and components
        try {
            if (backing.isEmpty()) return;
            net.minecraft.world.item.ItemStack now = toModern(new ItemStack(view.getItem(), 1, view.mcc$rawDamage()));
            if (now.isEmpty() || now.getItem() == backing.getItem()) return;
            var patch = backing.getComponentsPatch();
            var access = (org.kylebeep.legacyconnector.mixin.ItemStackItemAccess) (Object) backing;
            access.legacyconnector$setItem(now.getItem());
            access.legacyconnector$setComponents(net.minecraft.core.component.PatchedDataComponentMap.fromPatch(now.getItem().components(), patch));
            var meta = legacyMetaType();
            if (meta != null) {
                Integer value = now.get(meta);
                if (value == null) backing.remove(meta);
                else backing.set(meta, value);
            }
        } finally {
            if (count <= 0) backing.setCount(count);
        }
    }

    public static void touched(ItemStack view) {
        TOUCHED.add(view);
    }

    /** Writes the tags of the views legacy code read since the last flush back into their modern stacks. */
    public static void flushViews() {
        if (TOUCHED.isEmpty()) return;
        ItemStack[] views;
        synchronized (TOUCHED) {
            views = TOUCHED.toArray(new ItemStack[0]);
            TOUCHED.clear();
        }
        for (ItemStack v : views) {
            try {
                v.mcc$commit();
            } catch (RuntimeException e) {
                // a tag a modern component cannot hold stays with the legacy view
            }
        }
    }

    /**
     * A recipe's item that no 1.12.2 mod registered, named as the 1.12.2 release of another version's mod names it ({@code botania:managlasspane}
     * for 1.7.10 Botania's {@code manaGlassPane}): that item's stack, or null.
     */
    public static ItemStack foreign(String name, int data, int count) {
        var id = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation(name);
        var modern = org.kylebeep.legacyconnector.core.crossversion.CrossVersion.foreignStack("1.12.2", id.getNamespace(), id.getResourcePath(),
                data == 32767 ? 0 : data);
        if (modern.isEmpty()) return null;
        ItemStack out = fromModern(modern.copyWithCount(Math.max(1, count)));
        return out == null || out.isEmpty() ? null : out;
    }

    public static ItemStack fromModern(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) return ItemStack.EMPTY;
        Item legacy;
        int meta;
        boolean standIn = false;
        // the game's own deepslate ore is the stone ore to legacy code, marked so it converts back to the deepslate one
        var stoneOre = org.kylebeep.legacyconnector.core.flatten.VanillaFlattening.stoneOreItem(stack.getItem());
        Item oreView = stoneOre == null ? null : Vanilla1122.legacyOf(stoneOre);
        if (oreView != null) {
            legacy = oreView;
            meta = 0;
        } else if (stack.getItem() instanceof Legacy1122Item i) {
            legacy = i.legacy();
            meta = i.meta();
        } else if (stack.getItem() instanceof Legacy1122BlockItem b) {
            legacy = b.legacy();
            meta = b.meta();
        } else if (LaterVanilla1122.ITEMS.legacy(stack.getItem()) != null) {
            // a vanilla item a mod's own plain item stands for (LaterVanilla1122): that mod item, so the mod's own checks match
            legacy = LaterVanilla1122.ITEMS.legacy(stack.getItem());
            meta = 0;
        } else {
            Object[] variant = Vanilla1122.legacyVariant(stack.getItem());
            legacy = variant != null ? (Item) variant[0] : Vanilla1122.legacyOf(stack.getItem());
            if (legacy == null) {
                // a generated bucket of a 1.12.2 fluid: Forge's universal bucket holding it
                ItemStack bucket = FluidBridge1122.legacyBucketStack(stack);
                if (bucket != null) return bucket;
                // an item 1.12.2 never had (a post-1.12 vanilla item, a modern mod's): its legacy stand-in, so legacy code can hold, move and hand it back
                standIn = true;
                legacy = Vanilla1122.standIn(org.kylebeep.legacyconnector.core.crossversion.CrossVersion.foreignBase("1.12.2", stack.getItem()));
            }
            meta = variant != null ? (Integer) variant[1] : 0;
        }
        // a damageable item's metadata is its damage; but an item with subtypes that only claims to be damageable (CoFH's multi-tier energy items
        // report isDamageable() for the charge bar) keeps its subtype in the variant, not in a durability the modern item does not have
        if (!standIn && legacy.getHasSubtypes() && stack.getMaxDamage() <= 0 && variantMeta(stack.getItem()) >= 0) {
            // keeps the variant's subtype
        } else if (legacy.isDamageable() || stack.isDamageableItem()) {
            meta = stack.getDamageValue();
        }
        if (standIn) {
            int foreign = org.kylebeep.legacyconnector.core.crossversion.CrossVersion.foreignDamage("1.12.2", stack);
            if (foreign >= 0) meta = foreign;
        }
        net.minecraft.nbt.CompoundTag dataTag = stack.getTag() == null ? null : stack.getTag().copy();
        if (dataTag != null) {
            if (stack.getItem() == net.minecraft.world.item.Items.FILLED_MAP && dataTag.contains("map", 99)) meta = dataTag.getInt("map");
            dataTag.remove("Damage"); // legacy metadata carries it
            Integer legacyMeta = standIn ? null : org.kylebeep.legacyconnector.core.data.CompatComponents.get(stack);
            if (legacyMeta != null && legacyMeta > 0) meta = legacyMeta;
            dataTag.remove(org.kylebeep.legacyconnector.core.data.CompatComponents.KEY);
            if (!standIn && dataTag.contains(DAMAGE_VALUE, 3)) {
                meta = dataTag.getInt(DAMAGE_VALUE);
                dataTag.remove(DAMAGE_VALUE);
            }
            if (dataTag.isEmpty()) dataTag = null;
        }
        dataTag = ItemTags1122.PARTS.show(stack, dataTag == null ? new net.minecraft.nbt.CompoundTag() : dataTag);
        if (data == null && dataTag.isEmpty()) dataTag = null;
        ItemStack out = new ItemStack(legacy, stack.getCount(), meta);
        if (dataTag != null && legacy.mcc$stackView != null) legacy.mcc$stackView.read(dataTag);
        if (dataTag != null) out.setTagCompound(new NBTTagCompound(dataTag));
        out.mcc$capKey(stack);
        out.mcc$deepslate = oreView != null || stack.getItem() instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.TwinOreItem1122;
        for (Hook hook : HOOKS) hook.fromModern(stack, out);
        return out;
    }

    /** The subtype of a mod item's variant (-1 for anything else). */
    private static int variantMeta(net.minecraft.world.item.Item item) {
        if (item instanceof Legacy1122Item i) return i.meta();
        if (item instanceof Legacy1122BlockItem b) return b.meta();
        return -1;
    }

    /** The registries saved stacks are written with: the running server's, else the client level's, else the built-in ones. */
    public static net.minecraft.core.HolderLookup.Provider registries() {
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) return server.registryAccess();
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist != null && net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            var client = StacksClient1122.registries();
            if (client != null) return client;
        }
        return net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
    }

}
