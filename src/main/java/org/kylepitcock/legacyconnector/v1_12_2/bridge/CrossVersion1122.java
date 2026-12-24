package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.core.crossversion.CrossImc;
import org.kylepitcock.legacyconnector.core.crossversion.CrossOreDict;
import org.kylepitcock.legacyconnector.core.crossversion.CrossVersion;

/** The 1.12.2 family's game objects for {@link CrossVersion}. */
public final class CrossVersion1122 {
    private static final String F = "1.12.2";

    private CrossVersion1122() {}

    public static void install() {
        materials();
        CrossVersion.registerEvents(F, new CrossVersion.Events() {
            @Override
            public Class<?> base() {
                return legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event.class;
            }

            @Override
            public boolean post(Object event) {
                return legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge.EVENT_BUS.post((legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event) event);
            }

            @Override
            public Object carrier(Object foreign, java.util.function.Predicate<Object> home) {
                return new CrossEvent1122(foreign, home);
            }
        });
        CrossVersion.register(F, "dispenser", legacyconnector.v1_12_2.net.minecraft.dispenser.IBehaviorDispenseItem.class,
                net.minecraft.core.dispenser.DispenseItemBehavior.class,
                o -> o instanceof Dispensers1122.ModernBehavior m ? m.modern
                        : legacyconnector.v1_12_2.net.minecraft.dispenser.IBehaviorDispenseItem.mcc$modern((legacyconnector.v1_12_2.net.minecraft.dispenser.IBehaviorDispenseItem) o),
                o -> new Dispensers1122.ModernBehavior((net.minecraft.core.dispenser.DispenseItemBehavior) o));
        CrossVersion.registerView(F, "block", HybridBlock1122::new);
        CrossVersion.registerView(F, "tileentity", HybridTile1122::new);
        CrossVersion.register(F, "itemstack", legacyconnector.v1_12_2.net.minecraft.item.ItemStack.class, net.minecraft.world.item.ItemStack.class,
                o -> Stacks1122.toModern((legacyconnector.v1_12_2.net.minecraft.item.ItemStack) o),
                o -> Stacks1122.fromModern(modernStack(o)));
        CrossVersion.register(F, "item", legacyconnector.v1_12_2.net.minecraft.item.Item.class, net.minecraft.world.item.Item.class,
                o -> Stacks1122.toModern(new legacyconnector.v1_12_2.net.minecraft.item.ItemStack((legacyconnector.v1_12_2.net.minecraft.item.Item) o)).getItem(),
                o -> Stacks1122.fromModern(modernStack(o)).getItem());
        CrossVersion.register(F, "block", legacyconnector.v1_12_2.net.minecraft.block.Block.class, net.minecraft.world.level.block.Block.class,
                o -> BlockBridge1122.modern((legacyconnector.v1_12_2.net.minecraft.block.Block) o),
                o -> StatesBridge1122.toLegacy(state(o)).getBlock());
        CrossVersion.register(F, "blockstate", legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState.class, BlockState.class,
                o -> StatesBridge1122.toModern((legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState) o),
                o -> StatesBridge1122.toLegacy(state(o)));
        CrossVersion.register(F, "world", legacyconnector.v1_12_2.net.minecraft.world.World.class, net.minecraft.world.level.Level.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.world.World) o).mcc$levelObject(),
                o -> WorldBridge1122.wrap((LevelAccessor) o));
        CrossVersion.register(F, "entity", legacyconnector.v1_12_2.net.minecraft.entity.Entity.class, net.minecraft.world.entity.Entity.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.entity.Entity) o).mcc$entity,
                o -> EntityBridge1122.wrap((net.minecraft.world.entity.Entity) o));
        // a thrown entity: 1.12.2 Botania's lenses take the burst as an EntityThrowable, also a 1.7.10 Botania burst (EntityBridge1122.throwable)
        CrossVersion.register(F, "throwable", legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityThrowable.class, net.minecraft.world.entity.Entity.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.entity.Entity) o).mcc$entity,
                o -> EntityBridge1122.throwable((net.minecraft.world.entity.Entity) o));
        CrossVersion.register(F, "nbt", legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound.class, net.minecraft.nbt.CompoundTag.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound) o).mcc$modern(),
                o -> new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound((net.minecraft.nbt.CompoundTag) o));
        CrossVersion.register(F, "fluidstack", legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack.class, net.minecraftforge.fluids.FluidStack.class,
                o -> FluidBridge1122.toModern((legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack) o),
                o -> FluidBridge1122.fromModern((net.minecraftforge.fluids.FluidStack) o));
        CrossVersion.register(F, "tileentity", legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity.class, net.minecraft.world.level.block.entity.BlockEntity.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity) o).mcc$host,
                o -> {
                    var be = (net.minecraft.world.level.block.entity.BlockEntity) o;
                    return TileViews1122.view(be.getLevel() == null ? null : WorldBridge1122.wrap(be.getLevel()), be);
                });
        CrossVersion.registerStates(F, new CrossVersion.States() {
            @Override
            public int meta(Object modernState) {
                var s = StatesBridge1122.toLegacy((BlockState) modernState);
                return s.getBlock().getMetaFromState(s) & 15;
            }

            @Override
            public Object modern(Object block, int meta) {
                return StatesBridge1122.toModern(((legacyconnector.v1_12_2.net.minecraft.block.Block) block).getStateFromMeta(meta));
            }

            @Override
            public boolean owns(net.minecraft.world.level.block.Block modern) {
                return modern instanceof org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122Block;
            }
        });
        // 1.11 and later code never passes or returns null for these
        CrossVersion.registerEmpty(legacyconnector.v1_12_2.net.minecraft.item.ItemStack.class, () -> legacyconnector.v1_12_2.net.minecraft.item.ItemStack.EMPTY);
        CrossVersion.registerEmpty(legacyconnector.v1_12_2.net.minecraft.util.EnumHand.class, () -> legacyconnector.v1_12_2.net.minecraft.util.EnumHand.MAIN_HAND);
        installMoved();
        installShared();
    }

    /** Types 1.8 moved, renamed or split; they meet their 1.7.10 predecessors in the modern type. */
    private static void installMoved() {
        CrossVersion.register(F, "blockpos", legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.class, net.minecraft.core.BlockPos.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos) o).mcc$modern(),
                o -> legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.mcc$of((net.minecraft.core.BlockPos) o));
        CrossVersion.register(F, "vec3", legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d.class, net.minecraft.world.phys.Vec3.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d) o).mcc$modern(),
                o -> legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d.mcc$of((net.minecraft.world.phys.Vec3) o));
        CrossVersion.register(F, "aabb", legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB.class, net.minecraft.world.phys.AABB.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB) o).mcc$modern(),
                o -> legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB.mcc$of((net.minecraft.world.phys.AABB) o));
        CrossVersion.register(F, "facing", legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.class, net.minecraft.core.Direction.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.util.EnumFacing) o).mcc$modern(),
                o -> legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.mcc$of((net.minecraft.core.Direction) o));
        CrossVersion.register(F, "hand", legacyconnector.v1_12_2.net.minecraft.util.EnumHand.class, net.minecraft.world.InteractionHand.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.util.EnumHand) o).mcc$modern(),
                o -> legacyconnector.v1_12_2.net.minecraft.util.EnumHand.mcc$of((net.minecraft.world.InteractionHand) o));
        CrossVersion.register(F, "location", legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation.class, net.minecraft.resources.ResourceLocation.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation) o).mcc$modern(),
                o -> {
                    var r = (net.minecraft.resources.ResourceLocation) o;
                    return new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation(r.getNamespace(), r.getPath());
                });
        CrossVersion.register(F, "potioneffect", legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect.class, net.minecraft.world.effect.MobEffectInstance.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect) o).mcc$toModern(),
                o -> legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect.mcc$fromModern((net.minecraft.world.effect.MobEffectInstance) o));
        CrossVersion.register(F, "hit", legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult.class, net.minecraft.world.phys.HitResult.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult) o).mcc$modern(),
                o -> legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult.mcc$of((net.minecraft.world.phys.HitResult) o));
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) Client.install();
    }

    /** Sprites exist only where there is an atlas. */
    private static final class Client {
        static void install() {
            CrossVersion.register(F, "sprite", legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite.class,
                    net.minecraft.client.renderer.texture.TextureAtlasSprite.class,
                    o -> ((legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite) o).mcc$modern(),
                    o -> {
                        var modern = (net.minecraft.client.renderer.texture.TextureAtlasSprite) o;
                        var s = new legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite(modern.contents().name().toString());
                        s.mcc$sync(modern);
                        return s;
                    });
        }
    }

    // ---- shared ore dictionary (CrossOreDict) and inter-mod messages (CrossImc) ----

    private static final int WILDCARD = legacyconnector.v1_12_2.net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE;

    private static void installShared() {
        CrossOreDict.register(F, () -> org.kylepitcock.legacyconnector.core.LegacyMods.hasFamily(F), legacyconnector.v1_12_2.net.minecraftforge.oredict.OreDictionary::mcc$registrations, o -> {
            var s = (legacyconnector.v1_12_2.net.minecraft.item.ItemStack) o;
            if (s.isEmpty()) return null;
            boolean wildcard = s.getMetadata() == WILDCARD;
            return new CrossOreDict.Entry(Stacks1122.toModern(wildcard ? new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(s.getItem(), 1, 0) : s), wildcard);
        });
        CrossImc.register(F, legacyconnector.v1_12_2.net.minecraftforge.fml.common.event.FMLInterModComms::mcc$receive);
    }

    /** Adds what other versions registered under {@code name} to a 1.12.2 lookup result (as 1.12.2 stacks, none twice). */
    public static void addForeignOres(String name, java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> out) {
        if (name == null || !CrossOreDict.shared(F)) return;
        var entries = CrossOreDict.foreign(F, name);
        if (entries.isEmpty()) return;
        java.util.Set<Object> have = new java.util.HashSet<>();
        for (var s : out) if (s != null && !s.isEmpty()) have.add(java.util.List.of(s.getItem(), s.getMetadata()));
        for (var e : entries) {
            var s = Stacks1122.fromModern(e.stack().copy());
            if (s == null || s.isEmpty()) continue;
            if (e.wildcard()) s = new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(s.getItem(), 1, WILDCARD);
            if (have.add(java.util.List.of(s.getItem(), s.getMetadata()))) out.add(s);
        }
    }

    /** The names other versions registered the item of a 1.12.2 stack under. */
    public static java.util.Set<String> foreignOreNames(legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
        if (stack == null || stack.isEmpty() || !CrossOreDict.shared(F)) return java.util.Set.of();
        var modern = Stacks1122.toModern(stack.getMetadata() == WILDCARD ? new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(stack.getItem(), 1, 0) : stack);
        return modern.isEmpty() ? java.util.Set.of() : CrossOreDict.foreignNamesOf(F, modern.getItem());
    }

    /** The names other versions registered. */
    public static java.util.Set<String> foreignOreNames() {
        return CrossOreDict.shared(F) ? CrossOreDict.foreignNames(F) : java.util.Set.of();
    }

    static net.minecraft.world.item.ItemStack modernStack(Object o) {
        if (o instanceof net.minecraft.world.item.ItemStack s) return s;
        if (o instanceof net.minecraft.world.level.ItemLike i) return new net.minecraft.world.item.ItemStack(i);
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    static BlockState state(Object o) {
        if (o instanceof BlockState s) return s;
        return ((net.minecraft.world.level.block.Block) o).defaultBlockState();
    }

    // ---- tool and armor materials, rarities (CrossMaterials) ----

    private static final int[] MCC_ARMOR_BASE = {13, 15, 16, 11}; // 1.12's per-piece base durability, feet first

    private static void materials() {
        CrossVersion.register(F, "toolmaterial", legacyconnector.v1_12_2.net.minecraft.item.Item.ToolMaterial.class,
                org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.Tool.class,
                o -> {
                    var m = (legacyconnector.v1_12_2.net.minecraft.item.Item.ToolMaterial) o;
                    var repair = m.getRepairItemStack();
                    return new org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.Tool(
                            org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.origin(m), m.name(), m.getHarvestLevel(), m.getMaxUses(),
                            m.getEfficiency(), m.getAttackDamage(), m.getEnchantability(),
                            repair == null || repair.isEmpty() ? null : CrossVersion.modern(repair.getItem()));
                },
                o -> {
                    var t = (org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.Tool) o;
                    var m = (legacyconnector.v1_12_2.net.minecraft.item.Item.ToolMaterial) org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.in(F,
                            t.origin(),
                            () -> org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.byName(
                                    legacyconnector.v1_12_2.net.minecraft.item.Item.ToolMaterial.values(), x -> x.name(), t.name()),
                            () -> legacyconnector.v1_12_2.net.minecraftforge.common.util.EnumHelper.addToolMaterial(t.name(), t.harvestLevel(), t.maxUses(),
                                    t.efficiency(), t.damage(), t.enchantability()));
                    if (m != null && t.repairItem() != null && (m.getRepairItemStack() == null || m.getRepairItemStack().isEmpty())) {
                        var item = repairItem(t.repairItem());
                        if (item != null) m.setRepairItem(new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(item));
                    }
                    return m;
                });
        CrossVersion.register(F, "armormaterial", legacyconnector.v1_12_2.net.minecraft.item.ItemArmor.ArmorMaterial.class,
                org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.Armor.class,
                o -> {
                    var m = (legacyconnector.v1_12_2.net.minecraft.item.ItemArmor.ArmorMaterial) o;
                    var slots = new legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot[] {
                            legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.HEAD, legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.CHEST,
                            legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.LEGS, legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.FEET};
                    int[] reduction = new int[4];
                    for (int i = 0; i < 4; i++) reduction[i] = m.getDamageReductionAmount(slots[i]);
                    var repair = m.getRepairItemStack();
                    return new org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.Armor(
                            org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.origin(m), m.name(),
                            m.getDurability(legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.FEET) / MCC_ARMOR_BASE[0], reduction,
                            m.getEnchantability(), m.getToughness(), repair == null || repair.isEmpty() ? null : CrossVersion.modern(repair.getItem()));
                },
                o -> {
                    var a = (org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.Armor) o;
                    var m = (legacyconnector.v1_12_2.net.minecraft.item.ItemArmor.ArmorMaterial) org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.in(F,
                            a.origin(),
                            () -> org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.byName(
                                    legacyconnector.v1_12_2.net.minecraft.item.ItemArmor.ArmorMaterial.values(), x -> x.name(), a.name()),
                            () -> {
                                int[] h = a.reductionHeadFirst();
                                int[] feetFirst = {h[3], h[2], h[1], h[0]}; // 1.12 orders by slot index (feet, legs, chest, head)
                                return legacyconnector.v1_12_2.net.minecraftforge.common.util.EnumHelper.addArmorMaterial(a.name(),
                                        a.name().toLowerCase(java.util.Locale.ROOT), a.durabilityFactor(), feetFirst, a.enchantability(),
                                        legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ITEM_ARMOR_EQUIP_GENERIC, a.toughness());
                            });
                    if (m != null && a.repairItem() != null && (m.getRepairItemStack() == null || m.getRepairItemStack().isEmpty())) {
                        var item = repairItem(a.repairItem());
                        if (item != null) m.setRepairItem(new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(item));
                    }
                    return m;
                });
        CrossVersion.register(F, "rarity", legacyconnector.v1_12_2.net.minecraft.item.EnumRarity.class,
                org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.Rarity.class,
                o -> {
                    var r = (legacyconnector.v1_12_2.net.minecraft.item.EnumRarity) o;
                    return new org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.Rarity(
                            org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.origin(r), r.name(), r.color == null ? "WHITE" : r.color.name(),
                            r.rarityName);
                },
                o -> {
                    var r = (org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.Rarity) o;
                    return org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.in(F, r.origin(),
                            () -> org.kylepitcock.legacyconnector.core.crossversion.CrossMaterials.byName(
                                    legacyconnector.v1_12_2.net.minecraft.item.EnumRarity.values(), x -> x.name(), r.name()),
                            () -> legacyconnector.v1_12_2.net.minecraftforge.common.util.EnumHelper.addRarity(r.name(), formatting(r.formatting()), r.displayName()));
                });
    }

    private static legacyconnector.v1_12_2.net.minecraft.item.Item repairItem(Object modernItem) {
        try {
            return (legacyconnector.v1_12_2.net.minecraft.item.Item) CrossVersion.convert(modernItem, legacyconnector.v1_12_2.net.minecraft.item.Item.class);
        } catch (RuntimeException e) {
            return null; // an item this version has no form of: the material has no repair item here
        }
    }

    private static legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting formatting(String name) {
        try {
            return legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting.valueOf(name);
        } catch (RuntimeException e) {
            return legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting.WHITE;
        }
    }

    /** A 1.12.2 item by registry name at a meta as its modern item, or null (declared version bridges bind to these). */
    public static net.minecraft.world.item.Item bridgeItem(String namespace, String path, int meta) {
        var item = Registries1122.ITEMS.getValue(new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation(namespace, path));
        if (item == null) return null;
        java.util.Map<Integer, net.minecraft.world.item.Item> variants = ItemBridge1122.variants(item);
        if (variants != null && !variants.isEmpty()) return variants.get(meta);
        return meta == 0 ? ItemBridge1122.modern(item, 0) : null;
    }

    /**
     * A modern stack's 1.12.2 {@code namespace:path:meta}, the name 1.12.2 mods' data look it up by, or null. Another version's item gets its
     * 1.12.2 stand-in, which joins the 1.12.2 registry here so the name resolves.
     */
    public static String itemName(net.minecraft.world.item.ItemStack modern) {
        if (modern == null || modern.isEmpty()) return null;
        var stack = Stacks1122.fromModern(modern);
        if (stack == null || stack.isEmpty()) return null;
        if (Registries1122.ITEMS.getID(stack.getItem()) < 0) return null;
        var name = stack.getItem().getRegistryName();
        return name == null ? null : name.getNamespace() + ":" + name.getResourcePath() + ":" + stack.getMetadata();
    }
}
