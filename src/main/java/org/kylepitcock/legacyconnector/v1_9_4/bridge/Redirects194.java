package org.kylepitcock.legacyconnector.v1_9_4.bridge;

import java.lang.reflect.Constructor;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityList;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemBlock;
import legacyconnector.v1_12_2.net.minecraft.tileentity.MobSpawnerBaseLogic;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.EntityEntry;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.EntityRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.ForgeRegistries;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;
import org.kylepitcock.legacyconnector.v1_11_2.bridge.Redirects1112;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What a Minecraft 1.9.x / 1.10.x mod calls that the 1.12.2 shim does not have, and what the rows of {@code forward/1.9-1.10/} point at (the loader's
 * {@code ForwardRedirects} and {@code ForwardCalls} rewrite the mod's bytecode to call here; see docs/wiki/Legacy-1.9.4.md). Same idea as
 * {@link Redirects1112}, one stage further back: the registration calls 1.11 removed ({@code GameRegistry.registerBlock}, {@code registerItem},
 * {@code findItem}), the string-named entity registry ({@code EntityList.NAME_TO_CLASS}, {@code registerModEntity} without a registry name) and a few members whose
 * signature changed.
 */
public final class Redirects194 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.9.4");

    private Redirects194() {}

    // ------------------------------------------------------------------ chat

    /** 1.9/1.10 {@code EntityPlayer.addChatComponentMessage(component)}: the message went to the action bar (1.11: {@code sendStatusMessage(component, actionBar)}). */
    public static void sendStatusMessage(Object player, ITextComponent component) {
        if (player instanceof EntityPlayer p) p.sendStatusMessage(component, true);
    }

    // ------------------------------------------------------------------ registration

    private static ResourceLocation qualify(String name) {
        String n = name == null ? "unnamed" : name;
        return n.indexOf(':') >= 0 ? new ResourceLocation(n) : new ResourceLocation(IForgeRegistryEntry.Impl.mcc$activeModId(), n);
    }

    /** {@code GameRegistry.registerBlock(block, name)}: the block and its {@code ItemBlock}, named after the active mod. */
    public static Block registerBlock(Block block, String name) {
        return registerBlock(block, ItemBlock.class, name, new Object[0]);
    }

    /** {@code GameRegistry.registerBlock(block, itemClass, name)}. */
    public static Block registerBlock(Block block, Class<?> itemClass, String name) {
        return registerBlock(block, itemClass, name, new Object[0]);
    }

    /** {@code GameRegistry.registerBlock(block, itemClass, name, constructorArguments...)}: the arguments follow the block in the item's constructor. */
    public static Block registerBlock(Block block, Class<?> itemClass, String name, Object[] itemArgs) {
        if (block == null) return null;
        ResourceLocation rl = qualify(name);
        block.setRegistryName(rl);
        Redirects1112.register(block);
        if (itemClass != null) {
            Item item = newBlockItem(block, itemClass, itemArgs);
            if (item != null) {
                item.setRegistryName(rl);
                Redirects1112.register(item);
            }
        }
        return block;
    }

    private static Item newBlockItem(Block block, Class<?> itemClass, Object[] itemArgs) {
        Object[] args = new Object[1 + (itemArgs == null ? 0 : itemArgs.length)];
        args[0] = block;
        if (itemArgs != null) System.arraycopy(itemArgs, 0, args, 1, itemArgs.length);
        for (Constructor<?> c : itemClass.getConstructors()) {
            Class<?>[] types = c.getParameterTypes();
            if (types.length != args.length) continue;
            boolean fits = true;
            for (int i = 0; i < types.length && fits; i++) fits = args[i] == null ? !types[i].isPrimitive() : wrap(types[i]).isInstance(args[i]);
            if (!fits) continue;
            try {
                return (Item) c.newInstance(args);
            } catch (ReflectiveOperationException e) {
                LOG.warn("The item class {} of the block {} could not be created: {}", itemClass.getName(), block.getRegistryName(), String.valueOf(e.getCause() != null ? e.getCause() : e));
                return null;
            }
        }
        LOG.warn("The item class {} has no constructor for the block {} and {} further argument(s)", itemClass.getName(), block.getRegistryName(), args.length - 1);
        return null;
    }

    private static Class<?> wrap(Class<?> t) {
        if (!t.isPrimitive()) return t;
        if (t == int.class) return Integer.class;
        if (t == boolean.class) return Boolean.class;
        if (t == float.class) return Float.class;
        if (t == double.class) return Double.class;
        if (t == long.class) return Long.class;
        if (t == short.class) return Short.class;
        if (t == byte.class) return Byte.class;
        return Character.class;
    }

    /** {@code GameRegistry.registerItem(item, name)}. */
    public static void registerItem(Item item, String name) {
        if (item == null) return;
        item.setRegistryName(qualify(name));
        Redirects1112.register(item);
    }

    /** {@code GameRegistry.registerItem(item, name)} where the call used the returned item (1.8's form). */
    public static Item registerItemReturning(Item item, String name) {
        registerItem(item, name);
        return item;
    }

    /** {@code GameRegistry.findItem(modId, name)}: null when there is no such item. */
    public static Item findItem(String modId, String name) {
        ResourceLocation rl = new ResourceLocation(modId, name);
        return Item.REGISTRY.containsKey(rl) ? Item.REGISTRY.getObject(rl) : null;
    }

    /** {@code GameRegistry.findBlock(modId, name)}: null when there is no such block. */
    public static Block findBlock(String modId, String name) {
        ResourceLocation rl = new ResourceLocation(modId, name);
        return Block.REGISTRY.containsKey(rl) ? Block.REGISTRY.getObject(rl) : null;
    }

    /** {@code MinecraftServer.getServer()} (a static in 1.9 to 1.11). */
    public static legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer minecraftServer() {
        return legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance();
    }

    // ------------------------------------------------------------------ entities: the string-named registry

    /** The vanilla entity names of 1.9 and 1.10 ({@code EntityList.NAME_TO_CLASS} keys) and the 1.11 registry paths that replaced them. */
    private static final Map<String, String> VANILLA = new HashMap<>();
    private static final Map<String, String> VANILLA_REVERSE = new HashMap<>();

    static {
        String[] pairs = {"Item", "item", "XPOrb", "xp_orb", "ThrownEgg", "egg", "LeashKnot", "leash_knot", "Painting", "painting", "Arrow", "arrow",
                "Snowball", "snowball", "Fireball", "fireball", "SmallFireball", "small_fireball", "ThrownEnderpearl", "ender_pearl",
                "EyeOfEnderSignal", "eye_of_ender_signal", "ThrownPotion", "potion", "ThrownExpBottle", "xp_bottle", "ItemFrame", "item_frame",
                "WitherSkull", "wither_skull", "PrimedTnt", "tnt", "FallingSand", "falling_block", "FireworksRocketEntity", "fireworks_rocket",
                "ArmorStand", "armor_stand", "Boat", "boat", "MinecartRideable", "minecart", "MinecartChest", "chest_minecart",
                "MinecartFurnace", "furnace_minecart", "MinecartTNT", "tnt_minecart", "MinecartHopper", "hopper_minecart",
                "MinecartSpawner", "spawner_minecart", "MinecartCommandBlock", "commandblock_minecart", "Creeper", "creeper",
                "Skeleton", "skeleton", "Spider", "spider", "Giant", "giant", "Zombie", "zombie", "Slime", "slime", "Ghast", "ghast",
                "PigZombie", "zombie_pigman", "Enderman", "enderman", "CaveSpider", "cave_spider", "Silverfish", "silverfish", "Blaze", "blaze",
                "LavaSlime", "magma_cube", "EnderDragon", "ender_dragon", "WitherBoss", "wither", "Bat", "bat", "Witch", "witch",
                "Endermite", "endermite", "Guardian", "guardian", "Shulker", "shulker", "Pig", "pig", "Sheep", "sheep", "Cow", "cow",
                "Chicken", "chicken", "Squid", "squid", "Wolf", "wolf", "MushroomCow", "mooshroom", "SnowMan", "snowman", "Ozelot", "ocelot",
                "VillagerGolem", "villager_golem", "EntityHorse", "horse", "Rabbit", "rabbit", "PolarBear", "polar_bear", "Villager", "villager",
                "EnderCrystal", "ender_crystal", "DragonFireball", "dragon_fireball", "ShulkerBullet", "shulker_bullet",
                "AreaEffectCloud", "area_effect_cloud", "SpectralArrow", "spectral_arrow"};
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            VANILLA.put(pairs[i], pairs[i + 1]);
            VANILLA_REVERSE.put(pairs[i + 1], pairs[i]);
        }
    }

    /** The registry key an old entity name stands for: a vanilla name through the table, a name with a namespace as it is, a mod's name after the active mod. */
    static ResourceLocation entityKey(String name) {
        if (name == null) return null;
        String vanilla = VANILLA.get(name);
        if (vanilla != null) return new ResourceLocation("minecraft", vanilla);
        if (name.indexOf(':') >= 0) return new ResourceLocation(name);
        return new ResourceLocation(IForgeRegistryEntry.Impl.mcc$activeModId(), sanitize(name));
    }

    private static String sanitize(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_");
    }

    /** The old name of a registered entity: the vanilla name, else the name the mod gave {@code registerModEntity}. */
    static String oldName(EntityEntry entry) {
        ResourceLocation key = entry.getRegistryName();
        if (key == null) return null;
        if ("minecraft".equals(key.getNamespace())) {
            String old = VANILLA_REVERSE.get(key.getPath());
            return old != null ? old : key.getPath();
        }
        String given = entry.getName();
        return given != null && !given.isEmpty() ? given : key.toString();
    }

    private static EntityEntry entryFor(String name) {
        if (name == null) return null;
        ResourceLocation direct = null;
        String vanilla = VANILLA.get(name);
        if (vanilla != null) direct = new ResourceLocation("minecraft", vanilla);
        else if (name.indexOf(':') >= 0) direct = new ResourceLocation(name);
        if (direct != null) {
            EntityEntry e = ForgeRegistries.ENTITIES.getValue(direct);
            if (e != null) return e;
        }
        String lower = sanitize(name);
        for (EntityEntry e : ForgeRegistries.ENTITIES.getValues()) {
            if (e.getRegistryName() == null) continue;
            if (name.equals(e.getName()) || lower.equals(e.getRegistryName().getPath()) || name.equals(e.getRegistryName().toString())) return e;
        }
        return null;
    }

    /** {@code EntityList.NAME_TO_CLASS}: a live view of the entity registry, keyed by the old names. */
    public static final Map<String, Class<?>> NAME_TO_CLASS = new AbstractMap<>() {
        @Override
        public Class<?> get(Object key) {
            EntityEntry e = key instanceof String s ? entryFor(s) : null;
            return e == null ? null : e.getEntityClass();
        }

        @Override
        public boolean containsKey(Object key) {
            return get(key) != null;
        }

        @Override
        public Set<Entry<String, Class<?>>> entrySet() {
            Set<Entry<String, Class<?>>> out = new LinkedHashSet<>();
            for (EntityEntry e : ForgeRegistries.ENTITIES.getValues()) {
                String n = oldName(e);
                if (n != null && e.getEntityClass() != null) out.add(new SimpleEntry<>(n, e.getEntityClass()));
            }
            return out;
        }
    };

    /** {@code EntityList.CLASS_TO_NAME}: a live view of the entity registry, keyed by class. */
    public static final Map<Class<?>, String> CLASS_TO_NAME = new AbstractMap<>() {
        @Override
        public String get(Object key) {
            if (!(key instanceof Class<?> c)) return null;
            ResourceLocation rl = EntityList.getKey(castEntity(c));
            if (rl == null) return null;
            EntityEntry e = ForgeRegistries.ENTITIES.getValue(rl);
            return e != null ? oldName(e) : rl.toString();
        }

        @Override
        public boolean containsKey(Object key) {
            return get(key) != null;
        }

        @Override
        public Set<Entry<Class<?>, String>> entrySet() {
            Set<Entry<Class<?>, String>> out = new LinkedHashSet<>();
            for (EntityEntry e : ForgeRegistries.ENTITIES.getValues()) {
                String n = oldName(e);
                if (n != null && e.getEntityClass() != null) out.add(new SimpleEntry<>(e.getEntityClass(), n));
            }
            return out;
        }
    };

    @SuppressWarnings("unchecked")
    private static Class<? extends Entity> castEntity(Class<?> c) {
        return Entity.class.isAssignableFrom(c) ? (Class<? extends Entity>) c : Entity.class;
    }

    /** {@code EntityList.getEntityStringFromClass(class)}. */
    public static String getEntityStringFromClass(Class<?> cls) {
        return CLASS_TO_NAME.get(cls);
    }

    /** {@code EntityList.createEntityByName(name, world)}. */
    public static Entity createEntityByName(String name, World world) {
        ResourceLocation key = entityKey(name);
        EntityEntry e = entryFor(name);
        if (e != null && e.getRegistryName() != null) key = e.getRegistryName();
        return key == null ? null : EntityList.createEntityByIDFromName(key, world);
    }

    /** {@code EntityList.getEntityNameList()}: the old names of every registered entity. */
    public static List<String> getEntityNameList() {
        List<String> out = new ArrayList<>();
        for (EntityEntry e : ForgeRegistries.ENTITIES.getValues()) {
            String n = oldName(e);
            if (n != null) out.add(n);
        }
        return out;
    }

    /** {@code EntityRegistry.registerModEntity(class, name, id, mod, trackingRange, updateFrequency, sendsVelocityUpdates)}: 1.11 asked for the registry name. */
    public static void registerModEntity(Class<?> entityClass, String name, int id, Object mod, int trackingRange, int updateFrequency, boolean sendsVelocityUpdates) {
        EntityRegistry.registerModEntity(modEntityKey(name), castEntity(entityClass), name, id, mod, trackingRange, updateFrequency, sendsVelocityUpdates);
    }

    /** The same with spawn egg colours. */
    public static void registerModEntity(Class<?> entityClass, String name, int id, Object mod, int trackingRange, int updateFrequency, boolean sendsVelocityUpdates,
            int eggPrimary, int eggSecondary) {
        EntityRegistry.registerModEntity(modEntityKey(name), castEntity(entityClass), name, id, mod, trackingRange, updateFrequency, sendsVelocityUpdates, eggPrimary, eggSecondary);
    }

    private static ResourceLocation modEntityKey(String name) {
        return new ResourceLocation(IForgeRegistryEntry.Impl.mcc$activeModId(), sanitize(name == null ? "entity" : name));
    }

    /** {@code MobSpawnerBaseLogic.setEntityName(name)} (1.11: {@code setEntityId(ResourceLocation)}). */
    public static void setEntityName(Object logic, String name) {
        if (logic instanceof MobSpawnerBaseLogic l && name != null) {
            EntityEntry e = entryFor(name);
            l.setEntityId(e != null && e.getRegistryName() != null ? e.getRegistryName() : entityKey(name));
        }
    }

    // ------------------------------------------------------------------ recipes and stacks (1.9/1.10 shapes)

    /** {@code ShapelessOreRecipe.getInput()} answered an ArrayList before 1.11. */
    public static java.util.ArrayList<Object> shapelessInputs(Object recipe) {
        java.util.ArrayList<Object> out = new java.util.ArrayList<>();
        if (recipe instanceof legacyconnector.v1_12_2.net.minecraftforge.oredict.ShapelessOreRecipe r) out.addAll(r.getInput());
        return out;
    }

    /** {@code ItemStack.copyItemStack(stack)}: null for null (1.9/1.10 had no empty stack). */
    public static legacyconnector.v1_12_2.net.minecraft.item.ItemStack copyItemStack(legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
        return stack == null ? null : stack.copy();
    }

    /** 1.10's remaining-item arrays: an empty slot is null. */
    private static legacyconnector.v1_12_2.net.minecraft.item.ItemStack[] asArray(java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> list) {
        legacyconnector.v1_12_2.net.minecraft.item.ItemStack[] out = new legacyconnector.v1_12_2.net.minecraft.item.ItemStack[list.size()];
        for (int i = 0; i < out.length; i++) {
            var s = list.get(i);
            out[i] = s == null || s.isEmpty() ? null : s;
        }
        return out;
    }

    /** {@code ForgeHooks.defaultRecipeGetRemainingItems(crafting)}. */
    public static legacyconnector.v1_12_2.net.minecraft.item.ItemStack[] defaultRecipeGetRemainingItems(legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting inv) {
        return asArray(legacyconnector.v1_12_2.net.minecraftforge.common.ForgeHooks.defaultRecipeGetRemainingItems(inv));
    }

    /** {@code CraftingManager.getInstance().getRemainingItems(crafting, world)} (an instance method before 1.12; the receiver is ignored). */
    public static legacyconnector.v1_12_2.net.minecraft.item.ItemStack[] getRemainingItemsOf(Object manager, legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting inv, World world) {
        return asArray(legacyconnector.v1_12_2.net.minecraft.item.crafting.CraftingManager.getRemainingItems(inv, world));
    }

    /** {@code recipe.getRemainingItems(crafting)} of 1.9/1.10 (an array with null for nothing). */
    /** 1.9's {@code skeleton.getSkeletonType()} (an int: 0 skeleton, 1 wither skeleton): read from the entity class. */
    public static int getSkeletonType(Object skeleton) {
        return skeleton instanceof legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityWitherSkeleton ? 1 : 0;
    }

    /** {@code skeleton.setSkeletonType(int)}: an entity cannot change its class, so this does nothing (a mod spawns the right class instead). */
    public static void setSkeletonType(Object skeleton, int type) {
    }

    /** {@code zombie.setVillagerType(int)}: same, a zombie villager is its own class. */
    public static void setVillagerType(Object zombie, int type) {
    }

    /** A 1.9/1.10 {@code getRemainingItems} answer (an array, null for an empty slot) as the 1.12 list. */
    public static Object remainingToList(Object array) {
        legacyconnector.v1_12_2.net.minecraft.item.ItemStack[] stacks = (legacyconnector.v1_12_2.net.minecraft.item.ItemStack[]) array;
        legacyconnector.v1_12_2.net.minecraft.util.NonNullList<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> out =
                legacyconnector.v1_12_2.net.minecraft.util.NonNullList.withSize(stacks == null ? 0 : stacks.length, legacyconnector.v1_12_2.net.minecraft.item.ItemStack.EMPTY);
        for (int i = 0; stacks != null && i < stacks.length; i++) out.set(i, stacks[i] == null ? legacyconnector.v1_12_2.net.minecraft.item.ItemStack.EMPTY : stacks[i]);
        return out;
    }

    public static legacyconnector.v1_12_2.net.minecraft.item.ItemStack[] recipeRemainingItems(Object recipe, legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting inv) {
        if (recipe instanceof legacyconnector.v1_12_2.net.minecraft.item.crafting.IRecipe r) return asArray(r.getRemainingItems(inv));
        return new legacyconnector.v1_12_2.net.minecraft.item.ItemStack[0];
    }
}
