package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ItemStackNbt;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MigrateContext;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LegacyItemStackNbt1201Test {
    @BeforeAll
    static void bootstrapMinecraft() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(
                java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @BeforeEach
    void provideRegistryContext() {
        // Unit tests have no running server/client from which MigrateContext can obtain registries.
        MigrateContext.remember(RegistryAccess.EMPTY);
    }

    @Test
    void aMapItemsMapKeyIsItsMapIdComponent() {
        // 1.20.1 and older kept a filled map's id as "map" in the stack tag (a mod's own map item wrote it so); 1.21.1 reads the map id component
        ItemStack map = new ItemStack(Items.FILLED_MAP);
        ItemStackNbt.getOrCreateTag(map).putInt("map", 7);
        assertEquals(7, map.get(DataComponents.MAP_ID).id());
        assertEquals(7, ItemStackNbt.getOrCreateTag(map).getInt("map"));
        assertFalse(map.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains("map"));
        // on any other item it is the mod's own data
        ItemStack stick = new ItemStack(Items.STICK);
        ItemStackNbt.getOrCreateTag(stick).putInt("map", 7);
        assertNull(stick.get(DataComponents.MAP_ID));
        assertEquals(7, stick.get(DataComponents.CUSTOM_DATA).copyTag().getInt("map"));
    }

    @Test
    void anEmptyStackKeepsTheTagAModWritesToIt() {
        // 1.20.1's tag was a field no reader but hasTag guarded with isEmpty(), and EMPTY.copy() is EMPTY: a spell book mod counts slots on such a copy
        ItemStack copy = ItemStack.EMPTY.copy();
        assertNull(ItemStackNbt.getTag(copy));
        try {
            CompoundTag slots = new CompoundTag();
            slots.putInt("maxSpells", 10);
            ItemStackNbt.addTagElement(copy, "ISB_Spells", slots);
            assertEquals(10, ItemStackNbt.getTagElement(ItemStack.EMPTY, "ISB_Spells").getInt("maxSpells"));
            ItemStackNbt.getOrCreateTagElement(copy, "other").putInt("a", 1);
            assertEquals(1, ItemStackNbt.getTag(copy).getCompound("other").getInt("a"));
            assertFalse(ItemStackNbt.hasTag(copy));
            assertTrue(copy.getComponents().isEmpty());
            ItemStackNbt.removeTagKey(copy, "other");
            ItemStackNbt.removeTagKey(copy, "ISB_Spells");
            assertNull(ItemStackNbt.getTag(copy)); // the last key takes the tag with it
        } finally {
            ItemStackNbt.setTag(ItemStack.EMPTY, null);
        }
        assertNull(ItemStackNbt.getTag(new ItemStack(Items.AIR)));
    }

    @Test
    void aStackUsedUpStillShowsItsTag() {
        ItemStack stack = new ItemStack(Items.STICK);
        ItemStackNbt.getOrCreateTag(stack).putInt("charge", 3);
        stack.shrink(1);
        assertTrue(stack.isEmpty());
        assertFalse(ItemStackNbt.hasTag(stack));
        assertEquals(3, ItemStackNbt.getTag(stack).getInt("charge"));
        ItemStackNbt.getOrCreateTag(stack).putInt("charge", 4);
        assertEquals(4, ItemStackNbt.getTag(stack).getInt("charge"));
        stack.setCount(1);
        assertEquals(4, ItemStackNbt.getTag(stack).getInt("charge"));
    }

    @Test
    void hasTagIsFalseForAnEmptyTag() {
        ItemStack stack = new ItemStack(Items.STICK);
        ItemStackNbt.setTag(stack, new CompoundTag());
        assertNotNull(ItemStackNbt.getOrCreateTag(stack));
        assertFalse(ItemStackNbt.hasTag(stack));
        ItemStackNbt.getOrCreateTag(stack).putInt("a", 1);
        assertTrue(ItemStackNbt.hasTag(stack));
        // the constructor of 1.20.1 wrote {Damage:0} for a damageable item
        assertTrue(ItemStackNbt.hasTag(new ItemStack(Items.IRON_PICKAXE)));
    }

    @Test
    void absentCustomDataMatchesLegacyNullTagBehavior() {
        ItemStack stack = new ItemStack(Items.STONE);

        assertFalse(LegacyItemStackNbt1201.hasNBT(stack));
        assertNull(LegacyItemStackNbt1201.getNbt(stack));
    }

    @Test
    void theTagHandedOutStaysLiveAcrossFurtherCalls() {
        ItemStack stack = new ItemStack(Items.STONE);
        // the 1.20.1 counter idiom: the receiver is fetched before the argument is evaluated
        ItemStackNbt.getOrCreateTag(stack).putDouble("count", ItemStackNbt.getOrCreateTag(stack).getDouble("count") + 1);
        ItemStackNbt.getOrCreateTag(stack).putDouble("count", ItemStackNbt.getTag(stack).getDouble("count") + 1);

        assertEquals(2.0, stack.get(DataComponents.CUSTOM_DATA).copyTag().getDouble("count"));
    }

    @Test
    void aCopiedStackDoesNotShareTheLiveTag() {
        ItemStack stack = new ItemStack(Items.STONE);
        CompoundTag live = ItemStackNbt.getOrCreateTag(stack);
        live.putInt("n", 1);
        ItemStack copy = stack.copy();
        ItemStackNbt.unshareCopy(stack, copy);
        live.putInt("n", 2);
        ItemStackNbt.getOrCreateTag(copy).putInt("n", 3);

        assertEquals(2, stack.get(DataComponents.CUSTOM_DATA).copyTag().getInt("n"));
        assertEquals(3, copy.get(DataComponents.CUSTOM_DATA).copyTag().getInt("n"));
    }

    @Test
    void setNbtStoresTheCustomDataComponentAndCopiesTheInput() {
        ItemStack stack = new ItemStack(Items.STONE);
        CompoundTag input = new CompoundTag();
        input.putString("storedGlowColor1", "4b73d4");

        LegacyItemStackNbt1201.setNbt(stack, input);
        input.putString("storedGlowColor1", "external-mutation");

        assertTrue(LegacyItemStackNbt1201.hasNBT(stack));
        assertNotNull(stack.get(DataComponents.CUSTOM_DATA));
        assertEquals("4b73d4", LegacyItemStackNbt1201.getNbt(stack).getString("storedGlowColor1"));
    }

    @Test
    void getNbtRetainsLegacyLiveCompoundMutationBehavior() {
        ItemStack stack = new ItemStack(Items.STONE);
        CompoundTag input = new CompoundTag();
        input.putString("storedCode", "000000");
        LegacyItemStackNbt1201.setNbt(stack, input);

        CompoundTag liveTag = LegacyItemStackNbt1201.getNbt(stack);
        liveTag.putString("storedCode", "123456");

        assertEquals("123456", LegacyItemStackNbt1201.getNbt(stack).getString("storedCode"));
    }

    @Test
    void bucketTagReconstructsLegacyRootFromComponentsWithoutMutatingStack() {
        ItemStack stack = new ItemStack(Items.COD_BUCKET);

        CompoundTag residual = new CompoundTag();
        residual.putString("moddedRootKey", "kept");
        residual.putInt("Age", 2);
        CompoundTag staleEntityTag = new CompoundTag();
        staleEntityTag.putString("stale", "must be replaced");
        residual.put("EntityTag", staleEntityTag);
        CompoundTag display = new CompoundTag();
        display.putString("LoreMarker", "preserved");
        display.putString("Name", "{\"text\":\"stale name\"}");
        residual.put("display", display);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(residual));

        CompoundTag bucketData = new CompoundTag();
        bucketData.putInt("Age", 25);
        bucketData.putInt("BucketVariantTag", 1234);
        bucketData.putString("bucketModKey", "component");
        stack.set(DataComponents.BUCKET_ENTITY_DATA, CustomData.of(bucketData));

        CompoundTag entityData = new CompoundTag();
        entityData.putString("id", "minecraft:cod");
        entityData.putString("componentOnly", "entity data");
        stack.set(DataComponents.ENTITY_DATA, CustomData.of(entityData));

        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Bucket Cod"));

        CompoundTag legacy = ItemStackNbt.getBucketTag(stack, RegistryAccess.EMPTY);

        assertEquals("kept", legacy.getString("moddedRootKey"));
        assertEquals(25, legacy.getInt("Age"));
        assertEquals(1234, legacy.getInt("BucketVariantTag"));
        assertEquals("component", legacy.getString("bucketModKey"));
        assertEquals("minecraft:cod", legacy.getCompound("EntityTag").getString("id"));
        assertEquals("entity data", legacy.getCompound("EntityTag").getString("componentOnly"));
        assertFalse(legacy.getCompound("EntityTag").contains("stale"));
        assertEquals("preserved", legacy.getCompound("display").getString("LoreMarker"));
        assertTrue(legacy.getCompound("display").getString("Name").contains("Bucket Cod"));

        // Projection is read-only: neither source CUSTOM_DATA nor dedicated components are changed.
        assertEquals(2, stack.get(DataComponents.CUSTOM_DATA).copyTag().getInt("Age"));
        assertEquals(25, stack.get(DataComponents.BUCKET_ENTITY_DATA).copyTag().getInt("Age"));
        assertEquals("must be replaced", stack.get(DataComponents.CUSTOM_DATA).copyTag()
                .getCompound("EntityTag").getString("stale"));
    }

    @Test
    void spawnTagRetainsNullSemanticsWhenNoLegacyRootDataExists() {
        ItemStack plain = new ItemStack(Items.STONE);
        assertNull(ItemStackNbt.getSpawnTag(plain, RegistryAccess.EMPTY));
        assertNull(ItemStackNbt.getSpawnTag(null, RegistryAccess.EMPTY), "EntityType.spawn(level, null, player, ...): a mob spawned without an item");

        ItemStack ordinaryName = new ItemStack(Items.STONE);
        ordinaryName.set(DataComponents.ITEM_NAME, Component.literal("not a legacy custom name"));
        assertNull(ItemStackNbt.getSpawnTag(ordinaryName, RegistryAccess.EMPTY));
    }

    @Test
    void spawnTagIsPresentWhenOnlyDedicatedEntityComponentsExist() {
        ItemStack bucketOnly = new ItemStack(Items.COD_BUCKET);
        CompoundTag bucket = new CompoundTag();
        bucket.putInt("Age", 42);
        bucketOnly.set(DataComponents.BUCKET_ENTITY_DATA, CustomData.of(bucket));
        CompoundTag projectedBucket = ItemStackNbt.getSpawnTag(bucketOnly, RegistryAccess.EMPTY);
        assertNotNull(projectedBucket);
        assertEquals(42, projectedBucket.getInt("Age"));

        ItemStack entityOnly = new ItemStack(Items.COD_BUCKET);
        CompoundTag entity = new CompoundTag();
        entity.putString("id", "minecraft:cod");
        entityOnly.set(DataComponents.ENTITY_DATA, CustomData.of(entity));
        CompoundTag projectedEntity = ItemStackNbt.getSpawnTag(entityOnly, RegistryAccess.EMPTY);
        assertNotNull(projectedEntity);
        assertEquals("minecraft:cod", projectedEntity.getCompound("EntityTag").getString("id"));
    }

    @Test
    void spawnTagProjectsBucketEntityDataEntityDataAndLegacyRootWithoutMutatingStack() {
        ItemStack stack = new ItemStack(Items.COD_BUCKET);

        CompoundTag residual = new CompoundTag();
        residual.putString("spawnRootKey", "retained");
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(residual));

        CompoundTag bucket = new CompoundTag();
        bucket.putInt("Age", 12);
        bucket.putString("bucketOnly", "flattened");
        stack.set(DataComponents.BUCKET_ENTITY_DATA, CustomData.of(bucket));

        CompoundTag entity = new CompoundTag();
        entity.putString("id", "minecraft:cod");
        entity.putInt("Variant", 7);
        stack.set(DataComponents.ENTITY_DATA, CustomData.of(entity));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Named Cod"));

        CompoundTag legacy = ItemStackNbt.getSpawnTag(stack, RegistryAccess.EMPTY);

        assertNotNull(legacy);
        assertEquals("retained", legacy.getString("spawnRootKey"));
        assertEquals(12, legacy.getInt("Age"));
        assertEquals("flattened", legacy.getString("bucketOnly"));
        assertEquals("minecraft:cod", legacy.getCompound("EntityTag").getString("id"));
        assertEquals(7, legacy.getCompound("EntityTag").getInt("Variant"));
        assertTrue(legacy.getCompound("display").getString("Name").contains("Named Cod"));

        // The projection is detached and all source components remain untouched.
        legacy.putString("spawnRootKey", "mutated projection");
        assertEquals("retained", stack.get(DataComponents.CUSTOM_DATA).copyTag().getString("spawnRootKey"));
        assertEquals(12, stack.get(DataComponents.BUCKET_ENTITY_DATA).copyTag().getInt("Age"));
        assertEquals("minecraft:cod", stack.get(DataComponents.ENTITY_DATA).copyTag().getString("id"));
    }

    @Test
    void bucketTagPreservesLegacyBucketFieldsInResidualCustomData() {
        ItemStack stack = new ItemStack(Items.AXOLOTL_BUCKET);
        CompoundTag residual = new CompoundTag();
        residual.putInt("Variant", 3);
        residual.putInt("Age", -24000);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(residual));

        CompoundTag legacy = ItemStackNbt.getBucketTag(stack, RegistryAccess.EMPTY);

        assertEquals(3, legacy.getInt("Variant"));
        assertEquals(-24000, legacy.getInt("Age"));
        assertEquals(3, stack.get(DataComponents.CUSTOM_DATA).copyTag().getInt("Variant"));
        assertEquals(-24000, stack.get(DataComponents.CUSTOM_DATA).copyTag().getInt("Age"));
    }

    @Test
    void bucketTagDoesNotTurnItemNameIntoLegacyCustomName() {
        ItemStack stack = new ItemStack(Items.COD_BUCKET);
        stack.set(DataComponents.ITEM_NAME, Component.literal("ordinary item name"));

        CompoundTag legacy = ItemStackNbt.getBucketTag(stack, RegistryAccess.EMPTY);

        assertFalse(legacy.contains("display"));
    }

    @Test
    void assigningNullRemovesTheCustomDataComponent() {
        ItemStack stack = new ItemStack(Items.STONE);
        CompoundTag input = new CompoundTag();
        input.putInt("test", 1);
        LegacyItemStackNbt1201.setNbt(stack, input);
        assertTrue(LegacyItemStackNbt1201.hasNBT(stack));

        LegacyItemStackNbt1201.setNbt(stack, null);

        assertFalse(LegacyItemStackNbt1201.hasNBT(stack));
        assertNull(stack.get(DataComponents.CUSTOM_DATA));
        assertNull(LegacyItemStackNbt1201.getNbt(stack));
    }

    @Test
    void damageWrittenThroughTheTagDamagesTheItem() {
        // 1.20.1 kept durability as the tag's Damage key; mods with their own durability wrote it there
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        ItemStackNbt.getOrCreateTag(sword).putInt("Damage", 7);

        assertEquals(7, sword.getDamageValue());
        assertEquals(7, ItemStackNbt.getOrCreateTag(sword).getInt("Damage"));
        assertTrue(ItemStackNbt.getOrCreateTag(sword).contains("Damage", 99));
        assertFalse(sword.get(DataComponents.CUSTOM_DATA).copyTag().contains("Damage"));
    }

    @Test
    void numberKeysWrittenThroughTheTagReachTheirComponents() {
        ItemStack stack = new ItemStack(Items.STONE);
        CompoundTag tag = ItemStackNbt.getOrCreateTag(stack);
        tag.putInt("CustomModelData", 3);
        tag.putBoolean("Unbreakable", true);
        tag.putInt("RepairCost", 5);
        tag.putInt("kept", 1);

        assertEquals(3, stack.get(DataComponents.CUSTOM_MODEL_DATA).value());
        assertTrue(stack.has(DataComponents.UNBREAKABLE));
        assertEquals(5, stack.get(DataComponents.REPAIR_COST));
        assertEquals(1, stack.get(DataComponents.CUSTOM_DATA).copyTag().getInt("kept"));
        assertEquals(java.util.Set.of("kept"), stack.get(DataComponents.CUSTOM_DATA).copyTag().getAllKeys());

        tag.remove("Unbreakable");
        assertFalse(stack.has(DataComponents.UNBREAKABLE));
        assertEquals(3, tag.copy().getInt("CustomModelData"));
    }

    @Test
    void damageOnAnItemWithoutDurabilityStaysCustomData() {
        ItemStack stack = new ItemStack(Items.STONE);
        ItemStackNbt.getOrCreateTag(stack).putInt("Damage", 4);

        assertEquals(4, stack.get(DataComponents.CUSTOM_DATA).copyTag().getInt("Damage"));
        assertEquals(4, ItemStackNbt.getOrCreateTag(stack).getInt("Damage"));
    }

    @Test
    void aNumberKeyLeftInCustomDataMovesToItsComponent() {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        CompoundTag old = new CompoundTag();
        old.putInt("Damage", 5);
        old.putInt("other", 2);
        sword.set(DataComponents.CUSTOM_DATA, CustomData.of(old));

        assertEquals(5, ItemStackNbt.getOrCreateTag(sword).getInt("Damage"));
        assertEquals(5, sword.getDamageValue());
        assertEquals(java.util.Set.of("other"), sword.get(DataComponents.CUSTOM_DATA).copyTag().getAllKeys());
    }

    @Test
    void getTagOfADamagedStackStaysLive() {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(3);
        ItemStackNbt.getOrCreateTag(sword).putInt("a", 1);

        CompoundTag tag = ItemStackNbt.getTag(sword);
        assertEquals(3, tag.getInt("Damage"));
        tag.putInt("b", 2);
        tag.putInt("Damage", 9);

        assertEquals(2, sword.get(DataComponents.CUSTOM_DATA).copyTag().getInt("b"));
        assertEquals(9, sword.getDamageValue());
    }

    @Test
    void getTagOfANamedStackWritesTheModsKeysThrough() {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        ItemStackNbt.getOrCreateTag(sword).putInt("level", 1);
        sword.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Blade"));

        CompoundTag tag = ItemStackNbt.getTag(sword);
        assertTrue(tag.contains("display", net.minecraft.nbt.Tag.TAG_COMPOUND));
        assertTrue(tag.getCompound("display").contains("Name"));
        tag.putInt("level", tag.getInt("level") + 1);

        assertEquals(2, sword.get(DataComponents.CUSTOM_DATA).copyTag().getInt("level"));
        assertFalse(sword.get(DataComponents.CUSTOM_DATA).copyTag().contains("display"));
        assertEquals("Blade", sword.getHoverName().getString());
        assertTrue(tag.copy().contains("display"));
        assertTrue(tag.toString().contains("display"));
    }

    @Test
    void removingAShownKeyClearsItsComponent() {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        ItemStackNbt.getOrCreateTag(sword).putInt("level", 1);
        sword.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Blade"));
        sword.setDamageValue(4);

        ItemStackNbt.getTag(sword).remove("display");

        assertFalse(sword.has(DataComponents.CUSTOM_NAME));
        assertEquals(4, sword.getDamageValue());
        assertEquals(1, sword.get(DataComponents.CUSTOM_DATA).copyTag().getInt("level"));
    }

    /** 1.20.1 gave every damageable stack a tag ({Damage:0}): getTag is not null, and reading it leaves the stack as it was (it still stacks). */
    @Test
    void aFreshDamageableStackHasATagThatAReadDoesNotAdd() {
        ItemStack flask = new ItemStack(Items.IRON_SWORD);
        assertTrue(ItemStackNbt.hasTag(flask));
        CompoundTag tag = ItemStackNbt.getTag(flask);
        assertNotNull(tag);
        assertEquals(0, tag.getInt("Damage"));
        assertTrue(tag.contains("Damage"));
        assertTrue(tag.getList("effects", 10).isEmpty());
        assertNull(flask.get(DataComponents.CUSTOM_DATA));
        assertTrue(ItemStack.isSameItemSameComponents(flask, new ItemStack(Items.IRON_SWORD)));
    }

    /** A write of the mod's own key through that tag lands in the stack, and later writes through the same tag too, as into the 1.20.1 tag. */
    @Test
    void aWriteThroughTheDamageableStacksTagSticks() {
        ItemStack flask = new ItemStack(Items.IRON_SWORD);
        CompoundTag tag = ItemStackNbt.getTag(flask);
        tag.putString("owner", "a");
        assertNotNull(flask.get(DataComponents.CUSTOM_DATA));
        tag.putInt("uses", 3);
        assertEquals("a", ItemStackNbt.getTag(flask).getString("owner"));
        assertEquals(3, ItemStackNbt.getTag(flask).getInt("uses"));
        tag.putInt("Damage", 5);
        assertEquals(5, flask.getDamageValue());
        assertFalse(flask.get(DataComponents.CUSTOM_DATA).copyTag().contains("Damage"));
    }

    /** A damage write alone goes to the component and adds no custom data. */
    @Test
    void aDamageWriteAddsNoCustomData() {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        ItemStackNbt.getTag(sword).putInt("Damage", 2);
        assertEquals(2, sword.getDamageValue());
        assertNull(sword.get(DataComponents.CUSTOM_DATA));
    }

    @Test
    void aStackThatIsNotDamageableStillHasNoTag() {
        assertNull(ItemStackNbt.getTag(new ItemStack(Items.STONE)));
        assertFalse(ItemStackNbt.hasTag(new ItemStack(Items.STONE)));
    }

    @Test
    void theTagsOfStacksWithDifferentDamageDiffer() {
        ItemStack a = new ItemStack(Items.IRON_SWORD);
        ItemStack b = new ItemStack(Items.IRON_SWORD);
        ItemStackNbt.getOrCreateTag(a).putString("owner", "x");
        ItemStackNbt.getOrCreateTag(b).putString("owner", "x");
        a.set(DataComponents.DAMAGE, 5);
        CompoundTag tagA = ItemStackNbt.getTag(a);
        CompoundTag tagB = ItemStackNbt.getTag(b);

        assertFalse(tagA.equals(tagB));
        assertEquals(tagA, tagA.copy());
        assertEquals(tagA.copy(), ItemStackNbt.getTag(a).copy());
        b.set(DataComponents.DAMAGE, 5);
        assertEquals(tagA, ItemStackNbt.getTag(b));
        assertEquals(tagA.hashCode(), ItemStackNbt.getTag(b).hashCode());
    }

    @Test
    void aWrittenOrPrintedTagKeepsItsDamage() throws Exception {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        ItemStackNbt.getOrCreateTag(stack).putString("owner", "x");
        stack.set(DataComponents.DAMAGE, 7);
        CompoundTag tag = ItemStackNbt.getTag(stack);

        assertTrue(tag.toString().contains("Damage"), tag.toString());
        var bytes = new java.io.ByteArrayOutputStream();
        net.minecraft.nbt.NbtIo.write(tag, new java.io.DataOutputStream(bytes));
        CompoundTag read = net.minecraft.nbt.NbtIo.read(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())));
        assertEquals(7, read.getInt("Damage"));
        assertEquals("x", read.getString("owner"));
    }

    @Test
    void aWriteIntoTheShownDisplayTagRenamesTheStack() {
        ItemStack stack = new ItemStack(Items.STICK);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Old"));
        CompoundTag tag = ItemStackNbt.getTag(stack);
        assertNotNull(tag);
        tag.getCompound("display").putString("Name", "{\"text\":\"New\"}");
        assertEquals("New", stack.get(DataComponents.CUSTOM_NAME).getString());
    }

    @Test
    void aLoreLineAddedInPlaceReachesTheLoreComponent() {
        ItemStack stack = new ItemStack(Items.STICK);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Named"));
        CompoundTag tag = ItemStackNbt.getTag(stack);
        assertNotNull(tag);
        net.minecraft.nbt.ListTag lore = tag.getCompound("display").getList("Lore", net.minecraft.nbt.Tag.TAG_STRING);
        lore.add(net.minecraft.nbt.StringTag.valueOf("{\"text\":\"First\"}"));
        assertNotNull(stack.get(DataComponents.LORE));
        assertEquals("First", stack.get(DataComponents.LORE).lines().get(0).getString());
        lore.add(net.minecraft.nbt.StringTag.valueOf("{\"text\":\"Second\"}"));
        assertEquals(2, stack.get(DataComponents.LORE).lines().size());
        lore.remove(0);
        assertEquals("Second", stack.get(DataComponents.LORE).lines().get(0).getString());
    }

    /** ATM7: Corail Tombstone names its arrow from {@code PotionUtils.getCustomEffects(stack.getTag()).get(0)}; the effects it set live in the potion component. */
    @Test
    void theTagViewAnswersTheStacksPotionEffects() {
        ItemStack stack = new ItemStack(Items.TIPPED_ARROW);
        var effect = new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 200);
        org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyPotionUtils.setCustomEffects(stack, java.util.List.of(effect));
        ItemStackNbt.getOrCreateTag(stack).putBoolean("enchanted_arrow", true);
        CompoundTag tag = ItemStackNbt.getTag(stack);
        assertTrue(tag.getBoolean("enchanted_arrow"));
        var effects = org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyPotionUtils.getCustomEffects(tag);
        assertEquals(1, effects.size());
        assertEquals(net.minecraft.world.effect.MobEffects.GLOWING, effects.get(0).getEffect());
        // a plain tag (not a stack's view) still has only what it holds
        assertTrue(org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyPotionUtils.getCustomEffects(new CompoundTag()).isEmpty());
    }

    /** Tombstone's creative tab arrows (EffectHelper.createMagicArrows): effects, then the colour and the flag through getOrCreateTag, then a copy. */
    @Test
    void magicArrowsKeepTheirEffectsThroughTagWritesAndCopies() {
        ItemStack stack = new ItemStack(Items.TIPPED_ARROW, 8);
        var effect = new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 200, 0);
        org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyPotionUtils.setCustomEffects(stack, java.util.List.of(effect));
        ItemStackNbt.getOrCreateTag(stack).putInt("CustomPotionColor", 0xFF000000 | 0x1FCB5C);
        ItemStackNbt.getOrCreateTag(stack).putBoolean("enchanted_arrow", true);
        ItemStack copy = stack.copyWithCount(1);
        var round = ItemStackNbt.of(ItemStackNbt.save(copy, new CompoundTag()));
        for (ItemStack s : new ItemStack[] {stack, copy, round}) {
            CompoundTag tag = ItemStackNbt.getTag(s);
            assertTrue(tag.getBoolean("enchanted_arrow"));
            assertEquals(1, org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyPotionUtils.getCustomEffects(tag).size(), s.getComponentsPatch().toString());
        }
    }

    /** 1.20.1 kept a painting's, spawn egg's or armor stand's entity data as EntityTag; mods read it there (an ancient painting's tooltip). */
    @Test
    void entityDataIsTheEntityTag() {
        ItemStack painting = new ItemStack(Items.PAINTING);
        CompoundTag data = new CompoundTag();
        data.putString("id", "minecraft:painting");
        data.putString("variant", "minecraft:kebab");
        painting.set(DataComponents.ENTITY_DATA, CustomData.of(data));
        CompoundTag tag = ItemStackNbt.getTag(painting);
        assertNotNull(tag);
        assertEquals("minecraft:kebab", tag.getCompound("EntityTag").getString("variant"));
        assertNull(painting.get(DataComponents.CUSTOM_DATA));
    }

    @Test
    void anEntityTagWrittenWithoutIdTakesTheItemsEntity() {
        // the 1.20.1 painting idiom: setTag({EntityTag:{variant:...}}), no id; 1.21.1's entity data needs one
        ItemStack painting = new ItemStack(Items.PAINTING);
        CompoundTag entity = new CompoundTag();
        entity.putString("variant", "minecraft:kebab");
        CompoundTag root = new CompoundTag();
        root.put("EntityTag", entity);
        ItemStackNbt.setTag(painting, root);
        CompoundTag data = painting.get(DataComponents.ENTITY_DATA).copyTag();
        assertEquals("minecraft:painting", data.getString("id"));
        assertEquals("minecraft:kebab", data.getString("variant"));
        // an item that places no entity keeps it as its own data
        ItemStack stick = new ItemStack(Items.STICK);
        CompoundTag stickRoot = new CompoundTag();
        stickRoot.put("EntityTag", entity.copy());
        ItemStackNbt.setTag(stick, stickRoot);
        assertNull(stick.get(DataComponents.ENTITY_DATA));
        assertTrue(stick.get(DataComponents.CUSTOM_DATA).copyTag().contains("EntityTag"));
    }

    /** An item a mod made but never registered (PneumaticCraft's Amadron trades held one): written the 1.16 way, not through 1.21.1's codec. */
    @Test
    void anUnregisteredItemIsKnown() throws Exception {
        var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        var item = (net.minecraft.world.item.Item) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(net.minecraft.world.item.Item.class);
        assertFalse(ItemStackNbt.registered(item));
        assertTrue(ItemStackNbt.registered(Items.STONE));
    }

    private static ItemStack filledBox() {
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        java.util.List<ItemStack> slots = new java.util.ArrayList<>();
        slots.add(new ItemStack(Items.DIAMOND, 5));
        slots.add(new ItemStack(Items.APPLE, 3));
        box.set(DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(slots));
        return box;
    }

    @Test
    void aContainerItemsContentsReadAsBlockEntityTagItems() {
        // 1.20.1 kept a shulker box's contents in BlockEntityTag.Items (tooltip and preview mods read them there); 1.21.1 in the container component
        ItemStack box = filledBox();
        CompoundTag be = ItemStackNbt.getTagElement(box, "BlockEntityTag");
        assertNotNull(be);
        net.minecraft.nbt.ListTag items = be.getList("Items", net.minecraft.nbt.Tag.TAG_COMPOUND);
        assertEquals(2, items.size());
        assertEquals(0, items.getCompound(0).getByte("Slot"));
        assertEquals(1, items.getCompound(1).getInt("Slot"));
        ItemStack first = ItemStackNbt.of(items.getCompound(0));
        assertEquals(Items.DIAMOND, first.getItem());
        assertEquals(5, first.getCount());
        assertEquals(3, ItemStackNbt.of(items.getCompound(1)).getCount());
        // BlockItem.getBlockEntityData(stack) reads the same
        assertEquals(2, org.kylebeep.legacyconnector.v1_20_1.migrate.MiddleCompat.getBlockEntityData(box)
                .getList("Items", net.minecraft.nbt.Tag.TAG_COMPOUND).size());
        // a read changes nothing
        assertNull(box.get(DataComponents.BLOCK_ENTITY_DATA));
        assertNull(box.get(DataComponents.CUSTOM_DATA));
        // an empty box has no BlockEntityTag, as in 1.20.1
        assertNull(ItemStackNbt.getTagElement(new ItemStack(Items.SHULKER_BOX), "BlockEntityTag"));
    }

    @Test
    void blockEntityTagItemsWrittenByAModFillTheContainer() {
        // the 1.20.1 idiom: setTag({BlockEntityTag:{Items:[{Slot:4b, id:..., Count:7b}]}})
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        net.minecraft.nbt.ListTag items = new net.minecraft.nbt.ListTag();
        CompoundTag entry = new CompoundTag();
        entry.putByte("Slot", (byte) 4);
        entry.putString("id", "minecraft:emerald");
        entry.putByte("Count", (byte) 7);
        items.add(entry);
        CompoundTag be = new CompoundTag();
        be.put("Items", items);
        CompoundTag root = new CompoundTag();
        root.put("BlockEntityTag", be);
        ItemStackNbt.setTag(box, root);
        net.minecraft.core.NonNullList<ItemStack> slots = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);
        box.get(DataComponents.CONTAINER).copyInto(slots);
        assertEquals(Items.EMERALD, slots.get(4).getItem());
        assertEquals(7, slots.get(4).getCount());
        assertNull(box.get(DataComponents.BLOCK_ENTITY_DATA), "nothing but the contents: no block entity data");
        assertTrue(box.get(DataComponents.CUSTOM_DATA) == null || !box.get(DataComponents.CUSTOM_DATA).copyTag().contains("BlockEntityTag"));
    }

    @Test
    void removingTheShownContentsEmptiesTheBox() {
        ItemStack box = filledBox();
        ItemStackNbt.getTag(box).remove("BlockEntityTag");
        assertNull(ItemStackNbt.getTagElement(box, "BlockEntityTag"));
        net.minecraft.core.NonNullList<ItemStack> slots = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);
        box.getOrDefault(DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.EMPTY).copyInto(slots);
        assertTrue(slots.stream().allMatch(ItemStack::isEmpty));
    }
}
