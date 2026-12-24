package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;

/**
 * Helpers of {@code mixin-targets.tsv}: the old arguments a 1.20.1 mixin handler expects, rebuilt from what the 1.21.1 target method passes
 * (see {@code TargetRemap} in the loader), and the Forge particle render call.
 */
public final class MixinTargetCompat {
    private MixinTargetCompat() {}

    /** The {@code PoseStack} parameter 1.21.1 dropped from {@code LevelRenderer.renderLevel} and {@code ParticleEngine.render}: an empty stack (the camera matrices are passed separately now). */
    public static PoseStack freshPoseStack() {
        return new PoseStack();
    }

    /** {@code renderLevel}'s {@code float partialTick}: the delta tracker's. */
    public static float partialTick(DeltaTracker tracker) {
        return tracker.getGameTimeDeltaPartialTick(false);
    }

    /** The old {@code float} colour channels of a packed ARGB {@code int} (1.21.1 passes one packed colour where 1.20.1 took four floats). */
    public static float colorRed(int argb) {
        return (argb >> 16 & 255) / 255.0F;
    }

    public static float colorGreen(int argb) {
        return (argb >> 8 & 255) / 255.0F;
    }

    public static float colorBlue(int argb) {
        return (argb & 255) / 255.0F;
    }

    public static float colorAlpha(int argb) {
        return (argb >>> 24) / 255.0F;
    }

    /** The packed colour with a channel a mixin replaced ({@code rewrap} rows); unchanged while the channel's float is the one it was read as. */
    public static int withRed(int argb, float red) {
        return red == colorRed(argb) ? argb : argb & 0xFF00FFFF | channel(red) << 16;
    }

    public static int withGreen(int argb, float green) {
        return green == colorGreen(argb) ? argb : argb & 0xFFFF00FF | channel(green) << 8;
    }

    public static int withBlue(int argb, float blue) {
        return blue == colorBlue(argb) ? argb : argb & 0xFFFFFF00 | channel(blue);
    }

    public static int withAlpha(int argb, float alpha) {
        return alpha == colorAlpha(argb) ? argb : argb & 0x00FFFFFF | channel(alpha) << 24;
    }

    /** A float channel as the packed colour holds it (1.21.1's {@code FastColor.as8BitChannel}). */
    private static int channel(float value) {
        return net.minecraft.util.Mth.clamp(net.minecraft.util.FastColor.as8BitChannel(value), 0, 255);
    }

    /**
     * 1.16-1.20 {@code GrindstoneMenu.removeNonCurses(stack, damage, count)} set the damage and count it was given on its copy; 1.21.1's
     * {@code removeNonCursesFrom(stack)} gets a copy that already holds them. The damage and count read from it, and a replaced value put back
     * ({@code rewrap}; 1.16 removed the damage when it was not above 0).
     */
    public static int stackDamage(net.minecraft.world.item.ItemStack stack) {
        return stack.getDamageValue();
    }

    public static int stackCount(net.minecraft.world.item.ItemStack stack) {
        return stack.getCount();
    }

    public static net.minecraft.world.item.ItemStack withStackDamage(net.minecraft.world.item.ItemStack stack, int damage) {
        if (damage != stack.getDamageValue()) stack.setDamageValue(Math.max(damage, 0));
        return stack;
    }

    public static net.minecraft.world.item.ItemStack withStackCount(net.minecraft.world.item.ItemStack stack, int count) {
        if (count != stack.getCount()) stack.setCount(count);
        return stack;
    }

    /** The {@code DataFixer} parameter 1.21.1 dropped ({@code PrimaryLevelData.parse}): the game's data fixer, which 1.20.1 passed there. */
    public static com.mojang.datafixers.DataFixer dataFixer() {
        return net.minecraft.util.datafix.DataFixers.getDataFixer();
    }

    /** The {@code LevelVersion} parameter 1.21.1 dropped from {@code PrimaryLevelData.parse}: read from the level data, as 1.20.1's caller did. */
    public static net.minecraft.world.level.storage.LevelVersion levelVersion(com.mojang.serialization.Dynamic<?> levelData) {
        return net.minecraft.world.level.storage.LevelVersion.parse(levelData);
    }

    /** An {@code int} parameter 1.21.1 dropped (a tick count such as {@code ChatComponent.addMessage}'s): zero. */
    public static int zeroInt() {
        return 0;
    }

    /**
     * Forge 1.19.2's last {@code ModelBlockRenderer.tesselateBlock} argument {@code queryModelSpecificData}: the chunk compiler passed true, and the
     * 1.21.1 renderer always asks the model for its data, so a hook's copy of the old argument reads true.
     */
    public static boolean queryModelSpecificData() {
        return true;
    }

    /**
     * The {@code CompoundTag} parameter 1.21.1 removed from {@code Mob.finalizeSpawn} (spawn-time entity data), and Forge 1.20.1's capability data of
     * {@code new ItemStack(item, count, capNbt)}: none.
     */
    public static net.minecraft.nbt.CompoundTag nullTag() {
        return null;
    }

    /** {@code appendHoverText(ItemStack, Level, ...)} became {@code (ItemStack, Item.TooltipContext, ...)}: the context's level (null on the main menu, like before). */
    // 1.20.1's Pack(id, required, resources, title, info, compatibility, position, fixedPosition, source) is 1.21.1's
    // Pack(location, resources, metadata, selectionConfig): the old arguments, read from the new ones

    public static String packId(net.minecraft.server.packs.PackLocationInfo location) {
        return location.id();
    }

    public static net.minecraft.network.chat.Component packTitle(net.minecraft.server.packs.PackLocationInfo location) {
        return location.title();
    }

    public static net.minecraft.server.packs.repository.PackSource packSource(net.minecraft.server.packs.PackLocationInfo location) {
        return location.source();
    }

    public static boolean packRequired(net.minecraft.server.packs.PackSelectionConfig config) {
        return config.required();
    }

    public static net.minecraft.server.packs.repository.Pack.Position packPosition(net.minecraft.server.packs.PackSelectionConfig config) {
        return config.defaultPosition();
    }

    public static boolean packFixedPosition(net.minecraft.server.packs.PackSelectionConfig config) {
        return config.fixedPosition();
    }

    public static net.minecraft.server.packs.repository.PackCompatibility packCompatibility(net.minecraft.server.packs.repository.Pack.Metadata metadata) {
        return metadata.compatibility();
    }

    /** Forge 1.19.2's pack supplier ({@code Supplier<PackResources>}): 1.21.1's opened at the pack's location. */
    public static java.util.function.Supplier<net.minecraft.server.packs.PackResources> packResourcesSupplier(
            net.minecraft.server.packs.repository.Pack.ResourcesSupplier resources, net.minecraft.server.packs.PackLocationInfo location) {
        return () -> resources.openPrimary(location);
    }

    public static net.minecraft.network.chat.Component packDescription(net.minecraft.server.packs.repository.Pack.Metadata metadata) {
        return metadata.description();
    }

    public static boolean packHidden(net.minecraft.server.packs.repository.Pack.Metadata metadata) {
        return metadata.isHidden();
    }

    /** The 1.20.1 one-method supplier ({@code open(id)}) over 1.21.1's, which opens a pack by its location. */
    public static LegacyResourcesSupplier legacyPackSupplier(net.minecraft.server.packs.repository.Pack.ResourcesSupplier resources,
            net.minecraft.server.packs.PackLocationInfo location) {
        return id -> resources.openPrimary(id.equals(location.id()) ? location
                : new net.minecraft.server.packs.PackLocationInfo(id, location.title(), location.source(), location.knownPackInfo()));
    }

    /** 1.20.1's {@code FilePackResources.file}: the zip file of the pack (1.21.1 keeps it in the pack's shared zip access). */
    public static java.io.File filePackFile(net.minecraft.server.packs.FilePackResources pack) {
        var access = ((org.kylepitcock.legacyconnector.mixin.FilePackResourcesAccess) pack).legacyconnector$zipFileAccess();
        return ((org.kylepitcock.legacyconnector.mixin.SharedZipFileAccessAccess) access).legacyconnector$file();
    }

    /** A write of 1.20.1's {@code FilePackResources.file} (a final field there): nothing to change, the pack keeps its zip. */
    public static void filePackFileSet(net.minecraft.server.packs.FilePackResources pack, java.io.File file) {
    }

    /** 1.19.2's {@code BlockModel.getMaterials(getter, missingTextures)} collected missing textures into the set; 1.21.1's resolveParents reports none. */
    public static java.util.Set<?> noMissingMaterials() {
        return new java.util.HashSet<>();
    }

    /** The int map id 1.20.1 passed (1.21.1: a {@code MapId}). */
    public static int mapIdInt(net.minecraft.world.level.saveddata.maps.MapId id) {
        return id.id();
    }

    /** {@code Operation} of 1.20.1's {@code mapRenderer.update(int id, data)} over the wrapped {@code update(MapId, data)}. */
    public static com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> mapUpdate(com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
        return args -> original.call(args[0], new net.minecraft.world.level.saveddata.maps.MapId((Integer) args[1]), args[2]);
    }

