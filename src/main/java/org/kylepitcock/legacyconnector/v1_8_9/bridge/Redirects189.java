package org.kylepitcock.legacyconnector.v1_8_9.bridge;

import java.lang.reflect.Constructor;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.DataWatcher;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemBlock;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.ActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.SoundCategory;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingHurtEvent;
import legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistry;
import org.kylepitcock.legacyconnector.v1_11_2.bridge.Redirects1112;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What a Minecraft 1.8.9 mod calls that the 1.12.2 shim does not have, and what the rows of {@code forward/1.8.9/call-redirects.tsv} point at (the
 * loader's {@code ForwardRedirects} rewrites the mod's bytecode; see docs/wiki/Legacy-1.8.9.md). The 1.11.2 helpers (registration, recipes) are reused.
 *
 * <p>1.8.9 registered blocks and items by name in preInit ({@code GameRegistry.registerBlock}), played sounds by their string name and read the held item
 * through {@code getCurrentEquippedItem}. Here the name goes through the typed registry like a registry event handler would, and the sound name becomes a
 * {@link SoundEvent}: a vanilla name through the table below, anything else (a mod's {@code modid:name}) as an event of that location.</p>
 */
public final class Redirects189 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.8.9");

    private Redirects189() {}

    // ------------------------------------------------------------------ results of bridged hooks (called from the loader's bridge methods)

    /** The answer for the off hand, where the 1.8 hook is not run: kind 0 an {@code ActionResult<ItemStack>} that passes, 1 an {@code EnumActionResult.PASS}. */
    public static Object handPass(Object player, Object hand, int kind) {
        if (kind == 1) return EnumActionResult.PASS;
        EntityPlayer p = (EntityPlayer) player;
        return new ActionResult<ItemStack>(EnumActionResult.PASS, p.getHeldItem((EnumHand) hand));
    }

    /** {@code Item.onItemUse}'s boolean: used the item or not. */
    public static Object actionResult(boolean used) {
        return used ? EnumActionResult.SUCCESS : EnumActionResult.PASS;
    }

    /** {@code Item.onItemRightClick}'s stack: the new held stack (null meant nothing held). A different stack replaces the held one and counts as used. */
    public static Object rightClickResult(Object result, Object player, Object hand) {
        EntityPlayer p = (EntityPlayer) player;
        EnumHand h = (EnumHand) hand;
        ItemStack held = p.getHeldItem(h);
        ItemStack r = result == null ? ItemStack.EMPTY : (ItemStack) result;
        if (r == held) return new ActionResult<ItemStack>(EnumActionResult.PASS, r);
        p.setHeldItem(h, r);
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, r);
    }

    /** A mob sound hook's name as the event ({@code null} stays {@code null}: no sound). */
    public static Object soundOf(Object name) {
        return name == null ? null : sound((String) name);
    }

    // ------------------------------------------------------------------ fields that became methods or objects

    private static final java.util.Map<Entity, DataWatcher> WATCHERS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** {@code entity.dataWatcher}: one facade per entity over its data manager. */
    public static DataWatcher dataWatcher(Entity entity) {
        return entity == null ? null : WATCHERS.computeIfAbsent(entity, DataWatcher::new);
    }

    /** {@code PlayerInteractEvent.action}, computed from the 1.12 subclass. */
    public static PlayerInteractEvent.Action interactAction(PlayerInteractEvent event) {
        if (event instanceof PlayerInteractEvent.RightClickBlock) return PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK;
        if (event instanceof PlayerInteractEvent.LeftClickBlock) return PlayerInteractEvent.Action.LEFT_CLICK_BLOCK;
        return PlayerInteractEvent.Action.RIGHT_CLICK_AIR;
    }

    /** {@code LivingHurtEvent.ammount = x} (1.8 had a public field). */
    public static void setAmmount(LivingHurtEvent event, float amount) {
        event.setAmount(amount);
    }

    // ------------------------------------------------------------------ sounds

    /** The event of a 1.8 sound name ("random.click", "modid:name"). */
    public static SoundEvent sound(String name) {
        if (name == null) return null;
        ResourceLocation id = new ResourceLocation(SoundNames189.modern(name));
        SoundEvent known = SoundEvent.REGISTRY.getObject(id);
        return known != null ? known : new SoundEvent(id);
    }

    /** {@code World.playSoundAtEntity(entity, name, volume, pitch)}. */
    public static void playSoundAtEntity(Object receiver, Entity entity, String name, float volume, float pitch) {
        World world = (World) receiver;
        SoundEvent event = sound(name);
        if (event == null || entity == null) return;
        world.playSound((EntityPlayer) null, entity.mcc$x(), entity.mcc$y(), entity.mcc$z(), event, SoundCategory.NEUTRAL, volume, pitch);
    }

    /** {@code World.playSoundEffect(x, y, z, name, volume, pitch)}. */
    public static void playSoundEffect(Object receiver, double x, double y, double z, String name, float volume, float pitch) {
        SoundEvent event = sound(name);
        if (event == null) return;
        World world = (World) receiver;
        world.playSound((EntityPlayer) null, x, y, z, event, SoundCategory.BLOCKS, volume, pitch);
    }

    /** {@code EntityPlayer.playSound(name, volume, pitch)} (1.8 took a string). */
    public static void playSound(Object receiver, String name, float volume, float pitch) {
        Entity entity = (Entity) receiver;
        SoundEvent event = sound(name);
        if (event == null || entity == null || entity.mcc$world() == null) return;
        entity.mcc$world().playSound((EntityPlayer) null, entity.mcc$x(), entity.mcc$y(), entity.mcc$z(), event, SoundCategory.NEUTRAL, volume, pitch);
    }

    // ------------------------------------------------------------------ hands and equipment

    /** {@code item.getSubItems(item, tab, list)} of 1.8 to 1.10 (a plain list): what 1.11 and later put into a {@code NonNullList}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void getSubItems(Object receiver, Item item, legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs tab, java.util.List list) {
        legacyconnector.v1_12_2.net.minecraft.util.NonNullList<ItemStack> out = legacyconnector.v1_12_2.net.minecraft.util.NonNullList.create();
        ((Item) receiver).mcc$subItemsAnyTab(tab, out);
        list.addAll(out);
    }

    /** {@code block.getSubBlocks(item, tab, list)} of 1.8 to 1.10, see {@link #getSubItems}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void getSubBlocks(Object receiver, Item item, legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs tab, java.util.List list) {
        legacyconnector.v1_12_2.net.minecraft.util.NonNullList<ItemStack> out = legacyconnector.v1_12_2.net.minecraft.util.NonNullList.create();
        ((Block) receiver).getSubBlocks(tab, out);
        list.addAll(out);
    }

    /** 1.8's armor type (0 helmet to 3 boots) as the equipment slot. */
    public static EntityEquipmentSlot armorSlot(int armorType) {
        return switch (armorType) {
            case 0 -> EntityEquipmentSlot.HEAD;
            case 1 -> EntityEquipmentSlot.CHEST;
            case 2 -> EntityEquipmentSlot.LEGS;
            default -> EntityEquipmentSlot.FEET;
        };
    }

    /** {@code BiomeGenBase.getBiomeGenArray()}: the biomes by numeric id (null where none). */
    public static legacyconnector.v1_12_2.net.minecraft.world.biome.Biome[] getBiomeGenArray() {
        return legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.mcc$biomeArray();
    }

    /** {@code biome.biomeID = id}: claims the numeric id (see Biome.mcc$claimId). */
    public static void setBiomeId(legacyconnector.v1_12_2.net.minecraft.world.biome.Biome biome, int id) {
        legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.mcc$claimId(biome, id);
    }

    /** {@code block.getRegistryName()} / {@code item.getRegistryName()} of 1.8 answered a String ("modid:name"). */
    public static String registryName(Object entry) {
        legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry<?> e = (legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry<?>) entry;
        ResourceLocation name = e.getRegistryName();
        return name == null ? null : name.toString();
    }

    /** {@code enchantment.effectId}. */
    public static int enchantmentId(legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment enchantment) {
        return legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment.getEnchantmentID(enchantment);
    }

    /** {@code potion.id}. */
    public static int potionId(legacyconnector.v1_12_2.net.minecraft.potion.Potion potion) {
        return legacyconnector.v1_12_2.net.minecraft.potion.Potion.getIdFromPotion(potion);
    }

    /** {@code new PotionEffect(id, ...)}: the potion of a numeric id. */
    public static legacyconnector.v1_12_2.net.minecraft.potion.Potion potionById(int id) {
        return legacyconnector.v1_12_2.net.minecraft.potion.Potion.getPotionById(id);
    }

    /** 1.8 potion metadata, by the low four bits: the effect id, the base duration in ticks, the extended one, the tier II one (0: none, instant). */
    private static final int[][] POTION_DATA18 = new int[16][];
    static {
        POTION_DATA18[1] = new int[] {10, 900, 1800, 450};
        POTION_DATA18[2] = new int[] {1, 3600, 9600, 1800};
        POTION_DATA18[3] = new int[] {12, 3600, 9600, 0};
        POTION_DATA18[4] = new int[] {19, 900, 1800, 432};
        POTION_DATA18[5] = new int[] {6, 0, 0, 0};
        POTION_DATA18[6] = new int[] {16, 3600, 9600, 0};
        POTION_DATA18[8] = new int[] {18, 1800, 4800, 0};
        POTION_DATA18[9] = new int[] {5, 3600, 9600, 1800};
        POTION_DATA18[10] = new int[] {2, 1800, 4800, 0};
        POTION_DATA18[11] = new int[] {8, 3600, 9600, 1800};
        POTION_DATA18[12] = new int[] {7, 0, 0, 0};
        POTION_DATA18[13] = new int[] {13, 3600, 9600, 0};
        POTION_DATA18[14] = new int[] {14, 3600, 9600, 0};
    }

    /**
     * {@code PotionHelper.getPotionEffects(int meta, boolean)}: the effects of a 1.8 potion's damage value (bits 0-3 the effect, bit 5 tier II,
     * bit 6 extended). Null for water and the bottles that carry no effect, as in 1.8.
     */
    public static java.util.List<legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect> potionEffects(int meta, boolean ignored) {
        int[] d = POTION_DATA18[meta & 15];
        if (d == null) return null;
        var potion = legacyconnector.v1_12_2.net.minecraft.potion.Potion.getPotionById(d[0]);
        if (potion == null) return null;
        boolean tier2 = (meta & 32) != 0 && d[3] > 0 || (meta & 32) != 0 && d[1] == 0;
        int amp = (meta & 32) != 0 ? 1 : 0;
        int duration = d[1] == 0 ? 1 : (meta & 64) != 0 ? d[2] : tier2 ? d[3] : d[1];
        java.util.List<legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect> out = new java.util.ArrayList<>();
        out.add(new legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect(potion, duration, amp));
        return out;
    }

    /**
     * {@code stack.getMetadata()} / {@code getItemDamage()} of 1.8: a vanilla potion carried its kind in the damage value (8193 regeneration,
     * 8225 its tier II, 8257 its extended form); the modern potion keeps it in its contents, so the value is rebuilt from them.
     */
    public static int itemMeta(Object receiver) {
        return itemMeta(receiver, "getMetadata");
    }

    /** {@code getItemDamage()} of any shim type (see {@link #itemMeta(Object)}). */
    public static int itemDamage(Object receiver) {
        return itemMeta(receiver, "getItemDamage");
    }

    /** The rewritten calls name the method on every shim type (a block's EnumType has getMetadata too): other receivers answer as they did. */
    private static int itemMeta(Object receiver, String method) {
        if (!(receiver instanceof ItemStack stack)) {
            try {
                return (Integer) receiver.getClass().getMethod(method).invoke(receiver);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        int damage = stack.getItemDamage();
        if (damage != 0 || stack.isEmpty() || stack.getItem() == null
                || stack.getItem().mcc$vanillaModern != net.minecraft.world.item.Items.POTION) return damage;
        try {
            var contents = legacyconnector.v1_12_2.net.minecraft.item.ItemStack.class.isInstance(stack)
                    ? org.kylepitcock.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(stack).get(net.minecraft.core.component.DataComponents.POTION_CONTENTS) : null;
            if (contents == null || contents.potion().isEmpty()) return 0;
            var key = contents.potion().get().unwrapKey();
            if (key.isEmpty()) return 0;
            String name = key.get().location().getPath();
            int flags = 0;
            if (name.startsWith("long_")) { flags = 64; name = name.substring(5); }
            else if (name.startsWith("strong_")) { flags = 32; name = name.substring(7); }
            return switch (name) {
                case "awkward" -> 16;
                case "thick" -> 32;
                case "mundane" -> 64;
                case "regeneration" -> 8192 | 1 | flags;
                case "swiftness" -> 8192 | 2 | flags;
                case "fire_resistance" -> 8192 | 3 | flags;
                case "poison" -> 8192 | 4 | flags;
                case "healing" -> 8192 | 5 | flags;
                case "night_vision" -> 8192 | 6 | flags;
                case "weakness" -> 8192 | 8 | flags;
                case "strength" -> 8192 | 9 | flags;
                case "slowness" -> 8192 | 10 | flags;
                case "leaping" -> 8192 | 11 | flags;
                case "harming" -> 8192 | 12 | flags;
                case "water_breathing" -> 8192 | 13 | flags;
                case "invisibility" -> 8192 | 14 | flags;
                default -> 0;
            };
        } catch (RuntimeException | LinkageError e) {
            return 0;
        }
    }

    /** {@code biome.biomeID} (a static read of the field in 1.8, here by the instance): the registry id. */
    public static int biomeId(legacyconnector.v1_12_2.net.minecraft.world.biome.Biome biome) {
        return legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.getIdForBiome(biome);
    }

    /** {@code EntityPlayer.swingItem()}. */
    public static void swingItem(Object receiver) {
        ((EntityLivingBase) receiver).swingArm(EnumHand.MAIN_HAND);
    }

    /** {@code EntityLivingBase.getEquipmentInSlot(i)}: 0 is the held item, 1 to 4 boots to helmet. */
    public static ItemStack getEquipmentInSlot(Object receiver, int slot) {
        EntityLivingBase entity = (EntityLivingBase) receiver;
        return switch (slot) {
            case 0 -> entity.getHeldItemMainhand();
            case 1 -> entity.getItemStackFromSlot(EntityEquipmentSlot.FEET);
            case 2 -> entity.getItemStackFromSlot(EntityEquipmentSlot.LEGS);
            case 3 -> entity.getItemStackFromSlot(EntityEquipmentSlot.CHEST);
            case 4 -> entity.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
            default -> ItemStack.EMPTY;
        };
    }

    /** {@code EntityPlayer.getCurrentArmor(i)}: 0 is the boots. */
    public static ItemStack getCurrentArmor(Object entity, int slot) {
        return getEquipmentInSlot(entity, slot + 1);
    }

    /** {@code EntityPlayer.setCurrentItemOrArmor(i, stack)}. */
    public static void setCurrentItemOrArmor(Object receiver, int slot, ItemStack stack) {
        EntityLivingBase entity = (EntityLivingBase) receiver;
        switch (slot) {
            case 0 -> entity.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, stack);
            case 1 -> entity.setItemStackToSlot(EntityEquipmentSlot.FEET, stack);
            case 2 -> entity.setItemStackToSlot(EntityEquipmentSlot.LEGS, stack);
            case 3 -> entity.setItemStackToSlot(EntityEquipmentSlot.CHEST, stack);
            case 4 -> entity.setItemStackToSlot(EntityEquipmentSlot.HEAD, stack);
            default -> { }
        }
    }

    // ------------------------------------------------------------------ world and stacks

    /** {@code ItemStack.loadItemStackFromNBT(nbt)}. */
    public static ItemStack loadItemStackFromNBT(NBTTagCompound nbt) {
        return new ItemStack(nbt);
    }

    /** {@code World.markBlockForUpdate(pos)}. */
    public static void markBlockForUpdate(Object receiver, BlockPos pos) {
        World world = (World) receiver;
        IBlockState state = world.getBlockState(pos);
        world.notifyBlockUpdate(pos, state, state, 3);
    }

    /** {@code AxisAlignedBB.fromBounds(...)}: 1.8 made boxes with a static factory. */
    public static AxisAlignedBB fromBounds(double x1, double y1, double z1, double x2, double y2, double z2) {
        return new AxisAlignedBB(x1, y1, z1, x2, y2, z2);
    }
}
