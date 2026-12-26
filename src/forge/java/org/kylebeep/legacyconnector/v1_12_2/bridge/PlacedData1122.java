package org.kylebeep.legacyconnector.v1_12_2.bridge;

import com.mojang.datafixers.DSL;
import com.mojang.serialization.Dynamic;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.UnaryOperator;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.IAttribute;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.LegacyText;
import org.kylebeep.legacyconnector.core.flatten.FixerGuard;

/**
 * 1.12.2's data of an entity or block entity (a command's, a spawner's) in 1.20.1's form, and an entity's back. Forge 1.20.1 port: its form is much nearer
 * 1.12.2's than 1.21.1's (the same keys for items, armour, attributes and effects), and the tags of items need nothing here ({@code Stacks1122}). The game's
 * own upgrade of old saves is asked for the rare rest only ({@link #needsUpgrade}), because its first run takes seconds and its tables stay in memory.
 */
final class PlacedData1122 {
    private static final int VERSION_1_12_2 = 1343;

    private PlacedData1122() {}

    private static CompoundTag upgrade(DSL.TypeReference kind, CompoundTag old) {
        return FixerGuard.run("the data of a placed block or entity",
                () -> (CompoundTag) DataFixers.getDataFixer().update(kind, new Dynamic<>(NbtOps.INSTANCE, old), VERSION_1_12_2,
                        SharedConstants.getCurrentVersion().getDataVersion().getVersion()).getValue(), () -> old);
    }

    /** Keys with a new form that is not made here: owners and other ids of players, held blocks, trades. */
    private static final Set<String> UPGRADED = Set.of("Owner", "OwnerName", "OwnerUUID", "OwnerUUIDMost", "UUIDMost", "LoveCauseMost", "HurtBy", "ConversionPlayerMost",
            "Leash", "Profession", "Offers", "CatType", "carried", "Tile", "TileID", "Block", "DisplayTile", "inTile", "Potion", "Particle", "Motive", "ExitPortal");
    /** Where an entity has items: one, or a list. */
    private static final List<String> ITEMS = List.of("HandItems", "ArmorItems", "Items", "Inventory", "Item", "SaddleItem", "ArmorItem", "DecorItem", "FireworksItem");
    private static final String[] LINES = {"Text1", "Text2", "Text3", "Text4"};

    static boolean needsUpgrade(CompoundTag old) {
        for (String key : old.getAllKeys()) if (UPGRADED.contains(key)) return true;
        ListTag riders = old.getList("Passengers", Tag.TAG_COMPOUND);
        for (int i = 0; i < riders.size(); i++) if (needsUpgrade(riders.getCompound(i))) return true;
        return false;
    }

    /** An entity of the game in its new form, its id included; another one as it is. */
    static CompoundTag entity(CompoundTag old) {
        EntityType<?> type = entityType(old.getString("id"));
        if (type == null || !EntityType.getKey(type).getNamespace().equals("minecraft")) return old;
        CompoundTag out;
        if (needsUpgrade(old)) {
            out = old.copy();
            out.putString("id", Registries1122.legacyEntityKey(type).toString());
            out = upgrade(References.ENTITY, out);
        } else {
            out = byHand(old.copy());
        }
        out.putString("id", EntityType.getKey(type).toString());
        return out;
    }

    private static CompoundTag byHand(CompoundTag entity) {
        if (entity.contains("CustomName", Tag.TAG_STRING)) entity.putString("CustomName", json(entity.getString("CustomName")));
        items(entity, PlacedData1122::item);
        if (entity.contains("Passengers", Tag.TAG_LIST)) entity.put("Passengers", each(entity.getList("Passengers", Tag.TAG_COMPOUND), PlacedData1122::entity));
        IAttribute.mcc$modernize(entity);
        if (entity.contains("ActiveEffects", Tag.TAG_LIST))
            entity.put("ActiveEffects", each(entity.getList("ActiveEffects", Tag.TAG_COMPOUND), PlacedData1122::effect));
        return entity;
    }

    private static void items(CompoundTag entity, UnaryOperator<CompoundTag> form) {
        for (String key : ITEMS) {
            if (entity.get(key) instanceof CompoundTag one) entity.put(key, form.apply(one));
            else if (entity.get(key) instanceof ListTag list && list.getElementType() == Tag.TAG_COMPOUND) entity.put(key, each(list, form));
        }
    }

    /** Every value in its new form, without those that have none (null). */
    private static ListTag each(ListTag old, UnaryOperator<CompoundTag> form) {
        ListTag out = new ListTag();
        for (int i = 0; i < old.size(); i++) {
            CompoundTag made = form.apply(old.getCompound(i));
            if (made != null) out.add(made);
        }
        return out;
    }

    private static CompoundTag item(CompoundTag old) {
        if (old.isEmpty()) return old; // an empty place of a list
        ItemStack held = Stacks1122.toModern(new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(new NBTTagCompound(old.copy())));
        CompoundTag out = held.isEmpty() ? new CompoundTag() : held.save(new CompoundTag());
        if (old.contains("Slot") && !held.isEmpty()) out.put("Slot", old.get("Slot"));
        return out;
    }

    private static CompoundTag effect(CompoundTag old) {
        var legacy = PotionEffect.readCustomPotionEffectFromNBT(new NBTTagCompound(old));
        var effect = legacy == null ? null : legacy.mcc$toModern();
        return effect == null ? null : effect.save(new CompoundTag());
    }

    // the way back, of the same keys