    /** The potion 1.20.1's {@code potion.getName(prefix)} was called on, from 1.21.1's {@code Potion.getName(potion, prefix)}: none was 1.20.1's empty potion, which the layer reads as water. */
    public static net.minecraft.world.item.alchemy.Potion potionOf(java.util.Optional<net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion>> potion) {
        return potion.map(net.minecraft.core.Holder::value).orElseGet(() -> net.minecraft.world.item.alchemy.Potions.WATER.value());
    }

    /**
     * {@code Operation} of 1.20.1's {@code potion.getName(prefix)} over the wrapped {@code Potion.getName(potion, prefix)}: the potion the call had when the
     * handler passes it back (no potion stays none), else that potion's holder.
     */
    public static com.llamalad7.mixinextras.injector.wrapoperation.Operation<String> potionName(com.llamalad7.mixinextras.injector.wrapoperation.Operation<String> original,
            java.util.Optional<net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion>> was) {
        return args -> {
            Object potion = args[0];
            java.util.Optional<net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion>> holder = potion == potionOf(was) ? was
                    : java.util.Optional.of(net.minecraft.core.registries.BuiltInRegistries.POTION.wrapAsHolder((net.minecraft.world.item.alchemy.Potion) potion));
            return original.call(holder, args[1]);
        };
    }

    /** The 1.20.1 mob type of an attacked entity (EnchantmentHelper.getDamageBonus took it; modifyDamage takes the entity): undefined for one that is not living. */
    public static LegacyMobType mobTypeOf(net.minecraft.world.entity.Entity entity) {
        return entity instanceof net.minecraft.world.entity.LivingEntity living ? MiscCompat.getMobType(living) : LegacyMobType.UNDEFINED;
    }

    public static net.minecraft.world.level.Level levelOf(net.minecraft.world.item.Item.TooltipContext context) {
        return context.level();
    }

    /**
     * {@code Block.appendHoverText(ItemStack, BlockGetter, ...)} became {@code (ItemStack, Item.TooltipContext, ...)}: the context's level as the old
     * {@code BlockGetter} parameter (a wrapper handler calls the helper with the old parameter's exact type as its return type).
     */
    public static net.minecraft.world.level.BlockGetter blockGetterOf(net.minecraft.world.item.Item.TooltipContext context) {
        return context.level();
    }

    /**
     * Forge 1.20.1's {@code Entity.updateFluidHeightAndDoFluidPushing(Predicate<FluidState>)} (which fluids to update) became NeoForge's no-argument method,
     * which updates every fluid type: a predicate that accepts every fluid.
     */
    public static java.util.function.Predicate<?> anyFluid() {
        return fluid -> true;
    }

    /** A {@code boolean} parameter 1.21.1 dropped: false. */
    public static boolean noFlag() {
        return false;
    }

    /**
     * 1.20.1's fishing speed bonus ({@code EnchantmentHelper.getFishingSpeedBonus(stack)}, the Lure level: the hook waits 5 seconds less per level) from
     * 1.21.1's fishing time reduction in seconds ({@code getFishingTimeReduction}, Lure: 5 per level).
     */
    public static int fishingSpeedLevel(float seconds) {
        return (int) (seconds / 5.0F);
    }

    /** The seconds after a handler answered {@code level} for {@link #fishingSpeedLevel} of {@code seconds}: each level it added is 5 seconds more. */
    public static float fishingSpeedSeconds(int level, float seconds) {
        return seconds + (level - fishingSpeedLevel(seconds)) * 5.0F;
    }

    /**
     * A {@code boolean} parameter 1.21.1 dropped because its method now always does that part: true ({@code Block.dropResources(..., boolean dropXp)}; the
     * six-argument 1.21.1 method always spawns the experience).
     */
    public static boolean trueFlag() {
        return true;
    }

    /**
     * The hand of 1.20.1's {@code BlockBehaviour.use(..., InteractionHand, ...)}: 1.21.1 calls {@code useWithoutItem} only for the main hand (after
     * {@code useItemOn} passed to the default interaction, {@code ServerPlayerGameMode.useItemOn}, {@code MultiPlayerGameMode.performUseItemOn}).
     */
    public static net.minecraft.world.InteractionHand mainHand() {
        return net.minecraft.world.InteractionHand.MAIN_HAND;
    }

    /** An icon stream 1.20.1's {@code Window.setIcon(InputStream, InputStream)} got; 1.21.1 reads the icons from a pack itself: none. */
    public static java.io.InputStream noStream() {
        return null;
    }

    /** A 1.21.1 {@code useItemOn} result as 1.20.1's {@code use} answered it ({@code ItemInteractionResult.result()}). */
    public static Object oldInteractionResult(Object result) {
        return result instanceof net.minecraft.world.ItemInteractionResult r ? r.result() : result;
    }

    /**
     * The {@code ItemInteractionResult} of a 1.20.1 {@code use} result a handler set; an unchanged result keeps 1.21.1's own (PASS_TO_DEFAULT stays). A PASS
     * the handler set means the block did nothing with the click: the default block interaction is skipped too, the item is used next, as 1.20.1 did after a PASS.
     */
    public static Object itemInteractionResult(Object result, Object original) {
        if (original instanceof net.minecraft.world.ItemInteractionResult o && o.result() == result) return original;
        if (!(result instanceof net.minecraft.world.InteractionResult r)) return original;
        return switch (r) {
            case SUCCESS, SUCCESS_NO_ITEM_USED -> net.minecraft.world.ItemInteractionResult.SUCCESS;
            case CONSUME -> net.minecraft.world.ItemInteractionResult.CONSUME;
            case CONSUME_PARTIAL -> net.minecraft.world.ItemInteractionResult.CONSUME_PARTIAL;
            case PASS -> net.minecraft.world.ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            case FAIL -> net.minecraft.world.ItemInteractionResult.FAIL;
        };
    }

    /** Forge's {@code changeDimension(ServerLevel, ITeleporter)}: 1.21.1's {@code DimensionTransition} holds what the teleporter decided; no teleporter object. */
    public static legacyconnector.v1_20_1.net.minecraftforge.common.util.ITeleporter noTeleporter() {
        return null;
    }

    /** Forge's trade loading got the server start event; NeoForge's {@code postVillagerEvents} gets the registries: no event object exists there. */
    public static net.neoforged.neoforge.event.server.ServerAboutToStartEvent noServerAboutToStart() {
        return null;
    }

    /** 1.20.1 {@code IOWorker}'s name argument: the storage type of 1.21.1's {@code RegionStorageInfo} ({@code chunk}, {@code poi}, {@code entities}). */
    public static String storageName(net.minecraft.world.level.chunk.storage.RegionStorageInfo info) {
        return info == null ? null : info.type();
    }

    /** The colour of a 1.21.1 {@code TextColor.parseColor} result, as 1.20.1 answered it: the colour, or null when the text was not one. */
    public static Object colorOfResult(Object result) {
        return result instanceof com.mojang.serialization.DataResult<?> r ? r.result().orElse(null) : null;
    }

    /** The {@code DataResult} of a colour a 1.20.1 {@code parseColor} handler answered: the colour as a success, null as an error; unchanged keeps 1.21.1's own. */
    public static Object colorResult(Object color, Object original) {
        if (original instanceof com.mojang.serialization.DataResult<?> o && o.result().orElse(null) == color) return original;
        if (color instanceof net.minecraft.network.chat.TextColor c) return com.mojang.serialization.DataResult.success(c, com.mojang.serialization.Lifecycle.stable());
        return original instanceof com.mojang.serialization.DataResult<?> o && o.isError() ? original
                : com.mojang.serialization.DataResult.error(() -> "Invalid color");
    }

    /**
     * 1.20.1's {@code RenderType.end(BufferBuilder, int, int, int)} drew the builder's contents; 1.21.1's {@code draw(MeshData)} gets the finished mesh,
     * and no builder exists at that point: none (typed as the translated 1.20.1 class, {@link CompatBufferBuilder}, the handler's parameter).
     */
    public static CompatBufferBuilder noBuffer() {
        return null;
    }

    /** 1.20.1's {@code onDisconnect(Component reason)}: the reason of 1.21.1's {@code DisconnectionDetails}. */
    public static net.minecraft.network.chat.Component disconnectReason(net.minecraft.network.DisconnectionDetails details) {
        return details.reason();
    }

    /** 1.18.2's {@code ServerLevel} constructor took the dimension type's holder; 1.21.1 takes the level stem holding it. */
    public static net.minecraft.core.Holder<net.minecraft.world.level.dimension.DimensionType> stemTypeHolder(net.minecraft.world.level.dimension.LevelStem stem) {
        return stem == null ? null : stem.type();
    }

