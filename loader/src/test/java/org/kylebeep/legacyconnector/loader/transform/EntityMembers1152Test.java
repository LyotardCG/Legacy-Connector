package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Entity members of 1.14 and 1.15 that later versions reshaped (batch 21): a mod's call, override or field access of the old shape finds its row. */
class EntityMembers1152Test {
    private static final String MC = "net/minecraft/", ENTITY = MC + "world/entity/", HELPER = "EntityMembers1152.";
    private static final List<String> OLD = List.of("1.14.4", "1.15.2");

    private static ClassNode migrate(String source, String superName, MethodNode m) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Own";
        node.superName = superName;
        m.maxStack = 12;
        m.maxLocals = 12;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
        return node;
    }

    private static List<String> calls(MethodNode m) {
        return Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode)
                .map(i -> ((MethodInsnNode) i).owner.replaceAll(".*/", "") + "." + ((MethodInsnNode) i).name).toList();
    }

    /** The calls that one call becomes, made on the mod's own subclass of {@code superName}. */
    private static List<String> call(String source, String superName, String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "mod/Own", name, desc, false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        migrate(source, superName, m);
        return calls(m);
    }

    private static void rows(String to, String superName, String name, String desc) {
        for (String source : OLD) assertEquals(List.of(to), call(source, superName, name, desc), source + " " + name);
    }

    private static void field(String superName, String name, String desc, String getter, String setter) {
        for (String source : OLD) for (int opcode : new int[] {Opcodes.GETFIELD, Opcodes.PUTFIELD}) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
            m.instructions.add(new FieldInsnNode(opcode, "mod/Own", name, desc));
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            migrate(source, superName, m);
            assertEquals(List.of(HELPER + (opcode == Opcodes.GETFIELD ? getter : setter)), calls(m), source + " " + name);
        }
    }

    /** The mod's override answers the method the game calls now. */
    private static MethodNode override(String source, String superName, String name, String desc, String now, String nowDesc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        ClassNode node = migrate(source, superName, m);
        MethodNode bridge = node.methods.stream().filter(x -> x.name.equals(now) && x.desc.equals(nowDesc)).findFirst().orElse(null);
        assertTrue(bridge != null, source + " " + name + desc + ": " + node.methods.stream().map(x -> x.name + x.desc).toList());
        return bridge;
    }

    @Test
    void knockback() {
        String old = "(Lnet/minecraft/world/entity/Entity;FDD)V";
        rows(HELPER + "knockback", ENTITY + "Mob", "knockback", old);
        for (String source : OLD) override(source, ENTITY + "Mob", "knockback", old, "knockback", "(DDD)V");
        override("1.16.5", ENTITY + "Mob", "knockback", "(FDD)V", "knockback", "(DDD)V");
    }

    /** Methods the game calls in another way now: the override is marked for the layer, a super call goes to a helper that does not come back. */
    @Test
    void burningAndFallSounds() {
        String fire = "org/kylebeep/legacyconnector/v1_15_2/migrate/Fire1152", fall = "org/kylebeep/legacyconnector/v1_17_1/migrate/FallSounds1171";
        for (String source : List.of("1.13.2", "1.14.4", "1.15.2")) marked(source, fire + "$Burns", "burn", "(I)V", "Fire1152.superBurn");
        // 1.16.5's fire hurt the entity itself: a mod's own calls find the override, the fire does not
        ClassNode later = marked("1.16.5", fire + "$OwnBurn", "burn", "(I)V", "Fire1152.superBurn");
        assertTrue(!later.interfaces.contains(fire + "$Burns"), later.interfaces.toString());
        for (String source : List.of("1.13.2", "1.14.4", "1.15.2", "1.16.5")) assertEquals(List.of("Fire1152.burn"), call(source, ENTITY + "Mob", "burn", "(I)V"), source);
        String height = "(I)L" + MC + "sounds/SoundEvent;";
        for (String source : List.of("1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1")) {
            ClassNode node = marked(source, fall + "$FallSound", "getFallDamageSound", height, "FallSounds1171.superSound");
            MethodNode now = node.methods.stream().filter(m -> m.name.equals("getFallSounds") && m.desc.equals("()L" + ENTITY + "LivingEntity$Fallsounds;")).findFirst().orElseThrow();
            assertTrue(calls(now).contains("FallSounds1171.fallSounds"), source + calls(now));
            assertEquals(List.of("FallSounds1171.of"), call(source, ENTITY + "Mob", "getFallDamageSound", height), source);
        }
    }

    private static ClassNode marked(String source, String marker, String name, String desc, String superHelper) {
        MethodNode m = new MethodNode(Opcodes.ACC_PROTECTED, name, desc, null, null);
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, ENTITY + "Mob", name, desc, false));
        m.instructions.add(new InsnNode(desc.endsWith("V") ? Opcodes.RETURN : Opcodes.ARETURN));
        ClassNode node = migrate(source, ENTITY + "Mob", m);
        assertTrue(node.interfaces.contains(marker), source + node.interfaces);
        assertTrue((m.access & Opcodes.ACC_PUBLIC) != 0, source + " " + name);
        assertTrue(calls(m).contains(superHelper), source + calls(m));
        return node;
    }

    @Test
    void aFallingBlockThatBroke() {
        String block = MC + "world/level/block/FallingBlock", old = "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V";
        String now = old.replace(")V", "Lnet/minecraft/world/entity/item/FallingBlockEntity;)V");
        for (String source : OLD) {
            override(source, block, "onBroken", old, "onBrokenAfterFall", now);
            assertTrue(call(source, block, "onBroken", old).contains("Own.onBrokenAfterFall"), call(source, block, "onBroken", old).toString());
        }
    }

    @Test
    void fluidsSaddlesAndBees() {
        rows(HELPER + "checkAndHandleWater", ENTITY + "Mob", "checkAndHandleWater", "(Lorg/kylebeep/legacyconnector/v1_17_1/migrate/Tag1171;)Z");
        for (String horse : List.of("AbstractHorse", "ZombieHorse")) {
            rows(HELPER + "setSaddled", ENTITY + "animal/horse/" + horse, "setSaddled", "(Z)V");
            rows(HELPER + "canBeSaddled", ENTITY + "animal/horse/" + horse, "canBeSaddled", "()Z");
        }
        rows(HELPER + "setSaddle", ENTITY + "animal/Pig", "setSaddle", "(Z)V");
        rows(HELPER + "makeAngry", ENTITY + "animal/Bee", "makeAngry", "(Lnet/minecraft/world/entity/Entity;)Z");
        rows("Own.setRemainingPersistentAngerTime", ENTITY + "animal/Bee", "setAngerTime", "(I)V");
        String stand = "(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)Z";
        rows("Own.entityCanStandOn", MC + "world/level/block/state/BlockState", "entityCanStandOn", stand);
    }

    @Test
    void fieldsOfProjectilesAndGoals() {
        field(ENTITY + "projectile/ThrowableProjectile", "inGround", "Z", "inGround", "setInGround");
        field(ENTITY + "projectile/ThrownPotion", "shakeTime", "I", "shakeTime", "setShakeTime");
        for (String goal : List.of("net/minecraft/world/entity/ai/goal/MeleeAttackGoal", "org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyMeleeAttackGoal"))
            field(goal, "attackTime", "I", "attackTime", "setAttackTime");
    }

    @Test
    void attributesByName() {
        String attributes = "net/minecraft/world/entity/ai/attributes/", instance = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;";
        rows("AttributeNames1152.getInstance", attributes + "AttributeMap", "getInstance", "(Ljava/lang/String;)" + instance);
        rows("AttributeNames1152.addAttributeModifier", MC + "world/item/ItemStack", "addAttributeModifier",
                "(Ljava/lang/String;Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;Lnet/minecraft/world/entity/EquipmentSlot;)V");
        for (String source : OLD) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
            m.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.NEW, attributes + "AttributeMap"));
            m.instructions.add(new InsnNode(Opcodes.DUP));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, attributes + "AttributeMap", "<init>", "()V", false));
            m.instructions.add(new InsnNode(Opcodes.POP));
            for (String name : List.of("ENTITY_GRAVITY", "NAMETAG_DISTANCE", "SWIM_SPEED")) {
                m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, "mod/Own", name, "L" + attributes + "Attribute;"));
                m.instructions.add(new InsnNode(Opcodes.POP));
            }
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            migrate(source, ENTITY + "Mob", m);
            assertTrue(calls(m).contains("AttributeNames1152.newMap"), source + calls(m));
            List<String> fields = Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof FieldInsnNode).map(i -> ((FieldInsnNode) i).owner.replaceAll(".*/", "") + "." + ((FieldInsnNode) i).name).toList();
            assertEquals(List.of("Attributes.GRAVITY"), fields, source);
            assertTrue(calls(m).containsAll(List.of("EarlyAttributes.nametagDistance", "EarlyAttributes.swimSpeed")), source + calls(m));
        }
    }

    /** One call on its own class, not through a subclass. */
    private static void plain(String to, int opcode, String owner, String name, String desc) {
        for (String source : OLD) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
            m.instructions.add(new MethodInsnNode(opcode, owner, name, desc, opcode == Opcodes.INVOKEINTERFACE));
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            migrate(source, "java/lang/Object", m);
            assertEquals(List.of("LevelMembers1152." + to), calls(m), source + " " + owner + "." + name);
        }
    }

    @Test
    void positionsLevelsAndData() {
        String dynamic = "(Lcom/mojang/serialization/Dynamic;)", ops = "(Lcom/mojang/serialization/DynamicOps;)Ljava/lang/Object;";
        plain("blockPos", Opcodes.INVOKESTATIC, MC + "core/BlockPos", "deserialize", dynamic + "Lnet/minecraft/core/BlockPos;");
        plain("serialize", Opcodes.INVOKEVIRTUAL, MC + "core/BlockPos", "serialize", ops);
        plain("globalPos", Opcodes.INVOKESTATIC, MC + "core/GlobalPos", "of", dynamic + "Lnet/minecraft/core/GlobalPos;");
        plain("serialize", Opcodes.INVOKEVIRTUAL, MC + "core/GlobalPos", "serialize", ops);
        String level = MC + "world/level/", collisions = "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/Set;)Ljava/util/stream/Stream;";
        String player = "(DDD)Lnet/minecraft/world/entity/player/Player;";
        for (String owner : List.of("LevelAccessor", "LevelReader")) plain("collisions", Opcodes.INVOKEINTERFACE, level + owner, "getCollisions", collisions);
        plain("nearestPlayerIgnoreY", Opcodes.INVOKEINTERFACE, level + "LevelAccessor", "getNearestPlayerIgnoreY", player);
        for (String owner : List.of(level + "Level", MC + "server/level/ServerLevel")) {
            plain("collisions", Opcodes.INVOKEVIRTUAL, owner, "getCollisions", collisions);
            plain("nearestPlayerIgnoreY", Opcodes.INVOKEVIRTUAL, owner, "getNearestPlayerIgnoreY", player);
        }
        plain("clearWeatherTime", Opcodes.INVOKEVIRTUAL, level + "storage/LevelData", "getClearWeatherTime", "()I");
        plain("removeUuid", Opcodes.INVOKEVIRTUAL, MC + "nbt/CompoundTag", "removeUUID", "(Ljava/lang/String;)V");
        plain("plantName", Opcodes.INVOKEVIRTUAL, "legacyconnector/v1_20_1/net/minecraftforge/common/PlantType", "name", "()Ljava/lang/String;");
        rows("LevelMembers1152.distanceToSqr", level + "block/entity/BlockEntity", "distanceToSqr", "(DDD)D");
    }

    /** One instruction of a mod, as the calls and field reads it becomes. */
    private static List<String> insn(String source, org.objectweb.asm.tree.AbstractInsnNode... insns) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
        for (var i : insns) m.instructions.add(i);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        migrate(source, "java/lang/Object", m);
        return Arrays.stream(m.instructions.toArray()).map(i -> i instanceof MethodInsnNode c ? c.owner.replaceAll(".*/", "") + "." + c.name
                : i instanceof FieldInsnNode f ? f.owner.replaceAll(".*/", "") + "." + f.name : null).filter(java.util.Objects::nonNull).toList();
    }

    @Test
    void worldgenAndTags() {
        String lc = "org/kylebeep/legacyconnector/", feature = MC + "world/level/levelgen/feature/", config = feature + "configurations/", state = "L" + MC + "world/level/block/state/BlockState;";
        String hut = lc + "v1_17_1/world/structure/SwamplandHutFeature1171", carver = MC + "world/level/levelgen/carver/WorldCarver";
        for (String s : OLD) {
            assertEquals(List.of("Worldgen1152.swampHut"), insn(s, new FieldInsnNode(Opcodes.GETSTATIC, feature + "Feature", "SWAMP_HUT", "L" + hut + ";")), s);
            assertEquals(List.of("Biomes1152.configuredStructure"), insn(s, new MethodInsnNode(Opcodes.INVOKEVIRTUAL, hut, "configured",
                    "(L" + config + "FeatureConfiguration;)L" + feature + "ConfiguredFeature;", false)), s);
            assertEquals(List.of("WorldCarver.NETHER_CAVE"), insn(s, new FieldInsnNode(Opcodes.GETSTATIC, carver, "HELL_CAVE", "L" + carver + ";")), s);
            assertEquals(List.of("Misc1152.diskRadius"), insn(s, new FieldInsnNode(Opcodes.GETFIELD, config + "DiskConfiguration", "radius", "I")), s);
            assertEquals(List.of("Misc1152.diskHeight"), insn(s, new FieldInsnNode(Opcodes.GETFIELD, config + "DiskConfiguration", "ySize", "I")), s);
            assertEquals(List.of("Tags1152.build"), insn(s, new MethodInsnNode(Opcodes.INVOKEVIRTUAL, lc + "v1_18_2/migrate/TagBuilder1182", "build",
                    "(L" + MC + "resources/ResourceLocation;)L" + lc + "v1_17_1/migrate/Tag1171;", false)), s);
        }
        for (String s : List.of("1.14.4", "1.15.2", "1.16.5")) {
            assertEquals(List.of("FeatureConfigs1165.replaceTarget"), insn(s, new FieldInsnNode(Opcodes.GETFIELD, config + "ReplaceBlockConfiguration", "target", state)), s);
        }
        for (String s : List.of("1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2")) {
            assertEquals("IcePatchFeature1171.field", insn(s, new FieldInsnNode(Opcodes.GETSTATIC, feature + "Feature", "ICE_PATCH", "L" + feature + "Feature;")).get(0), s);
            assertEquals("DiskReplaceFeature1182.field", insn(s, new FieldInsnNode(Opcodes.GETSTATIC, feature + "Feature", "DISK", "L" + feature + "Feature;")).get(0), s);
        }
    }

    @Test
    void biomeSourcesAndFireballs() {
        String source = MC + "world/level/biome/BiomeSource", damage = "L" + MC + "world/damagesource/DamageSource;";
        for (String s : List.of("1.14.4", "1.15.2", "1.16.5", "1.17.1")) {
            for (String[] f : new String[][] {{"supportedStructures", "Ljava/util/Map;"}, {"surfaceBlocks", "Ljava/util/Set;"}}) {
                MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
                m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, "mod/Own", f[0], f[1]));
                m.instructions.add(new InsnNode(Opcodes.RETURN));
                migrate(s, source, m);
                assertEquals(List.of("BiomeMembers1165." + f[0]), calls(m), s + " " + f[0]);
            }
        }
        for (String s : OLD) {
            assertEquals(List.of("Generation1152.playerSpawnBiomes"), insn(s, new FieldInsnNode(Opcodes.GETSTATIC, source, "PLAYER_SPAWN_BIOMES", "Ljava/util/List;")), s);
            assertEquals(List.of("Misc1152.fireball"), insn(s, new MethodInsnNode(Opcodes.INVOKESTATIC, MC + "world/damagesource/DamageSource", "fireball",
                    "(L" + ENTITY + "projectile/AbstractHurtingProjectile;L" + ENTITY + "Entity;)" + damage, false)), s);
        }
    }

    /** The fields of a biome, of the game's class or a mod's own (public through an access transformer). */
    @Test
    void biomeFields() {
        String biome = MC + "world/level/biome/Biome", builder = "Lorg/kylebeep/legacyconnector/v1_16_5/migrate/ConfiguredSurfaceBuilder1165;";
        for (String[] f : new String[][] {{"temperature", "F"}, {"downfall", "F"}, {"precipitation", "L" + biome + "$Precipitation;"}, {"waterColor", "I"},
                {"waterFogColor", "I"}, {"spawners", "Ljava/util/Map;"}, {"carvers", "Ljava/util/Map;"}, {"flowerFeatures", "Ljava/util/List;"}, {"surfaceBuilder", builder}}) {
            for (String s : OLD) {
                assertEquals(List.of("BiomeFields1152." + f[0]), fieldCalls(s, biome, Opcodes.GETFIELD, f[0], f[1]), s);
                if (f[1].startsWith("Lj") || f[1].equals(builder)) continue;
                assertEquals(List.of("BiomeFields1152.set" + Character.toUpperCase(f[0].charAt(0)) + f[0].substring(1)), fieldCalls(s, biome, Opcodes.PUTFIELD, f[0], f[1]), s);
            }
        }
    }

    private static List<String> fieldCalls(String source, String superName, int opcode, String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
        m.instructions.add(new FieldInsnNode(opcode, "mod/Own", name, desc));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        migrate(source, superName, m);
        return calls(m);
    }

    /** A chunk's structures by name, the count of a sea pickle feature, a pool's weighted list, a dimension's tag, the pigman's sounds. */
    @Test
    void structuresByNameAndWorldData() {
        String chunk = MC + "world/level/chunk/ChunkAccess", text = "Ljava/lang/String;", set = "Lit/unimi/dsi/fastutil/longs/LongSet;", map = "Ljava/util/Map;";
        String start = "Lorg/kylebeep/legacyconnector/v1_17_1/world/structure/StructureStart1171;", list = "Lcom/google/common/collect/ImmutableList;";
        String pool = MC + "world/level/levelgen/structure/pools/StructureTemplatePool", tag = "L" + MC + "nbt/CompoundTag;";
        String type = "Lorg/kylebeep/legacyconnector/v1_15_2/migrate/LegacyDimensionType1152;", sound = "L" + MC + "sounds/SoundEvent;";
        for (String s : OLD) {
            assertEquals(List.of("Structures1152.getStartForFeature"), call(s, chunk, "getStartForFeature", "(" + text + ")" + start), s);
            assertEquals(List.of("Structures1152.getReferencesForFeature"), call(s, chunk, "getReferencesForFeature", "(" + text + ")" + set), s);
            assertEquals(List.of("Structures1152.getAllStarts"), call(s, chunk, "getAllStarts", "()" + map), s);
            assertEquals(List.of("Structures1152.getAllReferences"), call(s, chunk, "getAllReferences", "()" + map), s);
            assertEquals(List.of("Structures1152.rawTemplates"), insn(s, new FieldInsnNode(Opcodes.GETFIELD, pool, "rawTemplates", list)), s);
            assertEquals(List.of("Structures1152.setRawTemplates"), insn(s, new FieldInsnNode(Opcodes.PUTFIELD, pool, "rawTemplates", list)), s);
            assertEquals(List.of("DimensionData1152.dimensionData"), call(s, MC + "world/level/storage/LevelData", "getDimensionData", "(" + type + ")" + tag), s);
            assertEquals(List.of("SoundEvents.ZOMBIFIED_PIGLIN_HURT"), insn(s, new FieldInsnNode(Opcodes.GETSTATIC, MC + "sounds/SoundEvents", "ZOMBIE_PIGMAN_HURT", sound)), s);
            assertEquals(List.of("Misc1152.count"), insn(s, new FieldInsnNode(Opcodes.GETFIELD, MC + "world/level/levelgen/feature/configurations/CountConfiguration", "count", "I")), s);
        }
        for (String s : List.of("1.14.4", "1.15.2", "1.16.5")) { // 1.16 has it as a List
            assertEquals(List.of("WorldgenData1165.setPoolRawTemplates"), insn(s, new FieldInsnNode(Opcodes.PUTFIELD, pool, "rawTemplates", "Ljava/util/List;")), s);
        }
    }

    /** A food's meat flag, in every version that has it. */
    @Test
    void meat() {
        String food = MC + "world/food/FoodProperties", builder = food + "$Builder";
        for (String s : List.of("1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19.2", "1.20.1")) {
            assertEquals(List.of("ApiCompat.foodMeat"), call(s, builder, "meat", "()L" + builder + ";"), s);
            assertEquals(List.of("FoodMeat1201.build"), call(s, builder, "build", "()L" + food + ";"), s);
            assertEquals(List.of("RoundCompat.isMeat"), call(s, food, "isMeat", "()Z"), s);
            assertEquals(List.of("FoodMeat1201.isMeat"), insn(s, new FieldInsnNode(Opcodes.GETFIELD, food, "isMeat", "Z")), s);
            assertEquals(List.of("FoodMeat1201.setMeat"), insn(s, new FieldInsnNode(Opcodes.PUTFIELD, food, "isMeat", "Z")), s);
        }
    }

    /** The portal members 1.16 dropped (rectangles instead of a pattern match). */
    @Test
    void portalsAsPatterns() {
        String forcer = MC + "world/level/portal/PortalForcer", entity = "L" + MC + "world/entity/Entity;", vec = "L" + MC + "world/phys/Vec3;";
        String dir = "L" + MC + "core/Direction;", pos = "L" + MC + "core/BlockPos;";
        String match = MC + "world/level/block/state/pattern/BlockPattern$BlockPatternMatch";
        String info = "Lorg/kylebeep/legacyconnector/v1_15_2/migrate/LegacyPatternPortalInfo1152;";
        for (String s : OLD) {
            assertEquals(List.of("Portals1152.findAndMoveToPortal"), call(s, forcer, "findAndMoveToPortal", "(" + entity + "F)Z"), s);
            assertEquals(List.of("Portals1152.createPortal"), call(s, forcer, "createPortal", "(" + entity + ")Z"), s);
            assertEquals(List.of("Portals1152.findPortal"), call(s, forcer, "findPortal", "(" + pos + vec + dir + "DDZ)" + info), s);
            assertEquals(List.of("Portals1152.output"), call(s, match, "getPortalOutput", "(" + dir + pos + "D" + vec + "D)" + info), s);
            for (String owner : List.of("world/entity/Entity", "world/entity/player/Player", "server/level/ServerPlayer")) {
                assertEquals(List.of("Portals1152.entranceOffset"), call(s, MC + owner, "getPortalEntranceOffset", "()" + vec), s + owner);
                assertEquals(List.of("Portals1152.entranceForwards"), call(s, MC + owner, "getPortalEntranceForwards", "()" + dir), s + owner);
            }
        }
    }

    @Test
    void functionsNestsAndSprinting() {
        String manager = MC + "server/ServerFunctionManager", player = MC + "client/player/LocalPlayer", map = "Ljava/util/Map;";
        for (String s : OLD) {
            assertEquals(List.of("Functions1152.functions"), call(s, manager, "getFunctions", "()" + map), s);
            assertEquals(List.of("Functions1152.functions"), fieldCalls(s, manager, Opcodes.GETFIELD, "functions", map), s);
            assertEquals(List.of("Functions1152.setFunctions"), fieldCalls(s, manager, Opcodes.PUTFIELD, "functions", map), s);
        }
        for (String s : List.of("1.15.2", "1.16.5", "1.17.1")) {
            assertEquals(List.of("Misc1171.beehiveDirections"), insn(s, new FieldInsnNode(Opcodes.GETSTATIC, MC + "world/level/block/BeehiveBlock", "SPAWN_DIRECTIONS",
                    "[L" + MC + "core/Direction;")), s);
        }
        for (String s : List.of("1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19.2")) {
            assertEquals(List.of("ClientGaps1192.sprintTime"), fieldCalls(s, player, Opcodes.GETFIELD, "sprintTime", "I"), s);
            assertEquals(List.of("ClientGaps1192.setSprintTime"), fieldCalls(s, player, Opcodes.PUTFIELD, "sprintTime", "I"), s);
        }
        for (String s : List.of("1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.20.1")) {
            boolean old = !s.equals("1.17.1") && !s.equals("1.20.1");   // 1.17 gave an entry the depth and the trace
            // new CommandFunction(id, entries): the class is an interface now
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
            String function = MC + "commands/functions/CommandFunction";
            m.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.NEW, function));
            m.instructions.add(new InsnNode(Opcodes.DUP));
            m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
            m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, function, "<init>",
                    "(L" + MC + "resources/ResourceLocation;[Lorg/kylebeep/legacyconnector/" + (old ? "v1_16_5/migrate/FunctionEntry1165" : "v1_20_1/migrate/FunctionEntry1201") + ";)V", false));
            m.instructions.add(new InsnNode(Opcodes.POP));
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            migrate(s, "java/lang/Object", m);
            assertEquals(List.of(old ? "Misc1165.commandFunction" : "CommandFunctionCompat.function"), calls(m), s);
        }
    }

    @Test
    void ridingUnderWater() {
        String pig = ENTITY + "animal/Pig", rider = "(L" + ENTITY + "Entity;)Z";
        for (String source : List.of("1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2")) {
            assertEquals(List.of("SuperCalls.forward", "Pig.dismountsUnderwater", "Entities1192.rider", "Own.canBeRiddenInWater", "Entities1192.dismounts"),
                    calls(override(source, pig, "canBeRiddenInWater", rider, "dismountsUnderwater", "()Z")), source);
        }
        for (String source : List.of("1.14.4", "1.16.5", "1.19.2")) {
            assertEquals(List.of("SuperCalls.forward", "Pig.dismountsUnderwater", "Own.rideableUnderWater", "Entities1192.dismounts"),
                    calls(override(source, pig, "rideableUnderWater", "()Z", "dismountsUnderwater", "()Z")), source);
            assertEquals(List.of("OldMembers1152.rideableUnderWater"), call(source, pig, "rideableUnderWater", "()Z"));
        }
    }

    @Test
    void sprintingParticlesAndPlayers() {
        String pig = ENTITY + "animal/Pig", player = ENTITY + "player/Player";
        rows(HELPER + "updateSprintingState", pig, "updateSprintingState", "()V");
        rows(HELPER + "isRespawnForced", player, "isRespawnForced", "()Z");
        rows("Entities1165.resetPos", player, "resetPos", "()V");
        rows("OldMembers1152.checkMovementStatistics", player, "checkMovementStatistics", "(DDD)V");
        for (String source : OLD) {
            assertEquals(List.of("Own.updateSprintingState"), calls(override(source, pig, "updateSprintingState", "()V", "spawnSprintParticle", "()V")));
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, pig, "updateSprintingState", "()V", false));
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            migrate(source, pig, m);
            assertEquals(List.of("Pig.spawnSprintParticle"), calls(m));
        }
    }
}
