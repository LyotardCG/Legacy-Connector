package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.phys.Vec3;

/** Small Minecraft 1.15.2 calls whose 1.21.1 form differs ({@code forward/1.15.2/mc-calls.tsv}): constructors that became factories, moved getters. */
public final class Misc1152 {
    private Misc1152() {}

    /** {@code new BlockPos(entity)}: the block the entity stands in. */
    public static BlockPos blockPos(Entity entity) {
        return entity.blockPosition();
    }

    /** {@code new Vec3(Vec3i)}: the corner of the block position (1.15 did not centre it). */
    public static Vec3 vec3(Vec3i v) {
        return Vec3.atLowerCornerOf(v);
    }

    /** {@code new BlockPos.MutableBlockPos(BlockPos)}. */
    public static BlockPos.MutableBlockPos mutable(BlockPos pos) {
        return pos.mutable();
    }

    /** {@code new BlockPos.MutableBlockPos(Entity)}. */
    public static BlockPos.MutableBlockPos mutable(Entity entity) {
        return entity.blockPosition().mutable();
    }

    /** {@code world.getSeed()} on any 1.15 world: the server level's or the generation region's seed, 0 on a client level (1.15 sent none either). */
    public static long seed(LevelReader level) {
        if (level instanceof WorldGenLevel g) return g.getSeed();
        return 0L;
    }

    /** {@code server.getLevelIdName()} (the world's folder / level name). */
    public static String levelIdName(MinecraftServer server) {
        return server.getWorldData().getLevelName();
    }

    /** An empty message for a 1.15 widget constructor that had none (sliders). */
    public static Component empty() {
        return Component.empty();
    }

    /** {@code blockEntity.load(tag)} called from outside the block entity: 1.21.1's public load (the registry access of its level). */
    public static void loadBlockEntity(net.minecraft.world.level.block.entity.BlockEntity be, net.minecraft.nbt.CompoundTag tag) {
        org.kylepitcock.legacyconnector.v1_16_5.migrate.BlockEntity1165.load(be, be.getBlockState(), tag);
    }

    /** {@code Block.Properties.lightValue(int)} (Mojang 1.15: lightLevel(int)): 1.16 takes the light per state. */
    public static net.minecraft.world.level.block.state.BlockBehaviour.Properties lightLevel(net.minecraft.world.level.block.state.BlockBehaviour.Properties properties, int light) {
        return properties.lightLevel(state -> light);
    }

    /**
     * Forge 1.15's {@code FMLServerStartingEvent.getCommandDispatcher()} (commands were registered there; 1.16 added RegisterCommandsEvent): the server's
     * dispatcher, which holds the commands NeoForge registered before this event, so the mod's commands join them.
     */
    public static com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> commandDispatcher(net.neoforged.neoforge.event.server.ServerStartingEvent event) {
        return event.getServer().getCommands().getDispatcher();
    }

    /** {@code levelAccessor.getLevel()} (1.15 IWorld.getWorld()): the level itself, a server level accessor's level, else null (no level behind it). */
    public static net.minecraft.world.level.Level level(net.minecraft.world.level.LevelAccessor accessor) {
        if (accessor instanceof net.minecraft.world.level.Level level) return level;
        if (accessor instanceof net.minecraft.world.level.ServerLevelAccessor server) return server.getLevel();
        return null;
    }

    /** 1.15's static {@code Block.isFaceSturdy(state, level, pos, face)}: the state's own test since 1.16. */
    public static boolean isFaceSturdy(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                                       net.minecraft.core.Direction face) {
        return state.isFaceSturdy(level, pos, face);
    }

    /** {@code new LightningBoltEntity(level, x, y, z, effectOnly)}: 1.16 made it an ordinary entity of its type. */
    public static net.minecraft.world.entity.LightningBolt lightningBolt(net.minecraft.world.level.Level level, double x, double y, double z, boolean effectOnly) {
        net.minecraft.world.entity.LightningBolt bolt = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(level);
        bolt.moveTo(x, y, z);
        bolt.setVisualOnly(effectOnly);
        return bolt;
    }

    /** {@code serverLevel.addGlobalEntity(bolt)}: lightning is added like any entity since 1.16. */
    public static void addGlobalEntity(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.LightningBolt bolt) {
        level.addFreshEntity(bolt);
    }

