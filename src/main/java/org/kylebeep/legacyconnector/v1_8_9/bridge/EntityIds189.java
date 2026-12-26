package org.kylebeep.legacyconnector.v1_8_9.bridge;

import java.util.AbstractMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityList;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.EntityRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.ForgeRegistries;

/**
 * {@code EntityList.idToClassMapping} and {@code addMapping} of 1.8: the numeric ids of its own entities and those mods gave out
 * ({@code EntityRegistry.registerGlobalEntityID}). An entity a mod registered for itself had no such id; the entity registry's own numbers follow the order
 * of registration here and say nothing.
 */
public final class EntityIds189 {
    /** 1.8's own ids end at 200 (the ender crystal), its table at 255. */
    private static final int MAX = 255;
    /** The entities 1.8.9 had: id, today's name, name in 1.8.9. */
    private static final String VANILLA = "1 item Item,2 xp_orb XPOrb,7 egg ThrownEgg,8 leash_knot LeashKnot,9 painting Painting,10 arrow Arrow,11 snowball Snowball,"
            + "12 fireball Fireball,13 small_fireball SmallFireball,14 ender_pearl ThrownEnderpearl,15 eye_of_ender_signal EyeOfEnderSignal,16 potion ThrownPotion,"
            + "17 xp_bottle ThrownExpBottle,18 item_frame ItemFrame,19 wither_skull WitherSkull,20 tnt PrimedTnt,21 falling_block FallingSand,"
            + "22 fireworks_rocket FireworksRocketEntity,30 armor_stand ArmorStand,40 commandblock_minecart MinecartCommandBlock,41 boat Boat,42 minecart MinecartRideable,"
            + "43 chest_minecart MinecartChest,44 furnace_minecart MinecartFurnace,45 tnt_minecart MinecartTNT,46 hopper_minecart MinecartHopper,"
            + "47 spawner_minecart MinecartSpawner,48 - Mob,49 - Monster,50 creeper Creeper,51 skeleton Skeleton,52 spider Spider,53 giant Giant,54 zombie Zombie,"
            + "55 slime Slime,56 ghast Ghast,57 zombie_pigman PigZombie,58 enderman Enderman,59 cave_spider CaveSpider,60 silverfish Silverfish,61 blaze Blaze,"
            + "62 magma_cube LavaSlime,63 ender_dragon EnderDragon,64 wither WitherBoss,65 bat Bat,66 witch Witch,67 endermite Endermite,68 guardian Guardian,90 pig Pig,"
            + "91 sheep Sheep,92 cow Cow,93 chicken Chicken,94 squid Squid,95 wolf Wolf,96 mooshroom MushroomCow,97 snowman SnowMan,98 ocelot Ozelot,"
            + "99 villager_golem VillagerGolem,100 horse EntityHorse,101 rabbit Rabbit,120 villager Villager,200 ender_crystal EnderCrystal";
    /** The ids 1.9 to 1.12 added. */
    private static final String LATER = "3 area_effect_cloud,4 elder_guardian,5 wither_skeleton,6 stray,23 husk,24 spectral_arrow,25 shulker_bullet,26 dragon_fireball,"
            + "27 zombie_villager,28 skeleton_horse,29 zombie_horse,31 donkey,32 mule,33 evocation_fangs,34 evocation_illager,35 vex,36 vindication_illager,"
            + "37 illusion_illager,69 shulker,102 polar_bear,103 llama,104 llama_spit,105 parrot";
    private static final Map<Integer, String> PATHS = new HashMap<>();
    private static final Set<String> NAMES = new java.util.HashSet<>();
    private static final Map<String, Integer> NUMBERS = new HashMap<>();

    static {
        for (String line : VANILLA.split(",")) {
            String[] p = line.split(" ");
            PATHS.put(Integer.valueOf(p[0]), p[1]);
            NAMES.add(p[2]);
            NUMBERS.put(p[1], Integer.valueOf(p[0]));
        }
        for (String line : LATER.split(",")) NUMBERS.put(line.substring(line.indexOf(' ') + 1), Integer.valueOf(line.substring(0, line.indexOf(' '))));
    }

    private EntityIds189() {}

    /** The class of one of 1.8's own ids, null for any other. */
    private static Class<?> vanilla(int id) {
        String path = PATHS.get(id);
        if (path == null) return null;
        if (id == 48) return legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving.class;
        if (id == 49) return legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityMob.class;
        var entry = ForgeRegistries.ENTITIES.getValue(new ResourceLocation("minecraft", path));
        return entry == null ? null : entry.getEntityClass();
    }

    /** The number packets name an entity by: the game's own for its entities, else the registry's (-1 for a class that is not registered). */
    public static int number(Class<? extends Entity> cls) {
        ResourceLocation key = EntityList.getKey(cls);
        Integer own = key == null || !"minecraft".equals(key.getNamespace()) ? null : NUMBERS.get(key.getPath());
        return own != null ? own : EntityList.getID(cls);
    }

    public static final Map<Integer, Class<?>> ID_TO_CLASS = new AbstractMap<>() {
        @Override
        public Class<?> get(Object key) {
            if (!(key instanceof Integer id)) return null;
            Class<?> own = EntityRegistry.mcc$globalClass(id);
            return own != null ? own : vanilla(id);
        }

        @Override
        public boolean containsKey(Object key) {
            return get(key) != null;
        }

        /** As the original's plain map: no check, and no name taken. */
        @Override
        public Class<?> put(Integer id, Class<?> cls) {
            Class<?> old = get(id);
            EntityRegistry.mcc$globalClass(id, cls.asSubclass(Entity.class));
            return old;
        }

        @Override
        public Set<Entry<Integer, Class<?>>> entrySet() {
            Set<Entry<Integer, Class<?>>> out = new LinkedHashSet<>();
            for (int id = 1; id <= MAX; id++) {
                Class<?> cls = get(id);
                if (cls != null) out.add(new SimpleEntry<>(id, cls));
            }
            return out;
        }
    };

    /** The refusals of 1.8 with their messages; the entity itself still needs the mod's {@code registerModEntity} to exist, see {@code registerGlobalEntityID}. */
    public static void add(Class<? extends Entity> cls, String name, int id) {
        if (id < 0 || id > MAX) {
            throw new IllegalArgumentException("Attempted to register a entity with invalid ID: " + id + " Name: " + name + " Class: " + cls);
        }
        if (NAMES.contains(name) || EntityRegistry.mcc$globalName(name)) throw new IllegalArgumentException("ID is already registered: " + name);
        if (PATHS.containsKey(id) || EntityRegistry.mcc$globalClass(id) != null) throw new IllegalArgumentException("ID is already registered: " + id);
        if (id == 0) throw new IllegalArgumentException("Cannot register to reserved id: " + id);
        if (cls == null) throw new IllegalArgumentException("Cannot register null clazz for id: " + id);
        EntityRegistry.registerGlobalEntityID(cls, name, id);
    }
}