    static CompoundTag oldEntity(CompoundTag now) {
        EntityType<?> type = entityType(now.getString("id"));
        if (type == null || !EntityType.getKey(type).getNamespace().equals("minecraft")) return now;
        CompoundTag out = now.copy();
        out.putString("id", Registries1122.legacyEntityKey(type).toString());
        if (out.contains("CustomName", Tag.TAG_STRING)) out.putString("CustomName", plain(out.getString("CustomName")));
        items(out, PlacedData1122::oldItem);
        if (out.contains("Passengers", Tag.TAG_LIST)) out.put("Passengers", each(out.getList("Passengers", Tag.TAG_COMPOUND), PlacedData1122::oldEntity));
        for (Tag t : out.getList("Attributes", Tag.TAG_COMPOUND)) oldAttribute((CompoundTag) t);
        if (out.contains("ActiveEffects", Tag.TAG_LIST))
            out.put("ActiveEffects", each(out.getList("ActiveEffects", Tag.TAG_COMPOUND), PlacedData1122::oldEffect));
        return out;
    }

    private static CompoundTag oldItem(CompoundTag now) {
        ItemStack held = ItemStack.of(now);
        if (held.isEmpty()) return new CompoundTag();
        CompoundTag out = Stacks1122.fromModern(held).writeToNBT(new NBTTagCompound()).mcc$modern();
        if (now.contains("Slot")) out.put("Slot", now.get("Slot"));
        return out;
    }

    private static void oldAttribute(CompoundTag attribute) {
        for (String name : IAttribute.mcc$gameNames()) {
            var modern = IAttribute.mcc$modernByName(name);
            if (modern != null && String.valueOf(BuiltInRegistries.ATTRIBUTE.getKey(modern)).equals(attribute.getString("Name"))) {
                attribute.putString("Name", name);
                break;
            }
        }
        for (Tag t : attribute.getList("Modifiers", Tag.TAG_COMPOUND)) {
            CompoundTag m = (CompoundTag) t;
            if (!m.hasUUID("UUID")) continue;
            var id = m.getUUID("UUID");
            m.remove("UUID");
            m.putLong("UUIDMost", id.getMostSignificantBits());
            m.putLong("UUIDLeast", id.getLeastSignificantBits());
        }
    }

    private static CompoundTag oldEffect(CompoundTag now) {
        MobEffectInstance effect = MobEffectInstance.load(now);
        var legacy = effect == null ? null : PotionEffect.mcc$fromModern(effect);
        return legacy == null ? null : legacy.writeCustomPotionEffectToNBT(new NBTTagCompound()).mcc$modern();
    }

    /** The text as it is in a string of the save format; the old one could be bare text. */
    private static String json(String text) {
        try {
            ITextComponent c = ITextComponent.Serializer.jsonToComponent(text);
            if (c != null) return Component.Serializer.toJson(c.mcc$modern());
        } catch (RuntimeException e) {
            // bare text
        }
        return Component.Serializer.toJson(Component.literal(text));
    }

    private static String plain(String json) {
        try {
            Component c = Component.Serializer.fromJson(json);
            return c == null ? "" : LegacyText.of(c);
        } catch (RuntimeException e) {
            return json;
        }
    }

    // ------------------------------------------------------------------ blocks

    /** The data a command gives a block of the game, in its new form; another block's as it is. */
    static CompoundTag blockEntity(BlockState state, CompoundTag value) {
        if (!(state.getBlock() instanceof EntityBlock block) || !BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals("minecraft")) return value;
        var entity = block.newBlockEntity(BlockPos.ZERO, state);
        CompoundTag old = value.copy();
        old.remove("id"); // the block's, whatever name a version or a mod has for it
        for (String at : List.of("x", "y", "z")) old.remove(at);
        if (entity == null || old.isEmpty()) return value;
        old.putString("id", String.valueOf(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(entity.getType())));
        CompoundTag made = needsUpgrade(old) ? upgrade(References.BLOCK_ENTITY, old) : old;
        if (made.contains("CustomName", Tag.TAG_STRING) && made == old) made.putString("CustomName", json(made.getString("CustomName")));
        if (made.get("RecordItem") instanceof CompoundTag disc) made.put("RecordItem", item(disc));
        sign(made);
        if (made.contains("SpawnData") || made.contains("SpawnPotentials")) made = SpawnerNbt1122.toModern(made);
        made.remove("id");
        if (made.contains("Items", Tag.TAG_LIST)) made.put("Items", each(made.getList("Items", Tag.TAG_COMPOUND), PlacedData1122::item));
        return made;
    }

    private static void sign(CompoundTag made) {
        boolean any = false;
        ListTag messages = new ListTag();
        for (String line : LINES) {
            any |= made.contains(line, Tag.TAG_STRING);
            messages.add(StringTag.valueOf(json(made.getString(line))));
        }
        if (!any) return;
        for (String line : LINES) made.remove(line);
        CompoundTag front = new CompoundTag();
        front.put("messages", messages);
        front.putString("color", "black");
        front.putBoolean("has_glowing_text", false);
        made.put("front_text", front);
    }

    /** The entity an old id names, or null. */
    static EntityType<?> entityType(String id) {
        if (!id.equals(id.toLowerCase(Locale.ROOT))) // "PigZombie" up to 1.10.2; 1.12.2 read any name in lower case
            id = legacyconnector.v1_12_2.net.minecraft.util.datafix.fixes.EntityId.OLD_TO_NEW_ID_MAP.getOrDefault(id, id).toLowerCase(Locale.ROOT);
        var key = id.isEmpty() ? null : ResourceLocation.tryParse(Registries1122.modernEntityId(id));
        return key == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null);
    }
}