    /** Forge 1.15's {@code LazyOptional.filter} answered a LazyOptional (Forge 1.16: an Optional). */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static legacyconnector.v1_20_1.net.minecraftforge.common.util.LazyOptional lazyFilter(legacyconnector.v1_20_1.net.minecraftforge.common.util.LazyOptional optional,
                                                                                                legacyconnector.v1_20_1.net.minecraftforge.common.util.NonNullPredicate predicate) {
        return optional.filter(predicate).isPresent() ? optional : legacyconnector.v1_20_1.net.minecraftforge.common.util.LazyOptional.empty();
    }

    /** 1.15's {@code NbtUtils.createUUIDTag(uuid)}: the {M, L} compound 1.15 wrote (read back by {@link #loadUUIDTag}). */
    public static net.minecraft.nbt.CompoundTag createUUIDTag(java.util.UUID id) {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putLong("M", id.getMostSignificantBits());
        tag.putLong("L", id.getLeastSignificantBits());
        return tag;
    }

    /** 1.15's {@code NbtUtils.loadUUIDTag(tag)}: the {M, L} compound (1.16's loadUUID reads an int array). */
    public static java.util.UUID loadUUIDTag(net.minecraft.nbt.CompoundTag tag) {
        return new java.util.UUID(tag.getLong("M"), tag.getLong("L"));
    }

    /** 1.15's item interaction answered a boolean (handled or not): 1.16's result. */
    public static net.minecraft.world.InteractionResult interactionResult(boolean handled) {
        return handled ? net.minecraft.world.InteractionResult.SUCCESS : net.minecraft.world.InteractionResult.PASS;
    }

    /** {@code stack.interactEnemy(player, target, hand)} (1.15, a boolean): the stack's interaction since 1.16. */
    public static boolean interactEnemy(net.minecraft.world.item.ItemStack stack, net.minecraft.world.entity.player.Player player,
                                        net.minecraft.world.entity.LivingEntity target, net.minecraft.world.InteractionHand hand) {
        return stack.interactLivingEntity(player, target, hand).consumesAction();
    }

    /** A 1.16 interaction result read back as 1.15's boolean (handled or not). */
    public static boolean consumed(net.minecraft.world.InteractionResult result) {
        return result.consumesAction();
    }

    private static final legacyconnector.v1_20_1.net.minecraftforge.common.PlantType[] PLANT_TYPES = {
            legacyconnector.v1_20_1.net.minecraftforge.common.PlantType.PLAINS, legacyconnector.v1_20_1.net.minecraftforge.common.PlantType.DESERT,
            legacyconnector.v1_20_1.net.minecraftforge.common.PlantType.BEACH, legacyconnector.v1_20_1.net.minecraftforge.common.PlantType.CAVE,
            legacyconnector.v1_20_1.net.minecraftforge.common.PlantType.WATER, legacyconnector.v1_20_1.net.minecraftforge.common.PlantType.NETHER,
            legacyconnector.v1_20_1.net.minecraftforge.common.PlantType.CROP};

    /** Forge 1.15's {@code PlantType.values()} (an enum then; a switch over it reads this): the seven built-in types in the enum's order. */
    public static legacyconnector.v1_20_1.net.minecraftforge.common.PlantType[] plantTypes() {
        return PLANT_TYPES.clone();
    }

    /** {@code plantType.ordinal()}: the index in {@link #plantTypes()}, a mod-created type after them (by its name, stable for the run). */
    public static int plantOrdinal(legacyconnector.v1_20_1.net.minecraftforge.common.PlantType type) {
        for (int i = 0; i < PLANT_TYPES.length; i++) if (PLANT_TYPES[i] == type) return i;
        return PLANT_TYPES.length + (type.getName().hashCode() & 0xffff);
    }

    /** 1.15's {@code level.containsAnyBlocks(box)} (1.16 removed it): whether any block in the box is not air. */
    public static boolean containsAnyBlocks(net.minecraft.world.level.Level level, net.minecraft.world.phys.AABB box) {
        return net.minecraft.core.BlockPos.betweenClosedStream(box.deflate(1.0E-7)).anyMatch(pos -> !level.getBlockState(pos).isAir());
    }