    /**
     * 1.18.2's {@code SurfaceSystem} constructor took the noise registry, the world seed and the random algorithm; 1.21.1 takes a {@code RandomState}
     * and its positional random factory. The registry is the server's, the seed the world's (the random state does not keep it; 0 without a server).
     */
    public static net.minecraft.core.Registry<net.minecraft.world.level.levelgen.synth.NormalNoise.NoiseParameters> noiseRegistry(net.minecraft.world.level.levelgen.RandomState randomState) {
        net.minecraft.server.MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return server == null ? null : server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.NOISE);
    }

    public static long worldSeed(net.minecraft.world.level.levelgen.RandomState randomState) {
        net.minecraft.server.MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return server == null ? 0L : server.getWorldData().worldGenOptions().seed();
    }

    public static net.minecraft.world.level.levelgen.WorldgenRandom.Algorithm randomAlgorithm(net.minecraft.world.level.levelgen.PositionalRandomFactory factory) {
        return factory instanceof net.minecraft.world.level.levelgen.XoroshiroRandomSource.XoroshiroPositionalRandomFactory
                ? net.minecraft.world.level.levelgen.WorldgenRandom.Algorithm.XOROSHIRO : net.minecraft.world.level.levelgen.WorldgenRandom.Algorithm.LEGACY;
    }

    /** 1.20.1 passed a {@code Potion}, 1.21.1 passes its holder ({@code PotionBrewing.Builder.addMix}). */
    public static net.minecraft.world.item.alchemy.Potion potionHolderOf(net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion> potion) {
        return potion == null ? null : potion.value();
    }

    /** 1.20.1 passed a {@code MobEffect}, 1.21.1 passes its holder. */
    public static net.minecraft.world.effect.MobEffect effectOf(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
        return effect.value();
    }

    /**
     * A target that returned a value in 1.20.1 and returns void now: the old handler takes a {@code CallbackInfoReturnable}, made from the new target's
     * {@code CallbackInfo} (same id and cancellability, no value).
     */
    public static org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Object> returnableOf(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        return new org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<>(ci.getId(), ci.isCancellable(), null);
    }

    /**
     * A returnable for a handler of an old boolean "did it break" result that now runs where the new target breaks the item ({@code breakAt}): the answer
     * starts as {@code true}, since the target is about to break it.
     */
    public static org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Object> returnableBreaking(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        return new org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<>(ci.getId(), ci.isCancellable(), Boolean.TRUE);
    }

    /** After such a handler: an answer of {@code false} ("it did not break") skips the break; {@code true} lets the target go on. */
    public static void propagateBreak(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Object> cir, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (Boolean.FALSE.equals(cir.getReturnValue()) && ci.isCancellable()) ci.cancel();
    }

    /** The {@code RandomSource} 1.20.1's {@code ItemStack.hurt} was given (the level's; 1.21.1 takes the level). */
    public static net.minecraft.util.RandomSource levelRandom(net.minecraft.server.level.ServerLevel level) {
        return level.getRandom();
    }

    /** The {@code ServerPlayer} (or null) 1.20.1 passed where 1.21.1 passes any living entity. */
    public static net.minecraft.server.level.ServerPlayer serverPlayerOf(net.minecraft.world.entity.LivingEntity entity) {
        return entity instanceof net.minecraft.server.level.ServerPlayer p ? p : null;
    }

    /** The entity id 1.20.1's {@code ClientLevel.addEntity(int, Entity)} was given (1.21.1 reads it from the entity). */
    public static int entityId(net.minecraft.world.entity.Entity entity) {
        return entity.getId();
    }

    /** The packet consumer 1.20.1's {@code ServerEntity.sendPairingData} was given: 1.21.1 passes NeoForge's acceptor of packets and payloads. */
    public static java.util.function.Consumer<net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener>> packetSink(
            net.neoforged.neoforge.network.bundle.PacketAndPayloadAcceptor<net.minecraft.network.protocol.game.ClientGamePacketListener> acceptor) {
        return acceptor::accept;
    }

    /** After the old handler ran: a cancelled returnable cancels the info (the return value of a void target is dropped). */
    public static void propagate(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Object> cir, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (cir.isCancelled() && ci.isCancellable()) ci.cancel();
    }

    /** 1.20.1 {@code ReloadableServerResources.loadResources} took the frozen registry access that 1.21.1's layered one composes. */
    public static net.minecraft.core.RegistryAccess.Frozen compositeAccess(net.minecraft.core.LayeredRegistryAccess<?> layered) {
        return layered == null ? null : layered.compositeAccess();
    }

    /** 1.20.1 {@code ReloadableServerResources.updateRegistryTags(RegistryAccess)}: the access 1.21.1's no-argument method updates (the resources' full registries). */
    public static net.minecraft.core.RegistryAccess registryAccessOf(Object resources) {
        return ((net.minecraft.server.ReloadableServerResources) resources).fullRegistries().get();
    }

    /** 1.20.1 {@code RegistryDataLoader.loadRegistryContents} was given the registry's key next to the registry. */
    public static net.minecraft.resources.ResourceKey<?> registryKey(net.minecraft.core.WritableRegistry<?> registry) {
        return registry.key();
    }

    /** {@code renderLevel}'s {@code long finishNanoTime} (a frame limiter budget): gone in 1.21.1, no deadline. */
    public static long noTime() {
        return 0L;
    }

    /** The buffer source Forge's {@code ParticleEngine.render} took (the level renderer's). */
    public static MultiBufferSource.BufferSource particleBuffers() {
        return Minecraft.getInstance().renderBuffers().bufferSource();
    }

    /**
     * Forge 1.20.1's {@code ParticleEngine.render(PoseStack, BufferSource, LightTexture, Camera, float, Frustum)} drew the particles before the entities (the
     * opaque ones; the vanilla pass followed). 1.21.1's engine splits the passes itself by {@code ParticleRenderType.isTranslucent}: the call draws the
     * opaque types and the types of mods (which the 1.20.1 call drew too and filter themselves, like Photon's layers), vanilla's translucent ones come in the
     * level renderer's own passes.
     */
    public static void particleRenderOpaque(ParticleEngine engine, PoseStack poseStack, MultiBufferSource.BufferSource buffers, LightTexture light, Camera camera,
            float partialTick, Frustum frustum) {
        engine.render(light, camera, partialTick, frustum, type -> !type.isTranslucent() || !type.getClass().getName().startsWith("net.minecraft."));
    }

    /**
     * A mod particle's 1.20.1 {@code shouldCull()} (Forge's frustum switch of {@code ParticleEngine.render}) as the 1.21.1 render box: 1.21.1's engine culls by
     * {@code getRenderBoundingBox} alone, so a particle that opted out of culling gets an unbounded box; one that wants culling keeps its bounding box.
     */
    public static net.minecraft.world.phys.AABB renderBox(boolean shouldCull, Object particle) {
        return shouldCull ? ((net.minecraft.client.particle.Particle) particle).getBoundingBox() : net.minecraft.world.phys.AABB.INFINITE;
    }

    /**
     * Forge 1.20.1 {@code Particle.shouldCull()} of Minecraft's own particle classes ({@code super.shouldCull()} in a mod particle's override, which
     * {@link #renderBox} turns into the render box): Forge's default, true (cull by the bounding box). 1.21.1 has no such method.
     */
    public static boolean particleShouldCull(net.minecraft.client.particle.Particle particle) {
        return true;
    }

    private static final java.nio.ByteBuffer NO_INDICES = java.nio.ByteBuffer.allocateDirect(0).order(java.nio.ByteOrder.nativeOrder());

    /**
     * {@code RenderedBuffer.indexBuffer()}: 1.20.1 answered a slice of the builder's memory, empty when the mesh used the shared sequential index
     * (unsorted quads). 1.21.1's {@code MeshData.indexBuffer()} answers null then; code that copies both buffers gets an empty one, as before.
     */
    public static java.nio.ByteBuffer meshIndexBuffer(com.mojang.blaze3d.vertex.MeshData mesh) {
        java.nio.ByteBuffer b = mesh.indexBuffer();
        return b != null ? b : NO_INDICES.duplicate();
    }

    /**
     * {@code RenderedBuffer.isEmpty()} of 1.20.1 and older: whether the builder got no vertices. 1.21.1's {@code build()} answers null instead of an
     * empty mesh, so a null mesh is empty too.
     */
    public static boolean meshIsEmpty(@javax.annotation.Nullable com.mojang.blaze3d.vertex.MeshData mesh) {
        return mesh == null || mesh.drawState().vertexCount() == 0;
    }

    /** Draw states of meshes that got their own index buffer ({@code MeshData.sortQuads}, see {@link #sequentialIndex}); by identity, held weakly. */
    private static final java.util.Set<com.mojang.blaze3d.vertex.MeshData.DrawState> SORTED_DRAW_STATES =
            java.util.Collections.newSetFromMap(new com.google.common.collect.MapMaker().weakKeys().concurrencyLevel(2).makeMap());

    /** Called when a mesh's quads are sorted, which gives it its own index buffer ({@code MeshData.sortQuads}). */
    public static void markSortedIndices(com.mojang.blaze3d.vertex.MeshData.DrawState state) {
        if (state != null) SORTED_DRAW_STATES.add(state);
    }

    /**
     * 1.20.1 {@code RenderedBuffer.DrawState.sequentialIndex()}: true when the mesh draws with the shared sequential index buffer and carries no
     * indices of its own. 1.21.1's draw state lost the flag; a mesh has its own indices only once its quads were sorted
     * ({@code MeshData.sortQuads}), otherwise {@code indexBuffer()} is null and the draw uses {@code RenderSystem.getSequentialBuffer}, as a sequential
     * 1.20.1 mesh did. Code that builds an element buffer from the mesh's own index data unless the flag is set would otherwise upload an empty buffer
     * and draw the full index count from it.
     */
    public static boolean sequentialIndex(com.mojang.blaze3d.vertex.MeshData.DrawState state) {
        return !SORTED_DRAW_STATES.contains(state);
    }

    /** {@code BufferUploader.drawWithShader(RenderedBuffer)} of a builder that wrote no vertex: 1.21.1's {@code build()} answers null for it, 1.20.1's empty buffer drew nothing. */
    public static void uploadShader(com.mojang.blaze3d.vertex.MeshData mesh) {
        if (mesh != null) LightmapColorDraws1201.drawWithShader(mesh);
    }

    /** {@code BufferUploader.draw(RenderedBuffer)}, see {@link #uploadShader}. */
    public static void upload(com.mojang.blaze3d.vertex.MeshData mesh) {
        if (mesh != null) com.mojang.blaze3d.vertex.BufferUploader.draw(mesh);
    }

    /**
     * 1.20.1 passed an {@code Enchantment}, 1.21.1 passes its holder ({@code ItemStack.enchant}, {@code EnchantRandomlyFunction.enchantItem}). The
     * handler's parameter is the layer's {@link LegacyEnchantment} (the translated 1.20.1 class): the holder's legacy enchantment, a mod's replacement
     * of a vanilla one included, as every other conversion answers it.
     */
    /** X row of {@code Player.attack}: what 1.16's sweep test asked {@code instanceof SwordItem} of, the held stack's item. */
    public static Object itemOf(net.minecraft.world.item.ItemStack stack) {
        return stack.getItem();
    }

    /**
     * X row of {@code Player.attack}: 1.16 swept when the held item was a {@code SwordItem}, 1.21.1 when the stack can perform
     * {@code SWORD_SWEEP}. A mod's redirect of the old test answered for the item; where its answer differs from the old test's, it is the mod's
     * change and stands; where it agrees, the stack's own ability answers (an item that sweeps through NeoForge keeps sweeping).
     */
    public static boolean swordSweep(boolean handler, net.minecraft.world.item.ItemStack stack, net.neoforged.neoforge.common.ItemAbility ability) {
        boolean now = stack.canPerformAction(ability);
        if (ability != net.neoforged.neoforge.common.ItemAbilities.SWORD_SWEEP) return now;
        boolean old = stack.getItem() instanceof net.minecraft.world.item.SwordItem;
        return handler != old ? handler : now;
    }

    /**
     * W row of {@code Player.attack}: 1.16 swept the entities in {@code target.getBoundingBox().inflate(1, 0.25, 1)}; 1.21.1 asks
     * {@code stack.getSweepHitBox(player, target)}, whose default is that box. A mod's redirect answered the box before the inflation.
     */
    public static Object sweepBox(Object box) {
        return box instanceof net.minecraft.world.phys.AABB b ? b.inflate(1.0D, 0.25D, 1.0D) : box;
    }

    public static LegacyEnchantment enchantmentOf(net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> enchantment) {
        return LegacyEnchantments.legacy(enchantment);
    }

    /** 1.20.1 passed a {@code GameEvent}, 1.21.1 passes its holder ({@code ServerLevel.gameEvent}, the vibration users' {@code canReceiveVibration}). */
    public static net.minecraft.world.level.gameevent.GameEvent gameEventOf(net.minecraft.core.Holder<net.minecraft.world.level.gameevent.GameEvent> event) {
        return event.value();
    }

    /** 1.20.1 passed a {@code Recipe}, 1.21.1 passes its {@code RecipeHolder} (the recipe book, {@code handlePlaceRecipe}). */
    public static net.minecraft.world.item.crafting.Recipe<?> recipeOf(net.minecraft.world.item.crafting.RecipeHolder<?> holder) {
        return holder.value();
    }

    /**
     * A recipe a {@code @ModifyVariable} put in place of the one {@link #recipeOf} read: its holder, under the id the recipe carries (its own, or the one
     * the layer knows it by, {@link RecipeCompat#getId}), else the id of the recipe it replaces. The same recipe keeps its holder.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static net.minecraft.world.item.crafting.RecipeHolder<?> withRecipe(net.minecraft.world.item.crafting.RecipeHolder<?> holder,
            net.minecraft.world.item.crafting.Recipe<?> recipe) {
        if (holder != null && recipe == holder.value()) return holder;
        if (recipe == null) return null;
        net.minecraft.resources.ResourceLocation id = RecipeCompat.getId(recipe);
        // the placeholder id of a recipe nobody named is no id: the call's own then
        if ((id == null || RecipeCompat.isPlaceholder(id)) && holder != null) id = holder.id();
        return id == null ? holder : new net.minecraft.world.item.crafting.RecipeHolder(id, recipe);
    }

    /** An effect a {@code @ModifyVariable} put in place of the one {@link #effectOf} read: its registry holder (the same effect keeps its holder). */
    public static net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> withEffect(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> holder,
            net.minecraft.world.effect.MobEffect effect) {
        if (holder != null && effect == holder.value()) return holder;
        return effect == null ? null : net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect);
    }

    /**
     * An enchantment a {@code @ModifyVariable} put in place of the one {@link #enchantmentOf} read: its live holder (the same enchantment keeps its
     * holder). One with no holder (no world loaded yet) leaves the call's own enchantment, as a mod's enchantment cannot be named before a world.
     */
    public static net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> withEnchantment(
            net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> holder, LegacyEnchantment enchantment) {
        if (enchantment == null) return null;
        if (holder != null && enchantment.equals(LegacyEnchantments.legacy(holder))) return holder;
        net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> h = HolderCompat.holderOrNullOf(enchantment);
        return h == null ? holder : h;
    }

    /**
     * The enchantment map a {@code @ModifyVariable} answered in place of the one {@link #enchantmentMap} read, as the stack's enchantments: the entries
     * the map holds now (the tooltip flag of the call's own enchantments kept). An entry with no holder (no world yet) is left out.
     */
    public static net.minecraft.world.item.enchantment.ItemEnchantments withEnchantmentMap(net.minecraft.world.item.enchantment.ItemEnchantments enchantments,
            java.util.Map<LegacyEnchantment, Integer> map) {
        if (map == null) return enchantments;
        net.minecraft.world.item.enchantment.ItemEnchantments.Mutable out = new net.minecraft.world.item.enchantment.ItemEnchantments.Mutable(
                enchantments == null ? net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY : enchantments);
        out.removeIf(h -> true);
        for (var e : map.entrySet()) {
            var h = HolderCompat.holderOrNullOf(e.getKey());
            if (h != null && e.getValue() != null) out.set(h, e.getValue());
        }
        return out.toImmutable();
    }

    /** {@code Entity.changeDimension(ServerLevel)} became {@code changeDimension(DimensionTransition)}: the destination level the old handler was handed. */
    public static net.minecraft.server.level.ServerLevel destinationLevel(net.minecraft.world.level.portal.DimensionTransition transition) {
        return transition.newLevel();
    }

    /**
     * A handler of Forge's {@code changeDimension(ServerLevel[, ITeleporter])} that answers another level: Forge searched the entry point after the
     * handler, in the level it answered ({@code Entity.findDimensionEntryPoint} through the vanilla teleporter), while 1.21.1 searched it before, for the
     * level the portal chose. The transition is searched again for the answered level, the way Forge 47 did: the End platform when going to the End, the
     * credits (a player) or the world spawn (anything else) when going from the End to the overworld, otherwise the portal search with the dimension scale,
     * where only the Nether and the levels a Nether portal leads back to have one. Where Forge found no entry point the entity stayed: the transition then
     * keeps it in its own level where it is.
     */
    public static net.minecraft.world.level.portal.DimensionTransition withDestinationLevel(Object self, net.minecraft.world.level.portal.DimensionTransition current,
            net.minecraft.server.level.ServerLevel level) {
        if (level == null || current == null || level == current.newLevel() || !(self instanceof net.minecraft.world.entity.Entity entity)
                || !(entity.level() instanceof net.minecraft.server.level.ServerLevel from)) return current;
        return entryPoint(entity, from, level);
    }

    /** Forge 47's entry point of {@code entity} leaving {@code from} for {@code to}, as a 1.21.1 transition (see {@link #withDestinationLevel}). */
    static net.minecraft.world.level.portal.DimensionTransition entryPoint(net.minecraft.world.entity.Entity entity, net.minecraft.server.level.ServerLevel from,
            net.minecraft.server.level.ServerLevel to) {
        var sound = net.minecraft.world.level.portal.DimensionTransition.PLAY_PORTAL_SOUND;
        boolean player = entity instanceof net.minecraft.server.level.ServerPlayer;
        switch (entryKind(from.dimension(), to.dimension(), player)) {
            case CREDITS -> {
                // Forge's ServerPlayer leaves the End through the win screen (1.21.1's showEndCredits does the same steps): the player is taken out of the
                // level and comes back by respawning, so changeDimension stops at once
                ((net.minecraft.server.level.ServerPlayer) entity).showEndCredits();
                return stay(entity, from);
            }
            case END_PLATFORM -> {
                boolean fromOverworld = from.dimension() == net.minecraft.world.level.Level.OVERWORLD;
                net.minecraft.world.phys.Vec3 at = endArrival(player, fromOverworld);
                net.minecraft.world.level.levelgen.feature.EndPlatformFeature.createEndPlatform(to, endPlatformCenter(at, player), false);
                // a player from the overworld arrives at rest, facing west
                return player && fromOverworld ? new net.minecraft.world.level.portal.DimensionTransition(to, at, net.minecraft.world.phys.Vec3.ZERO, 90f, 0f, sound)
                        : new net.minecraft.world.level.portal.DimensionTransition(to, at, entity.getDeltaMovement(), entity.getYRot(), entity.getXRot(), sound);
            }
            case WORLD_SPAWN -> {
                net.minecraft.core.BlockPos top = to.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, to.getSharedSpawnPos());
                return new net.minecraft.world.level.portal.DimensionTransition(to, new net.minecraft.world.phys.Vec3(top.getX() + 0.5, top.getY(), top.getZ() + 0.5),
                        entity.getDeltaMovement(), entity.getYRot(), entity.getXRot(), sound);
            }
            case PORTAL -> {
                net.minecraft.world.level.portal.DimensionTransition portal = portalEntry(entity, from, to);
                return portal != null ? portal : stay(entity, from);
            }
            default -> {
                return stay(entity, from);
            }
        }
    }

    /** Which of Forge 47's entry points an entity leaving {@code from} for {@code to} gets (its {@code findDimensionEntryPoint} and ServerPlayer's changes). */
    enum EntryKind { CREDITS, END_PLATFORM, WORLD_SPAWN, PORTAL, NONE }

    static EntryKind entryKind(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> from, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> to,
            boolean player) {
        if (from == net.minecraft.world.level.Level.END && to == net.minecraft.world.level.Level.OVERWORLD) return player ? EntryKind.CREDITS : EntryKind.WORLD_SPAWN;
        if (to == net.minecraft.world.level.Level.END) return EntryKind.END_PLATFORM;
        // a portal leads only into or out of the Nether
        return from == net.minecraft.world.level.Level.NETHER || to == net.minecraft.world.level.Level.NETHER ? EntryKind.PORTAL : EntryKind.NONE;
    }

    /** Where Forge put an entity arriving in the End: the middle of the spawn block, a player coming from the overworld one block lower. */
    static net.minecraft.world.phys.Vec3 endArrival(boolean player, boolean fromOverworld) {
        net.minecraft.core.BlockPos spawn = net.minecraft.server.level.ServerLevel.END_SPAWN_POINT;
        return new net.minecraft.world.phys.Vec3(spawn.getX() + 0.5, spawn.getY() - (player && fromOverworld ? 1 : 0), spawn.getZ() + 0.5);
    }

    /**
     * The block 1.21.1's {@code createEndPlatform} builds around (obsidian one below it, air up to two above), matching Forge: a player's platform was built
     * under where it arrived, any other entity's under the spawn block's lower neighbour ({@code ServerLevel.makeObsidianPlatform}).
     */
    static net.minecraft.core.BlockPos endPlatformCenter(net.minecraft.world.phys.Vec3 arrival, boolean player) {
        return player ? net.minecraft.core.BlockPos.containing(arrival) : net.minecraft.server.level.ServerLevel.END_SPAWN_POINT.below();
    }

    /** Forge's portal branch: only into or out of the Nether; the exit portal near the scaled position, a player gets a new one where none is found. */
    private static net.minecraft.world.level.portal.DimensionTransition portalEntry(net.minecraft.world.entity.Entity entity, net.minecraft.server.level.ServerLevel from,
            net.minecraft.server.level.ServerLevel to) {
        boolean toNether = to.dimension() == net.minecraft.world.level.Level.NETHER;
        if (from.dimension() != net.minecraft.world.level.Level.NETHER && !toNether) return null;
        net.minecraft.world.level.border.WorldBorder border = to.getWorldBorder();
        double scale = net.minecraft.world.level.dimension.DimensionType.getTeleportationScale(from.dimensionType(), to.dimensionType());
        net.minecraft.core.BlockPos target = border.clampToBounds(entity.getX() * scale, entity.getY(), entity.getZ() * scale);
        // the portal block the entity came through (Forge's portalEntrancePos); an entity sent by code stands where it is
        net.minecraft.core.BlockPos entrance = entity.portalProcess != null ? entity.portalProcess.getEntryPosition() : entity.blockPosition();
        net.minecraft.world.level.block.state.BlockState entranceState = from.getBlockState(entrance);
        net.minecraft.BlockUtil.FoundRectangle exit;
        net.minecraft.world.level.portal.DimensionTransition.PostDimensionTransition post;
        java.util.Optional<net.minecraft.core.BlockPos> found = to.getPortalForcer().findClosestPortalPosition(target, toNether, border);
        if (found.isPresent()) {
            net.minecraft.core.BlockPos at = found.get();
            net.minecraft.world.level.block.state.BlockState state = to.getBlockState(at);
            exit = net.minecraft.BlockUtil.getLargestRectangleAround(at, state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS),
                    21, net.minecraft.core.Direction.Axis.Y, 21, p -> to.getBlockState(p) == state);
            // Forge's portal search kept the found portal's chunks loaded for a while (a portal ticket)
            post = net.minecraft.world.level.portal.DimensionTransition.PLAY_PORTAL_SOUND.then(e -> e.placePortalTicket(at));
        } else if (entity instanceof net.minecraft.server.level.ServerPlayer) {
            net.minecraft.core.Direction.Axis axis = entranceState.getOptionalValue(net.minecraft.world.level.block.NetherPortalBlock.AXIS).orElse(net.minecraft.core.Direction.Axis.X);
            java.util.Optional<net.minecraft.BlockUtil.FoundRectangle> made = to.getPortalForcer().createPortal(target, axis);
            if (made.isEmpty()) {
                org.slf4j.LoggerFactory.getLogger(MixinTargetCompat.class).error("Unable to create a portal, likely target out of worldborder");
                return null;
            }
            exit = made.get();
            post = net.minecraft.world.level.portal.DimensionTransition.PLAY_PORTAL_SOUND;
        } else {
            return null;
        }
        // where in the entrance portal the entity stood, to keep that place in the exit portal
        net.minecraft.core.Direction.Axis axis;
        net.minecraft.world.phys.Vec3 relative;
        if (entranceState.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS)) {
            axis = entranceState.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS);
            net.minecraft.BlockUtil.FoundRectangle in = net.minecraft.BlockUtil.getLargestRectangleAround(entrance, axis, 21, net.minecraft.core.Direction.Axis.Y, 21,
                    p -> from.getBlockState(p) == entranceState);
            relative = entity.getRelativePortalPosition(axis, in);
        } else {
            axis = net.minecraft.core.Direction.Axis.X;
            relative = new net.minecraft.world.phys.Vec3(0.5, 0, 0);
        }
        return throughPortal(to, exit, axis, relative, entity, post);
    }

    /**
     * The arrival in the exit portal (Forge's {@code PortalShape.createPortalInfo}, the same computation 1.21.1 keeps private in {@code NetherPortalBlock}):
     * the same relative place across and up the exit rectangle, turned by 90 degrees (rotation and motion) when the exit portal lies on the other axis.
     */
    static net.minecraft.world.level.portal.DimensionTransition throughPortal(net.minecraft.server.level.ServerLevel to, net.minecraft.BlockUtil.FoundRectangle exit,
            net.minecraft.core.Direction.Axis entranceAxis, net.minecraft.world.phys.Vec3 relative, net.minecraft.world.entity.Entity entity,
            net.minecraft.world.level.portal.DimensionTransition.PostDimensionTransition post) {
        net.minecraft.core.BlockPos corner = exit.minCorner;
        net.minecraft.core.Direction.Axis exitAxis = to.getBlockState(corner)
                .getOptionalValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS).orElse(net.minecraft.core.Direction.Axis.X);
        net.minecraft.world.entity.EntityDimensions size = entity.getDimensions(entity.getPose());
        boolean same = entranceAxis == exitAxis;
        net.minecraft.world.phys.Vec3 at = portalArrival(exit, exitAxis, relative, size.width(), size.height());
        at = net.minecraft.world.level.portal.PortalShape.findCollisionFreePosition(at, to, entity, size);
        return new net.minecraft.world.level.portal.DimensionTransition(to, at, portalMotion(entity.getDeltaMovement(), same), entity.getYRot() + (same ? 0 : 90),
                entity.getXRot(), post);
    }

    /** The point in the exit rectangle at the entity's relative place across ({@code x}), up ({@code y}) and through ({@code z}) the entrance portal. */
    static net.minecraft.world.phys.Vec3 portalArrival(net.minecraft.BlockUtil.FoundRectangle exit, net.minecraft.core.Direction.Axis exitAxis,
            net.minecraft.world.phys.Vec3 relative, float width, float height) {
        net.minecraft.core.BlockPos corner = exit.minCorner;
        double across = width / 2.0 + (exit.axis1Size - width) * relative.x();
        double up = (exit.axis2Size - height) * relative.y();
        double depth = 0.5 + relative.z();
        boolean alongX = exitAxis == net.minecraft.core.Direction.Axis.X;
        return new net.minecraft.world.phys.Vec3(corner.getX() + (alongX ? across : depth), corner.getY() + up, corner.getZ() + (alongX ? depth : across));
    }

    /** The motion through a portal: turned a quarter (x, z) -> (z, -x) when the exit portal lies on the other axis. */
    static net.minecraft.world.phys.Vec3 portalMotion(net.minecraft.world.phys.Vec3 motion, boolean sameAxis) {
        return sameAxis ? motion : new net.minecraft.world.phys.Vec3(motion.z, motion.y, -motion.x);
    }

    /** No entry point (Forge's changeDimension then returned without moving the entity): the entity stays where it is, in its own level. */
    private static net.minecraft.world.level.portal.DimensionTransition stay(net.minecraft.world.entity.Entity entity, net.minecraft.server.level.ServerLevel level) {
        return new net.minecraft.world.level.portal.DimensionTransition(level, entity.position(), entity.getDeltaMovement(), entity.getYRot(), entity.getXRot(),
                net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING);
    }

    /** {@code ClientChunkCache.drop(int, int)} became {@code drop(ChunkPos)}. */
    public static int chunkX(net.minecraft.world.level.ChunkPos pos) {
        return pos.x;
    }

    public static int chunkZ(net.minecraft.world.level.ChunkPos pos) {
        return pos.z;
    }

    private static final java.util.Set<String> PLUGIN_FAILURES = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** A guarded mixin config plugin callback threw ({@code MixinPluginGuard1201}): logged once per callback, the callback answers "nothing applies". */
    public static void pluginFailed(Throwable error, String callback) {
        if (PLUGIN_FAILURES.add(callback)) {
            System.err.println("[LegacyConnector] mixin config plugin callback " + callback + " threw " + error + "; the mod's mixins of that config are skipped, the game continues");
            error.printStackTrace();
        }
    }

    /**
     * The old {@code Map<Enchantment, Integer>} parameter of {@code EnchantmentHelper.setEnchantments}, rebuilt from 1.21.1's {@code ItemEnchantments}.
     * Each key is the legacy registry's entry for the id (a mod's replacement of a vanilla enchantment, as Forge's registry answered), else the view.
     */
    public static java.util.Map<LegacyEnchantment, Integer> enchantmentMap(net.minecraft.world.item.enchantment.ItemEnchantments enchantments) {
        java.util.Map<LegacyEnchantment, Integer> map = new java.util.LinkedHashMap<>();
        if (enchantments != null) for (var e : enchantments.entrySet()) map.put(LegacyEnchantments.legacy(e.getKey()), e.getIntValue());
        return map;
    }

    /** 1.20.1's {@code Player.disableShield(boolean becauseOfAxe)}: 1.21.1 disables a shield only for an axe hit, so the flag is always true. */
    public static boolean shieldDisabledByAxe() {
        return true;
    }

    /** After an old handler of a value-adapted target ran: a cancelled old returnable hands its converted value to the real one (see {@code TargetRemap.Entry.valueAdapted}). */
    /**
     * 1.16's {@code TagLoader.load(Map)} returned a {@code TagCollection}; its 1.21.1 place {@code build(Map)} returns the tags as a map. A hook of the old
     * method gets no value at HEAD and none it could turn into the map: both directions answer null (the 1.21.1 value stands).
     */
    public static Object noTagCollection(Object built) {
        return null;
    }

    public static Object noBuiltTags(Object collection, Object original) {
        return null;
    }

    /**
     * The entry lists {@code TagLoader.build(Map)} gets, as the hook of 1.16's {@code load(Map)} reads them: each a 1.18.2 {@code Tag.Builder}
     * ({@code TagBuilder1182}, the list kind 1.21.1's loader makes while the hosting is on). A list another mod put in the map is replaced by such a
     * builder with the same entries, in place, so the tags 1.21.1 builds are unchanged. A {@code forge:} name shares its {@code c:} twin's list
     * ({@link ConventionTags1201#shareForgeTwins}), so the hook's edits of {@code forge:x} reach the tag legacy code reads.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static java.util.Map legacyTagLists(java.util.Map lists) {
        if (lists == null || !org.kylepitcock.legacyconnector.v1_18_2.migrate.TagBuilder1182.hosting()) return lists;
        for (Object o : lists.entrySet()) {
            java.util.Map.Entry e = (java.util.Map.Entry) o;
            if (e.getValue() instanceof java.util.List l && !(l instanceof org.kylepitcock.legacyconnector.v1_18_2.migrate.TagBuilder1182)) {
                org.kylepitcock.legacyconnector.v1_18_2.migrate.TagBuilder1182 b = new org.kylepitcock.legacyconnector.v1_18_2.migrate.TagBuilder1182();
                b.addAll(l);
                e.setValue(b);
            }
        }
        // a forge: name and its c: twin are one tag to the hook, as in 1.16 (the layer folded forge: into c: just before)
        ConventionTags1201.shareForgeTwins(lists);
        return lists;
    }

    /** 1.19.2/1.20.1 {@code WorldStem.registryAccess()} (the frozen composite access) from 1.21.1's {@code registries()} (its layers). */
    public static Object frozenOfLayered(Object layered) {
        return layered instanceof net.minecraft.core.LayeredRegistryAccess<?> l ? l.compositeAccess() : null;
    }

    /** A frozen access a handler answered cannot become the layers 1.21.1 answers: the method's own value stays (null keeps it). */
    public static Object layeredOfFrozen(Object frozen, Object original) {
        return null;
    }

    public static void propagateValue(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Object> old,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Object> current, Object converted) {
        if (old.isCancelled() && current.isCancellable() && converted != null) current.setReturnValue(converted);
    }

    /**
     * 1.20.1's {@code getPassengersRidingOffset()} / {@code getMountedHeightOffset()} (a {@code double}: the height of the seat above the vehicle's feet) as 1.21.1's
     * {@code getPassengerAttachmentPoint(...)} {@code Vec3}: its height. Null stays null (a {@code @Inject} at HEAD has no value yet).
     */
    public static Object attachmentToHeight(Object attachment) {
        return attachment instanceof net.minecraft.world.phys.Vec3 v ? (Object) v.y : null;
    }

    /** The reverse of {@link #attachmentToHeight}: the handler's height replaces the height of the real attachment point (which keeps its horizontal offset, zero when there is none yet). */
    public static Object heightToAttachment(Object height, Object original) {
        if (!(height instanceof Number n)) return null;
        net.minecraft.world.phys.Vec3 o = original instanceof net.minecraft.world.phys.Vec3 v ? v : net.minecraft.world.phys.Vec3.ZERO;
        return new net.minecraft.world.phys.Vec3(o.x, n.doubleValue(), o.z);
    }

    // 1.20.1's cape/elytra getters (PlayerInfo.getCapeLocation, AbstractClientPlayer.getCloakTextureLocation/getElytraTextureLocation/isCapeLoaded) became one PlayerSkin record (getSkin())

    private static net.minecraft.client.resources.PlayerSkin skin(Object o) {
        return o instanceof net.minecraft.client.resources.PlayerSkin s ? s : null;
    }

    private static Object withTextures(Object original, net.minecraft.resources.ResourceLocation cape, net.minecraft.resources.ResourceLocation elytra, boolean setCape, boolean setElytra) {
        net.minecraft.client.resources.PlayerSkin s = skin(original);
        if (s == null) return null;
        return new net.minecraft.client.resources.PlayerSkin(s.texture(), s.textureUrl(), setCape ? cape : s.capeTexture(), setElytra ? elytra : s.elytraTexture(), s.model(), s.secure());
    }

    public static Object capeOfSkin(Object skin) {
        return skin(skin) == null ? null : skin(skin).capeTexture();
    }

    public static Object skinWithCape(Object cape, Object original) {
        return cape instanceof net.minecraft.resources.ResourceLocation c ? withTextures(original, c, null, true, false) : null;
    }

    public static Object elytraOfSkin(Object skin) {
        return skin(skin) == null ? null : skin(skin).elytraTexture();
    }

    public static Object skinWithElytra(Object elytra, Object original) {
        return elytra instanceof net.minecraft.resources.ResourceLocation c ? withTextures(original, null, c, false, true) : null;
    }

    public static Object capeLoadedOfSkin(Object skin) {
        return skin(skin) == null ? null : (Object) (skin(skin).capeTexture() != null);
    }

    /** {@code isCapeLoaded()} answered false: the skin loses its cape; true leaves it as it is. */
    public static Object skinWithCapeLoaded(Object loaded, Object original) {
        return Boolean.FALSE.equals(loaded) ? withTextures(original, null, null, true, false) : null;
    }

    /** {@code Camera.getMaxZoom(double)} (1.20.1) became {@code getMaxZoom(float)}: the argument as the old double. */
    public static double floatToDouble(float value) {
        return value;
    }

    /**
     * The float parameter holding the double a {@code @ModifyVariable} of the old double parameter answered ({@code rewrap} row of
     * {@code Camera.getMaxZoom}); unchanged while the answer is the value it was read as.
     */
    public static float withDouble(float current, double replaced) {
        return replaced == (double) current ? current : (float) replaced;
    }

    /** The old handler's double result as the new float result. */
    public static Object doubleToFloat(Object value, Object original) {
        return value instanceof Number n ? (Object) n.floatValue() : null;
    }

    /** The new float value as the old double (null stays null). */
    public static Object floatToDoubleBox(Object value) {
        return value instanceof Number n ? (Object) n.doubleValue() : null;
    }

    /**
     * {@code ModelBakery.bakeModels(BiFunction<ResourceLocation, Material, TextureAtlasSprite>)} (1.20.1) takes a {@code TextureGetter} in 1.21.1, which is
     * keyed by a {@code ModelResourceLocation}: the old function over it (a mod's model location as a standalone model location; the vanilla getter uses it
     * only to name the model in its missing-texture warning). Balm resolves the models its mods asked it to bake at the end of {@code bakeModels}.
     */
    public static java.util.function.BiFunction<net.minecraft.resources.ResourceLocation, net.minecraft.client.resources.model.Material,
            net.minecraft.client.renderer.texture.TextureAtlasSprite> spriteFunction(net.minecraft.client.resources.model.ModelBakery.TextureGetter getter) {
        return getter == null ? null : (location, material) -> getter.get(
                net.minecraft.client.resources.model.ModelResourceLocation.standalone(location), material);
    }

    /** 1.20.1's {@code handleDisguisedChat} local: the packet's chat type resolved ({@code Optional}); 1.21.1's packet carries it resolved already. */
    public static java.util.Optional<net.minecraft.network.chat.ChatType.Bound> disguisedChatType(
            net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket packet) {
        return java.util.Optional.ofNullable(packet.chatType());
    }

    /** A retyped local (mixin-targets.tsv {@code V}): the recipe of a 1.21.1 recipe holder, for a handler of the 1.20.1 recipe local. */
    public static Object localRecipe(Object holder) {
        return holder instanceof net.minecraft.world.item.crafting.RecipeHolder<?> h ? h.value() : holder;
    }

    /** The handler's recipe back as the holder 1.21.1 keeps: the original holder when it is that recipe, else the recipe's holder (its id from the manager). */
    public static Object localHolder(Object result, Object original) {
        if (result == null) return null;
        if (original instanceof net.minecraft.world.item.crafting.RecipeHolder<?> h && h.value() == result) return original;
        return result instanceof net.minecraft.world.item.crafting.Recipe<?> r ? AbstractGaps1201.recipeHolder(r) : result;
    }

    /** A retyped list local: 1.21.1's list of recipe holders as the list of recipes 1.20.1 kept (other elements stay as they are). */
    public static Object localRecipes(Object holders) {
        if (!(holders instanceof java.util.List<?> list)) return holders;
        java.util.List<Object> out = new java.util.ArrayList<>(list.size());
        for (Object o : list) out.add(localRecipe(o));
        return out;
    }

    /** The handler's list of recipes back as holders: each recipe's holder from the original list, else its holder from the manager. */
    public static Object localHolders(Object result, Object original) {
        if (!(result instanceof java.util.List<?> list)) return result;
        java.util.List<?> before = original instanceof java.util.List<?> l ? l : java.util.List.of();
        java.util.Map<Object, Object> byRecipe = new java.util.IdentityHashMap<>();
        for (Object o : before) if (o instanceof net.minecraft.world.item.crafting.RecipeHolder<?> h) byRecipe.put(h.value(), h);
        java.util.List<Object> out = new java.util.ArrayList<>(list.size());
        boolean same = before.size() == list.size();
        for (int i = 0; i < list.size(); i++) {
            Object o = list.get(i);
            Object h = byRecipe.get(o);
            if (h == null) h = localHolder(o, null);
            out.add(h);
            if (same) same = h == before.get(i);
        }
        return same ? original : out;
    }
    /**
     * 1.20.1 {@code Minecraft}'s first resource reload ended in a lambda of the constructor that captured the realms client, the reload and the game
     * config ({@code lambda$new$5}); 1.21.1's ({@code lambda$new$8}) captures them in a {@code GameLoadCookie}. A hook at its start gets these as null
     * (what it is there for is the end of the reload and its error). {@link #INITIAL_RELOAD_HOOKS} counts the hooks run this way (a check that the
     * remapped lambda selector is really reached).
     */
    public static com.mojang.realmsclient.client.RealmsClient noRealmsClient() {
        INITIAL_RELOAD_HOOKS.incrementAndGet();
        return null;
    }

    /** How many hooks into the end of the first resource reload ran through {@link #noRealmsClient} (read by tests and probes). */
    public static final java.util.concurrent.atomic.AtomicInteger INITIAL_RELOAD_HOOKS = new java.util.concurrent.atomic.AtomicInteger();

    /** See {@link #noRealmsClient}. */
    public static net.minecraft.server.packs.resources.ReloadInstance noReloadInstance() {
        return null;
    }

    /** See {@link #noRealmsClient}. */
    public static net.minecraft.client.main.GameConfig noGameConfig() {
        return null;
    }

    /** A parameter 1.21.1 dropped that the mod's code does not need to be real: no location (1.19.2 {@code BlockModel.bakeFace}, {@code MultiVariant.bake}). */
    public static net.minecraft.resources.ResourceLocation nullLocation() {
        return null;
    }

    /** 1.21.1 {@code SpriteContents} takes the sprite's whole metadata; the animation section 1.20.1 passed is read from it as the constructor does. */
    public static net.minecraft.client.resources.metadata.animation.AnimationMetadataSection animationOf(net.minecraft.server.packs.resources.ResourceMetadata metadata) {
        return metadata.getSection(net.minecraft.client.resources.metadata.animation.AnimationMetadataSection.SERIALIZER)
                .orElse(net.minecraft.client.resources.metadata.animation.AnimationMetadataSection.EMPTY);
    }

    /**
     * 1.20.1 {@code Mob.canBeLeashed(Player)} was asked with the player using a lead; 1.21.1 {@code canBeLeashed()} takes none. Its one 1.21.1 caller is
     * {@code Entity.interact} (through {@code canHaveALeashAttachedToIt}), where {@code EntityLeashingPlayer1201Mixin} holds the player while it asks;
     * elsewhere there is none, and handlers that need it do not run ({@link #hasLeashingPlayer}, the row's onlyIf= test).
     */
    public static net.minecraft.world.entity.player.Player leashingPlayer() {
        return LEASHING.get();
    }

    public static boolean hasLeashingPlayer() {
        return LEASHING.get() != null;
    }

    /** The player using a lead, while {@code Entity.interact} asks whether the entity can be leashed (set by {@code EntityLeashingPlayer1201Mixin}). */
    public static final ThreadLocal<net.minecraft.world.entity.player.Player> LEASHING = new ThreadLocal<>();

    /** 1.20.1 {@code setLootTable(ResourceLocation, long)} took the table's location; 1.21.1 {@code setLootTable(ResourceKey)} its key (null kept). */
    public static net.minecraft.resources.ResourceLocation lootTableLocation(net.minecraft.resources.ResourceKey<?> key) {
        return key == null ? null : key.location();
    }

    /**
     * The seed of 1.20.1's {@code setLootTable(ResourceLocation, long)}: 1.21.1 sets it after {@code setLootTable(ResourceKey)}
     * ({@code RandomizableContainer.setLootTable(key, seed)}), so this is the block entity's seed as it stands at that point.
     */
    public static long lootTableSeedOf(Object blockEntity) {
        return ((net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity) blockEntity).getLootTableSeed();
    }

    /** 1.21.1 {@code ArrowItem.isInfinite} takes any shooter; 1.20.1 took a player (onlyIf= test, then the cast). */
    public static boolean isPlayer(net.minecraft.world.entity.LivingEntity entity) {
        return entity instanceof net.minecraft.world.entity.player.Player;
    }

    public static net.minecraft.world.entity.player.Player playerOf(net.minecraft.world.entity.LivingEntity entity) {
        return (net.minecraft.world.entity.player.Player) entity;
    }

    /*
     * 1.20.1 ran EnchantmentHelper.doPostHurtEffects(victim, attacker) and doPostDamageEffects(attacker, target) after a hit by a living attacker (melee:
     * Player.attack, Mob.doHurtTarget; arrows: their owner), the first one only for a living victim. 1.21.1 runs both kinds of effect in one
     * doPostAttackEffectsWithItemSource(level, target, source, item), for any source: the old handlers run where the old calls ran.
     */

    /** The attacker of a hit (the source's entity), when it is living; else null. */
    public static net.minecraft.world.entity.LivingEntity livingAttackerOf(net.minecraft.world.damagesource.DamageSource source) {
        return source.getEntity() instanceof net.minecraft.world.entity.LivingEntity living ? living : null;
    }

    public static boolean hasLivingAttacker(net.minecraft.world.damagesource.DamageSource source) {
        return source.getEntity() instanceof net.minecraft.world.entity.LivingEntity;
    }

    public static net.minecraft.world.entity.Entity attackerOf(net.minecraft.world.damagesource.DamageSource source) {
        return source.getEntity();
    }

    public static boolean isLiving(net.minecraft.world.entity.Entity entity) {
        return entity instanceof net.minecraft.world.entity.LivingEntity;
    }

    public static net.minecraft.world.entity.LivingEntity livingOf(net.minecraft.world.entity.Entity entity) {
        return (net.minecraft.world.entity.LivingEntity) entity;
    }

    /**
     * A melee hit: the living attacker struck directly. 1.20.1 asked EnchantmentHelper.getKnockbackBonus(attacker) for those only (Player.attack,
     * Mob.doHurtTarget); 1.21.1's modifyKnockback also runs for arrows, whose Punch 1.20.1 read elsewhere.
     */
    public static boolean isMeleeSource(net.minecraft.world.damagesource.DamageSource source) {
        return source.getEntity() instanceof net.minecraft.world.entity.LivingEntity && source.getDirectEntity() == source.getEntity();
    }

    /**
     * {@code retOld} of 1.20.1 getKnockbackBonus (the knockback enchantment level, an int) on 1.21.1 modifyKnockback (the knockback strength, a float:
     * the attack knockback attribute plus one per enchantment level): the whole part. {@link #knockbackWithLevel} adds what a handler changed to the
     * float, so the fraction the attribute gave stays.
     */
    public static Object knockbackLevel(Object knockback) {
        return (int) Math.floor(((Number) knockback).floatValue());
    }

    public static Object knockbackWithLevel(Object level, Object original) {
        float now = ((Number) original).floatValue();
        return now + (((Number) level).intValue() - (int) Math.floor(now));
    }

    /**
     * 1.19.2's {@code WorldGenSettings} constructor took the level stems; their mixins moved to {@code WorldOptions}, which has none (the stems are the
     * level stem registry, built separately): the handler gets null there.
     */
    public static net.minecraft.core.Registry<?> noDimensions() {
        return null;
    }

    /**
     * {@code voidCancel=} of 1.20.1's {@code MobEffect.applyEffectTick} (void; 1.21.1 answers whether the effect stays): a handler that cancelled skipped the
     * effect's action for this tick and kept the effect, so the answer is {@code true}. In the copies the loader makes for the effects 1.21.1 ticks in their
     * own overrides (loader {@code EffectTickOverrides}), the early answer skips that override's action as well.
     */
    public static void keepEffect(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (!cir.isCancelled()) return;
        cir.setReturnValue(true);
    }

    /**
     * 1.20.1 {@code EnchantmentHelper.selectEnchantment}/{@code getAvailableEnchantmentResults}'s treasure flag, from the candidates 1.21.1 passes instead:
     * true when they include a treasure enchantment (loot that may roll one), false for the enchanting table's list. Reads the stream up, so only an
     * {@code @Overwrite} row uses it ({@code overwriteOnly}).
     */
    public static boolean treasureOf(java.util.stream.Stream<net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment>> candidates) {
        if (candidates == null) return false;
        return candidates.anyMatch(h -> h.is(net.minecraft.tags.EnchantmentTags.TREASURE));
    }

    /** 1.20.1 {@code EnchantmentHelper.getDamageProtection(armor, source)}'s armor: the entity's armor slots (1.21.1 passes the entity). */
    public static Iterable<net.minecraft.world.item.ItemStack> armorOf(net.minecraft.world.entity.LivingEntity entity) {
        return entity == null ? java.util.List.of() : entity.getArmorSlots();
    }

    /** 1.21.1's float protection as 1.20.1's whole number (a handler's {@code CallbackInfoReturnable<Integer>}). */
    public static Object wholeProtection(Object protection) {
        return protection instanceof Number n ? (int) n.floatValue() : 0;
    }

    /** A handler's whole-number protection back as 1.21.1's float: what it added or took away, on top of the fraction the original had. */
    public static Object protectionWithFraction(Object whole, Object original) {
        float was = original instanceof Number n ? n.floatValue() : 0.0F;
        int now = whole instanceof Number n ? n.intValue() : (int) was;
        return was + (now - (int) was);
    }

    /** The {@code hasNectar} flag 1.20.1's {@code BeehiveBlockEntity.addOccupant(bee, hasNectar)} was given: the bee's own (1.21.1 asks the bee). */
    public static boolean beeHasNectar(net.minecraft.world.entity.Entity bee) {
        return bee instanceof net.minecraft.world.entity.animal.Bee b && b.hasNectar();
    }

    /** The fortune level 1.20.1 Forge's shears passed to {@code onSheared(player, stack, level, pos, fortune)}: the stack's Fortune enchantment. */
    public static int shearFortune(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.Level level) {
        if (stack == null || stack.isEmpty() || level == null) return 0;
        return level.registryAccess().lookup(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .flatMap(r -> r.get(net.minecraft.world.item.enchantment.Enchantments.FORTUNE))
                .map(stack::getEnchantmentLevel).orElse(0);
    }

    /**
     * 1.20.1's {@code DiggerItem.isCorrectToolForDrops} with another tier than the item's own (a mod changed what {@code getTier()} answered there): the
     * blocks that tier cannot drop say no, otherwise the tool's rules that make blocks drop decide.
     */
    public static boolean correctForTier(net.minecraft.world.item.Tier tier, net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.block.state.BlockState state) {
        if (tier == null || state.is(tier.getIncorrectBlocksForDrops())) return false;
        net.minecraft.world.item.component.Tool tool = stack.get(net.minecraft.core.component.DataComponents.TOOL);
        if (tool == null) return false;
        for (net.minecraft.world.item.component.Tool.Rule rule : tool.rules()) {
            if (rule.correctForDrops().orElse(false) && state.is(rule.blocks())) return true;
        }
        return false;
    }

    /** The {@code int} slot 1.20.1's single-item container methods ({@code setItem(slot, stack)}, {@code removeItem(slot, count)}) took: always 0. */
    public static int slotZero() {
        return 0;
    }

    /** 1.21.1's gravity ({@code getDefaultGravity()}, a {@code double}) as 1.20.1's {@code getGravity()} {@code float}. Null stays null. */
    public static Object gravityToFloat(Object gravity) {
        return gravity instanceof Number n ? (Object) n.floatValue() : null;
    }

    /** The reverse of {@link #gravityToFloat}: the handler's {@code float} as 1.21.1's {@code double}. */
    public static Object gravityToDouble(Object gravity, Object original) {
        return gravity instanceof Number n ? (Object) n.doubleValue() : null;
    }

    /**
     * 1.20.1's {@code BlockStateBase.use(level, player, hand, hit)} answered an {@code InteractionResult}; 1.21.1 split it, and {@code useItemOn(stack, ..)}
     * is the call made at the same point of the same click (useWithoutItem follows only when it passes to the block's default). A hook's old result from
     * the new one: {@link net.minecraft.world.ItemInteractionResult#result()} (both passes read as PASS).
     */
    public static Object itemResultToResult(Object result) {
        return result instanceof net.minecraft.world.ItemInteractionResult r ? r.result() : null;
    }

    /**
     * The reverse of {@link #itemResultToResult}: a hook's {@code InteractionResult} as the new call's answer. PASS (1.20.1: the block did nothing, the
     * held item acts next) is {@code SKIP_DEFAULT_BLOCK_INTERACTION}, which skips the block's own action and goes on to the item, as 1.20.1 did.
     */
    public static Object resultToItemResult(Object result, Object original) {
        if (!(result instanceof net.minecraft.world.InteractionResult r)) return null;
        return switch (r) {
            case SUCCESS, SUCCESS_NO_ITEM_USED -> net.minecraft.world.ItemInteractionResult.SUCCESS;
            case CONSUME -> net.minecraft.world.ItemInteractionResult.CONSUME;
            case CONSUME_PARTIAL -> net.minecraft.world.ItemInteractionResult.CONSUME_PARTIAL;
            case FAIL -> net.minecraft.world.ItemInteractionResult.FAIL;
            case PASS -> net.minecraft.world.ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        };
    }
}