    /**
     * 1.15's IWorld where 1.16 takes an ISeedReader: a feature placing another feature passes the world it was given (a generation region, a
     * WorldGenLevel), a sapling its ServerLevel (also one).
     */
    public static net.minecraft.world.level.WorldGenLevel genLevel(net.minecraft.world.level.LevelAccessor level) {
        if (level instanceof net.minecraft.world.level.WorldGenLevel g) return g;
        throw new IllegalArgumentException("a 1.15 feature was placed into " + level.getClass().getName() + ", which is no world generation level");
    }

    /**
     * 1.15's {@code server.getResources()} (the reloadable data manager): 1.16's data pack resources' manager, on which a registered loader joins every
     * later data reload (LateReloadListeners1165). A loader registered at server start misses the initial load, which 1.21.1 runs before the server.
     */
    public static net.minecraft.server.packs.resources.ReloadableResourceManager serverResources(net.minecraft.server.MinecraftServer server) {
        return (net.minecraft.server.packs.resources.ReloadableResourceManager)
                org.kylepitcock.legacyconnector.v1_16_5.migrate.Misc1165.serverResourcesOf(server).getResourceManager();
    }

    /** 1.15's {@code server.getStorageSource()}: the saves folder the world is in (1.21.1's server keeps only its own world's access). */
    public static net.minecraft.world.level.storage.LevelStorageSource storageSource(net.minecraft.server.MinecraftServer server) {
        java.nio.file.Path world = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize();
        return net.minecraft.world.level.storage.LevelStorageSource.createDefault(world.getParent());
    }

    /** 1.15's {@code source.getFile(levelId, name)}: the file in the level's folder. */
    public static java.io.File storageFile(net.minecraft.world.level.storage.LevelStorageSource source, String levelId, String name) {
        return source.getBaseDir().resolve(levelId).resolve(name).toFile();
    }

    /** 1.15's {@code setSitting(sit)}: the one flag 1.15 had is 1.16's order and pose. */
    public static void setSitting(net.minecraft.world.entity.TamableAnimal mob, boolean sit) {
        mob.setOrderedToSit(sit);
        mob.setInSittingPose(sit);
    }

    /** 1.15's game event packets took the event's number (1.16: a type object of that number). */
    public static net.minecraft.network.protocol.game.ClientboundGameEventPacket.Type gameEventType(int id) {
        return new net.minecraft.network.protocol.game.ClientboundGameEventPacket.Type(id);
    }

    /** 1.15's {@code modifier.setSerialize(false)} (kept out of saves); 1.16 saves every modifier the mod keeps on the entity. */
    public static net.minecraft.world.entity.ai.attributes.AttributeModifier setSerialize(net.minecraft.world.entity.ai.attributes.AttributeModifier modifier, boolean save) {
        return modifier;
    }

    /** 1.15's {@code block.getTickDelay(level)} (MCP tickRate) on a block that does not declare it: the vanilla default. */
    public static int tickDelay(net.minecraft.world.level.block.Block block, net.minecraft.world.level.LevelReader level) {
        return 10;
    }

    /** 1.15's {@code levelData.getLevelName()} (the world's name; 1.16 kept it on the server's level data only). */
    public static String levelName(net.minecraft.world.level.storage.LevelData data) {
        return data instanceof net.minecraft.world.level.storage.ServerLevelData s ? s.getLevelName() : "";
    }

    /** 1.15's {@code integratedServer.getLevelName()}. */
    public static String serverLevelName(net.minecraft.server.MinecraftServer server) {
        return server.getWorldData().getLevelName();
    }

    /** 1.15's static {@code DamageSource.netherBedExplosion()}: the bad respawn point explosion of the running server's overworld. */
    public static net.minecraft.world.damagesource.DamageSource netherBedExplosion() {
        net.minecraft.server.MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) throw new IllegalStateException("1.15 DamageSource.netherBedExplosion() needs a running server");
        return server.overworld().damageSources().badRespawnPointExplosion(net.minecraft.world.phys.Vec3.ZERO);
    }

    /** 1.15's {@code projectile.owner} field (a living entity; 1.16 keeps any entity as the owner). */
    public static net.minecraft.world.entity.LivingEntity projectileOwner(net.minecraft.world.entity.projectile.AbstractHurtingProjectile projectile) {
        return projectile.getOwner() instanceof net.minecraft.world.entity.LivingEntity living ? living : null;
    }

    public static void setProjectileOwner(net.minecraft.world.entity.projectile.AbstractHurtingProjectile projectile, net.minecraft.world.entity.LivingEntity owner) {
        projectile.setOwner(owner);
    }
}
