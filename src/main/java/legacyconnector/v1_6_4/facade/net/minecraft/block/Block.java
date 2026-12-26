package legacyconnector.v1_6_4.facade.net.minecraft.block;

import legacyconnector.v1_6_4.net.minecraft.util.Ids;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;

/**
 * Facade of the 1.7.10 shim's {@code Block} for 1.6.4 mods (see {@code Hierarchy.facadeOf}): the numeric-id members 1.6.4 had.
 * The loader redirects {@code block.blockID}, {@code Block.blocksList} and the vanilla statics ({@code Block.dirt}) to the
 * {@code mcc$get$} accessors here, and the id arguments of Block constructors to {@link #mcc$claimId}. Never instantiated.
 */
public final class Block {
    private Block() {}

    /** 1.4.7's {@code Block(int id, int blockIndexInTexture, Material)}: the sprite sheet index the constructor was given. */
    public static void mcc$claimTexture(legacyconnector.v1_7_10.net.minecraft.block.Block self, int index) {
        self.blockIndexInTexture = index;
    }

    /** 1.4.7's {@code BlockFluid(int id, Material)}: tile 205 of the block's sheet for water-like fluids, 237 for lava-like ones (the sides draw the next tile). */
    public static void mcc$claimFluidTexture(legacyconnector.v1_7_10.net.minecraft.block.Block self, legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        self.blockIndexInTexture = (material == legacyconnector.v1_7_10.net.minecraft.block.material.Material.lava ? 14 : 12) * 16 + 13;
    }

    /**
     * 1.4.7 {@code block.isProvidingStrongPower(world, x, y, z, side)} returned a boolean (1.5 made it the power level). The facade serves callers
     * through a class that does not declare the boolean form; a mod's own boolean override is reached through the bridge of the {@code int} form.
     */
    public static boolean isProvidingStrongPower(legacyconnector.v1_7_10.net.minecraft.block.Block self, legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world,
            int x, int y, int z, int side) {
        return self.isProvidingStrongPower(world, x, y, z, side) > 0;
    }

    /** 1.4.7 {@code block.isProvidingWeakPower(world, x, y, z, side)} (a boolean, see {@link #isProvidingStrongPower}). */
    public static boolean isProvidingWeakPower(legacyconnector.v1_7_10.net.minecraft.block.Block self, legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world,
            int x, int y, int z, int side) {
        return self.isProvidingWeakPower(world, x, y, z, side) > 0;
    }

    /** Block.blockID */
    public static int mcc$get$blockID(legacyconnector.v1_7_10.net.minecraft.block.Block self) {
        return Ids.blockId(self);
    }

    /** Block.blocksList (live mirror of the id table) */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block[] mcc$get$blocksList() {
        return Ids.blocksList();
    }

    /** 1.4.7 and 1.5.2 {@code getBlockBrightness(world, x, y, z)}: the light brightness (0.05 to 1.0) at the block. */
    public static float getBlockBrightness(legacyconnector.v1_7_10.net.minecraft.block.Block self, legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world,
            int x, int y, int z) {
        return org.kylebeep.legacyconnector.v1_6_4.bridge.Redirects147.lightBrightness(
                org.kylebeep.legacyconnector.v1_6_4.bridge.Redirects147.lightLevel(self.getMixedBrightnessForBlock(world, x, y, z)));
    }

    /** 1.4.7 {@code setRequiresSelfNotify()}: blocks asked for neighbor notifications of their own; every block gets them now, so it only chains. */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block setRequiresSelfNotify(legacyconnector.v1_7_10.net.minecraft.block.Block self) {
        return self;
    }

    private static int[] flammability;
    private static int[] fireSpreadSpeed;

    /**
     * Block.blockFlammability: how likely the block is to burn, by block id (Forge 1.6.4 / 1.5.2). Mods write entries at load time; the 1.7.10 shim's
     * {@code getFlammability} default reads them (legacy table first, then vanilla's fire table).
     */
    public static synchronized int[] mcc$get$blockFlammability() {
        if (flammability == null) {
            int[] table = new int[Ids.blockTableSize()];
            flammability = table;
            legacyconnector.v1_7_10.net.minecraft.block.Block.mcc$legacyFlammability = b -> tableEntry(table, b);
        }
        return flammability;
    }

    /** Block.blockFireSpreadSpeed: how fast fire spreads onto the block, by block id (see {@link #mcc$get$blockFlammability}). */
    public static synchronized int[] mcc$get$blockFireSpreadSpeed() {
        if (fireSpreadSpeed == null) {
            int[] table = new int[Ids.blockTableSize()];
            fireSpreadSpeed = table;
            legacyconnector.v1_7_10.net.minecraft.block.Block.mcc$legacyFireSpread = b -> tableEntry(table, b);
        }
        return fireSpreadSpeed;
    }

    private static int tableEntry(int[] table, legacyconnector.v1_7_10.net.minecraft.block.Block block) {
        int id = Ids.claimedBlockId(block);
        return id > 0 && id < table.length ? table[id] : 0;
    }

    // The step sounds of 1.6.4 ({@code Block.soundGrassFootstep}); 1.7.10 calls them soundTypeGrass and so on.
    public static legacyconnector.v1_7_10.net.minecraft.block.Block.SoundType mcc$get$soundPowderFootstep() {
        return legacyconnector.v1_7_10.net.minecraft.block.Block.soundTypeStone;
    }

    public static legacyconnector.v1_7_10.net.minecraft.block.Block.SoundType mcc$get$soundWoodFootstep() {
        return legacyconnector.v1_7_10.net.minecraft.block.Block.soundTypeWood;
    }

    public static legacyconnector.v1_7_10.net.minecraft.block.Block.SoundType mcc$get$soundGravelFootstep() {
        return legacyconnector.v1_7_10.net.minecraft.block.Block.soundTypeGravel;
    }

    public static legacyconnector.v1_7_10.net.minecraft.block.Block.SoundType mcc$get$soundGrassFootstep() {
        return legacyconnector.v1_7_10.net.minecraft.block.Block.soundTypeGrass;
    }

    public static legacyconnector.v1_7_10.net.minecraft.block.Block.SoundType mcc$get$soundStoneFootstep() {
        return legacyconnector.v1_7_10.net.minecraft.block.Block.soundTypeStone;
    }

    public static legacyconnector.v1_7_10.net.minecraft.block.Block.SoundType mcc$get$soundMetalFootstep() {
        return legacyconnector.v1_7_10.net.minecraft.block.Block.soundTypeMetal;
    }

    public static legacyconnector.v1_7_10.net.minecraft.block.Block.SoundType mcc$get$soundGlassFootstep() {
        return legacyconnector.v1_7_10.net.minecraft.block.Block.soundTypeGlass;
    }

    public static legacyconnector.v1_7_10.net.minecraft.block.Block.SoundType mcc$get$soundClothFootstep() {
        return legacyconnector.v1_7_10.net.minecraft.block.Block.soundTypeCloth;
    }

    public static legacyconnector.v1_7_10.net.minecraft.block.Block.SoundType mcc$get$soundSandFootstep() {
        return legacyconnector.v1_7_10.net.minecraft.block.Block.soundTypeSand;
    }

    public static legacyconnector.v1_7_10.net.minecraft.block.Block.SoundType mcc$get$soundSnowFootstep() {
        return legacyconnector.v1_7_10.net.minecraft.block.Block.soundTypeSnow;
    }

    public static legacyconnector.v1_7_10.net.minecraft.block.Block.SoundType mcc$get$soundLadderFootstep() {
        return legacyconnector.v1_7_10.net.minecraft.block.Block.soundTypeLadder;
    }

    public static legacyconnector.v1_7_10.net.minecraft.block.Block.SoundType mcc$get$soundAnvilFootstep() {
        return legacyconnector.v1_7_10.net.minecraft.block.Block.soundTypeAnvil;
    }

    /**
     * 1.4.7 to 1.6.4 asked the ambient occlusion value per position (vanilla: 0.2 for a normal cube at the position, 1.0 otherwise, whatever the
     * receiver); 1.7.10 asks the block. Handlers call it on their own block with the neighbours' coordinates (RedPower's RenderContext averages
     * the cells around the block: reading the receiver gave every cell the opaque 0.2 and drew every RedPower block near-black), so it is the
     * block at the position that answers.
     */
    public static float getAmbientOcclusionLightValue(legacyconnector.v1_7_10.net.minecraft.block.Block self,
            legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        legacyconnector.v1_7_10.net.minecraft.block.Block at = world == null ? null : world.getBlock(x, y, z);
        return (at != null ? at : self).getAmbientOcclusionLightValue();
    }

    /** 1.5.2 {@code getUnlocalizedName2()}: the unlocalized name ("tile." + name), the same as {@code getUnlocalizedName()}. */
    public static String getUnlocalizedName2(legacyconnector.v1_7_10.net.minecraft.block.Block self) {
        return self.getUnlocalizedName();
    }

    /** 1.5.2 {@code isAssociatedBlockID(id)}: whether the id is this block's own (pistons and doors answer for their other halves). */
    public static boolean isAssociatedBlockID(legacyconnector.v1_7_10.net.minecraft.block.Block self, int id) {
        return id > 0 && mcc$fromId(id) == self;
    }

    /**
     * {@code super.getBlockTextureFromSide(side)} of an override (1.4.7): the one tile the block was constructed with, as Block did. Without this the call
     * was stubbed to 0, so a mod sapling built as {@code super.getBlockTextureFromSide(side) + meta} (ExtrabiomesXL) drew tile 0 + meta of its sheet (#357).
     */
    public static int mcc$super$getBlockTextureFromSide(legacyconnector.v1_7_10.net.minecraft.block.Block self, int side) {
        return Math.max(self.blockIndexInTexture, 0);
    }

    /** {@code super.getAmbientOcclusionLightValue(world, x, y, z)} of an override: the same default (the override of this shape is a different method in 1.7.10, so no recursion). */
    public static float mcc$super$getAmbientOcclusionLightValue(legacyconnector.v1_7_10.net.minecraft.block.Block self,
            legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        return getAmbientOcclusionLightValue(self, world, x, y, z);
    }

    /** Forge's {@code Block.isBlockSolidOnSide} (1.7.10: isSideSolid). */
    public static boolean isBlockSolidOnSide(legacyconnector.v1_7_10.net.minecraft.block.Block self,
            legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z,
            legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection side) {
        return self.isSideSolid(world, x, y, z, side);
    }

    /** 1.6.4's static {@code Block.isNormalCube(blockId)}: whether the block of the id is a full opaque cube (false for air and unused ids). */
    public static boolean isNormalCube(int id) {
        legacyconnector.v1_7_10.net.minecraft.block.Block b = id <= 0 ? null : Ids.block(id);
        return b != null && b.isNormalCube();
    }

    /** 1.6.4's {@code Block.lockedChest}, the April Fools' locked chest: a chest here. */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$lockedChest() {
        return legacyconnector.v1_7_10.net.minecraft.init.Blocks.chest;
    }

    /** Block.setUnlocalizedName (1.7.10: setBlockName). */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block setUnlocalizedName(legacyconnector.v1_7_10.net.minecraft.block.Block self, String name) {
        return self.setBlockName(name);
    }

    /** Block.setTextureName (1.7.10: setBlockTextureName). */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block setTextureName(legacyconnector.v1_7_10.net.minecraft.block.Block self, String name) {
        return self.setBlockTextureName(name);
    }

    /** Forge's static {@code Block.setBurnProperties(blockId, encouragement, flammability)}. */
    public static void setBurnProperties(int blockId, int encouragement, int flammability) {
        legacyconnector.v1_7_10.net.minecraft.block.Block b = Ids.block(blockId);
        if (b != null) legacyconnector.v1_7_10.net.minecraft.init.Blocks.fire.setFireInfo(b, encouragement, flammability);
    }

    /** The id a Block constructor was given ({@code super(id, material)}). */
    public static void mcc$claimId(legacyconnector.v1_7_10.net.minecraft.block.Block self, int id) {
        Ids.claimBlock(self, id);
    }

    /** {@code new ItemStack(blockId, ...)} style conversion: the block of an id (null for air or an unused id). */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$fromId(int id) {
        return Ids.block(id);
    }

    /** {@code new ItemBlock(id)}: an ItemBlock constructor gets its block's id minus 256. */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$fromItemCtorId(int constructorId) {
        return Ids.block(constructorId + 256);
    }

    // The per-id property tables of 1.6.4. Mods write them for their blocks ({@code Block.opaqueCubeLookup[blockID] = true}) in the
    // constructor; the shim keeps these properties in the blocks, so the arrays only absorb the writes.
    private static final boolean[] OPAQUE_CUBE_LOOKUP = new boolean[4096];
    private static final boolean[] USE_NEIGHBOR_BRIGHTNESS = new boolean[4096];
    private static final boolean[] CAN_BLOCK_GRASS = new boolean[4096];
    private static final int[] LIGHT_OPACITY = new int[4096];
    private static final int[] LIGHT_VALUE = new int[4096];

    public static boolean[] mcc$get$opaqueCubeLookup() {
        return OPAQUE_CUBE_LOOKUP;
    }

    public static boolean[] mcc$get$useNeighborBrightness() {
        return USE_NEIGHBOR_BRIGHTNESS;
    }

    public static boolean[] mcc$get$canBlockGrass() {
        return CAN_BLOCK_GRASS;
    }

    public static int[] mcc$get$lightOpacity() {
        return LIGHT_OPACITY;
    }

    public static int[] mcc$get$lightValue() {
        return LIGHT_VALUE;
    }

    // BEGIN GENERATED (tools/gen_statics_164.py): vanilla statics of Block in 1.6.4
    /** Block.anvil = Blocks.anvil */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$anvil() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.anvil);
    }

    /** A mod assigned {@code anvil}: later reads of it see the mod's object. */
    public static void mcc$set$anvil(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.anvil, value);
    }

    /** Block.beacon = Blocks.beacon */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockBeacon mcc$get$beacon() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockBeacon.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.beacon);
    }

    /** A mod assigned {@code beacon}: later reads of it see the mod's object. */
    public static void mcc$set$beacon(legacyconnector.v1_7_10.net.minecraft.block.BlockBeacon value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.beacon, value);
    }

    /** Block.bed = Blocks.bed */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$bed() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.bed);
    }

    /** A mod assigned {@code bed}: later reads of it see the mod's object. */
    public static void mcc$set$bed(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.bed, value);
    }

    /** Block.bedrock = Blocks.bedrock */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$bedrock() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.bedrock);
    }

    /** A mod assigned {@code bedrock}: later reads of it see the mod's object. */
    public static void mcc$set$bedrock(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.bedrock, value);
    }

    /** Block.blockClay = Blocks.clay */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$blockClay() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.clay);
    }

    /** A mod assigned {@code blockClay}: later reads of it see the mod's object. */
    public static void mcc$set$blockClay(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.clay, value);
    }

    /** Block.blockDiamond = Blocks.diamond_block */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$blockDiamond() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.diamond_block);
    }

    /** A mod assigned {@code blockDiamond}: later reads of it see the mod's object. */
    public static void mcc$set$blockDiamond(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.diamond_block, value);
    }

    /** Block.blockEmerald = Blocks.emerald_block */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$blockEmerald() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.emerald_block);
    }

    /** A mod assigned {@code blockEmerald}: later reads of it see the mod's object. */
    public static void mcc$set$blockEmerald(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.emerald_block, value);
    }

    /** Block.blockGold = Blocks.gold_block */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$blockGold() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.gold_block);
    }

    /** A mod assigned {@code blockGold}: later reads of it see the mod's object. */
    public static void mcc$set$blockGold(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.gold_block, value);
    }

    /** Block.blockIron = Blocks.iron_block */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$blockIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.iron_block);
    }

    /** A mod assigned {@code blockIron}: later reads of it see the mod's object. */
    public static void mcc$set$blockIron(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.iron_block, value);
    }

    /** Block.blockLapis = Blocks.lapis_block */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$blockLapis() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.lapis_block);
    }

    /** A mod assigned {@code blockLapis}: later reads of it see the mod's object. */
    public static void mcc$set$blockLapis(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.lapis_block, value);
    }

    /** Block.blockNetherQuartz = Blocks.quartz_block */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$blockNetherQuartz() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.quartz_block);
    }

    /** A mod assigned {@code blockNetherQuartz}: later reads of it see the mod's object. */
    public static void mcc$set$blockNetherQuartz(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.quartz_block, value);
    }

    /** Block.blockRedstone = Blocks.redstone_block */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$blockRedstone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.redstone_block);
    }

    /** A mod assigned {@code blockRedstone}: later reads of it see the mod's object. */
    public static void mcc$set$blockRedstone(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.redstone_block, value);
    }

    /** Block.blockSnow = Blocks.snow */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$blockSnow() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.snow);
    }

    /** A mod assigned {@code blockSnow}: later reads of it see the mod's object. */
    public static void mcc$set$blockSnow(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.snow, value);
    }

    /** Block.bookShelf = Blocks.bookshelf */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$bookShelf() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.bookshelf);
    }

    /** A mod assigned {@code bookShelf}: later reads of it see the mod's object. */
    public static void mcc$set$bookShelf(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.bookshelf, value);
    }

    /** Block.brewingStand = Blocks.brewing_stand */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$brewingStand() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.brewing_stand);
    }

    /** A mod assigned {@code brewingStand}: later reads of it see the mod's object. */
    public static void mcc$set$brewingStand(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.brewing_stand, value);
    }

    /** Block.brick = Blocks.brick_block */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$brick() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.brick_block);
    }

    /** A mod assigned {@code brick}: later reads of it see the mod's object. */
    public static void mcc$set$brick(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.brick_block, value);
    }

    /** Block.cactus = Blocks.cactus */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$cactus() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.cactus);
    }

    /** A mod assigned {@code cactus}: later reads of it see the mod's object. */
    public static void mcc$set$cactus(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.cactus, value);
    }

    /** Block.cake = Blocks.cake */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$cake() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.cake);
    }

    /** A mod assigned {@code cake}: later reads of it see the mod's object. */
    public static void mcc$set$cake(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.cake, value);
    }

    /** Block.carpet = Blocks.carpet */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$carpet() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.carpet);
    }

    /** A mod assigned {@code carpet}: later reads of it see the mod's object. */
    public static void mcc$set$carpet(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.carpet, value);
    }

    /** Block.carrot = Blocks.carrots */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$carrot() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.carrots);
    }

    /** A mod assigned {@code carrot}: later reads of it see the mod's object. */
    public static void mcc$set$carrot(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.carrots, value);
    }

    /** Block.cauldron = Blocks.cauldron */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockCauldron mcc$get$cauldron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockCauldron.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.cauldron);
    }

    /** A mod assigned {@code cauldron}: later reads of it see the mod's object. */
    public static void mcc$set$cauldron(legacyconnector.v1_7_10.net.minecraft.block.BlockCauldron value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.cauldron, value);
    }

    /** Block.chest = Blocks.chest */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockChest mcc$get$chest() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockChest.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.chest);
    }

    /** A mod assigned {@code chest}: later reads of it see the mod's object. */
    public static void mcc$set$chest(legacyconnector.v1_7_10.net.minecraft.block.BlockChest value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.chest, value);
    }

    /** Block.chestTrapped = Blocks.trapped_chest */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$chestTrapped() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.trapped_chest);
    }

    /** A mod assigned {@code chestTrapped}: later reads of it see the mod's object. */
    public static void mcc$set$chestTrapped(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.trapped_chest, value);
    }

    /** Block.cloth = Blocks.wool */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$cloth() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.wool);
    }

    /** A mod assigned {@code cloth}: later reads of it see the mod's object. */
    public static void mcc$set$cloth(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.wool, value);
    }

    /** Block.coalBlock = Blocks.coal_block */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$coalBlock() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.coal_block);
    }

    /** A mod assigned {@code coalBlock}: later reads of it see the mod's object. */
    public static void mcc$set$coalBlock(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.coal_block, value);
    }

    /** Block.cobblestone = Blocks.cobblestone */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$cobblestone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.cobblestone);
    }

    /** A mod assigned {@code cobblestone}: later reads of it see the mod's object. */
    public static void mcc$set$cobblestone(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.cobblestone, value);
    }

    /** Block.cobblestoneMossy = Blocks.mossy_cobblestone */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$cobblestoneMossy() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.mossy_cobblestone);
    }

    /** A mod assigned {@code cobblestoneMossy}: later reads of it see the mod's object. */
    public static void mcc$set$cobblestoneMossy(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.mossy_cobblestone, value);
    }

    /** Block.cobblestoneWall = Blocks.cobblestone_wall */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$cobblestoneWall() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.cobblestone_wall);
    }

    /** A mod assigned {@code cobblestoneWall}: later reads of it see the mod's object. */
    public static void mcc$set$cobblestoneWall(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.cobblestone_wall, value);
    }

    /** Block.cocoaPlant = Blocks.cocoa */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$cocoaPlant() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.cocoa);
    }

    /** A mod assigned {@code cocoaPlant}: later reads of it see the mod's object. */
    public static void mcc$set$cocoaPlant(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.cocoa, value);
    }

    /** Block.commandBlock = Blocks.command_block */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$commandBlock() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.command_block);
    }

    /** A mod assigned {@code commandBlock}: later reads of it see the mod's object. */
    public static void mcc$set$commandBlock(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.command_block, value);
    }

    /** Block.crops = Blocks.wheat */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$crops() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.wheat);
    }

    /** A mod assigned {@code crops}: later reads of it see the mod's object. */
    public static void mcc$set$crops(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.wheat, value);
    }

    /** Block.daylightSensor = Blocks.daylight_detector */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockDaylightDetector mcc$get$daylightSensor() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockDaylightDetector.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.daylight_detector);
    }

    /** A mod assigned {@code daylightSensor}: later reads of it see the mod's object. */
    public static void mcc$set$daylightSensor(legacyconnector.v1_7_10.net.minecraft.block.BlockDaylightDetector value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.daylight_detector, value);
    }

    /** Block.deadBush = Blocks.deadbush */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockDeadBush mcc$get$deadBush() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockDeadBush.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.deadbush);
    }

    /** A mod assigned {@code deadBush}: later reads of it see the mod's object. */
    public static void mcc$set$deadBush(legacyconnector.v1_7_10.net.minecraft.block.BlockDeadBush value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.deadbush, value);
    }

    /** Block.dirt = Blocks.dirt */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$dirt() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.dirt);
    }

    /** A mod assigned {@code dirt}: later reads of it see the mod's object. */
    public static void mcc$set$dirt(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.dirt, value);
    }

    /** Block.dispenser = Blocks.dispenser */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$dispenser() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.dispenser);
    }

    /** A mod assigned {@code dispenser}: later reads of it see the mod's object. */
    public static void mcc$set$dispenser(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.dispenser, value);
    }

    /** Block.doorIron = Blocks.iron_door */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$doorIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.iron_door);
    }

    /** A mod assigned {@code doorIron}: later reads of it see the mod's object. */
    public static void mcc$set$doorIron(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.iron_door, value);
    }

    /** Block.doorWood = Blocks.wooden_door */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$doorWood() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.wooden_door);
    }

    /** A mod assigned {@code doorWood}: later reads of it see the mod's object. */
    public static void mcc$set$doorWood(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.wooden_door, value);
    }

    /** Block.dragonEgg = Blocks.dragon_egg */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$dragonEgg() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.dragon_egg);
    }

    /** A mod assigned {@code dragonEgg}: later reads of it see the mod's object. */
    public static void mcc$set$dragonEgg(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.dragon_egg, value);
    }

    /** Block.dropper = Blocks.dropper */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$dropper() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.dropper);
    }

    /** A mod assigned {@code dropper}: later reads of it see the mod's object. */
    public static void mcc$set$dropper(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.dropper, value);
    }

    /** Block.enchantmentTable = Blocks.enchanting_table */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$enchantmentTable() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.enchanting_table);
    }

    /** A mod assigned {@code enchantmentTable}: later reads of it see the mod's object. */
    public static void mcc$set$enchantmentTable(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.enchanting_table, value);
    }

    /** Block.endPortal = Blocks.end_portal */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$endPortal() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.end_portal);
    }

    /** A mod assigned {@code endPortal}: later reads of it see the mod's object. */
    public static void mcc$set$endPortal(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.end_portal, value);
    }

    /** Block.endPortalFrame = Blocks.end_portal_frame */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$endPortalFrame() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.end_portal_frame);
    }

    /** A mod assigned {@code endPortalFrame}: later reads of it see the mod's object. */
    public static void mcc$set$endPortalFrame(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.end_portal_frame, value);
    }

    /** Block.enderChest = Blocks.ender_chest */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$enderChest() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.ender_chest);
    }

    /** A mod assigned {@code enderChest}: later reads of it see the mod's object. */
    public static void mcc$set$enderChest(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.ender_chest, value);
    }

    /** Block.fence = Blocks.fence */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$fence() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.fence);
    }

    /** A mod assigned {@code fence}: later reads of it see the mod's object. */
    public static void mcc$set$fence(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.fence, value);
    }

    /** Block.fenceGate = Blocks.fence_gate */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$fenceGate() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.fence_gate);
    }

    /** A mod assigned {@code fenceGate}: later reads of it see the mod's object. */
    public static void mcc$set$fenceGate(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.fence_gate, value);
    }

    /** Block.fenceIron = Blocks.iron_bars */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$fenceIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.iron_bars);
    }

    /** A mod assigned {@code fenceIron}: later reads of it see the mod's object. */
    public static void mcc$set$fenceIron(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.iron_bars, value);
    }

    /** Block.fire = Blocks.fire */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockFire mcc$get$fire() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockFire.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.fire);
    }

    /** A mod assigned {@code fire}: later reads of it see the mod's object. */
    public static void mcc$set$fire(legacyconnector.v1_7_10.net.minecraft.block.BlockFire value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.fire, value);
    }

    /** Block.flowerPot = Blocks.flower_pot */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$flowerPot() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.flower_pot);
    }

    /** A mod assigned {@code flowerPot}: later reads of it see the mod's object. */
    public static void mcc$set$flowerPot(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.flower_pot, value);
    }

    /** Block.furnaceBurning = Blocks.lit_furnace */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$furnaceBurning() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.lit_furnace);
    }

    /** A mod assigned {@code furnaceBurning}: later reads of it see the mod's object. */
    public static void mcc$set$furnaceBurning(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.lit_furnace, value);
    }

    /** Block.furnaceIdle = Blocks.furnace */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$furnaceIdle() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.furnace);
    }

    /** A mod assigned {@code furnaceIdle}: later reads of it see the mod's object. */
    public static void mcc$set$furnaceIdle(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.furnace, value);
    }

    /** Block.glass = Blocks.glass */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$glass() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.glass);
    }

    /** A mod assigned {@code glass}: later reads of it see the mod's object. */
    public static void mcc$set$glass(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.glass, value);
    }

    /** Block.glowStone = Blocks.glowstone */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$glowStone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.glowstone);
    }

    /** A mod assigned {@code glowStone}: later reads of it see the mod's object. */
    public static void mcc$set$glowStone(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.glowstone, value);
    }

    /** Block.grass = Blocks.grass */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockGrass mcc$get$grass() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockGrass.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.grass);
    }

    /** A mod assigned {@code grass}: later reads of it see the mod's object. */
    public static void mcc$set$grass(legacyconnector.v1_7_10.net.minecraft.block.BlockGrass value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.grass, value);
    }

    /** Block.gravel = Blocks.gravel */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$gravel() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.gravel);
    }

    /** A mod assigned {@code gravel}: later reads of it see the mod's object. */
    public static void mcc$set$gravel(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.gravel, value);
    }

    /** Block.hardenedClay = Blocks.hardened_clay */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$hardenedClay() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.hardened_clay);
    }

    /** A mod assigned {@code hardenedClay}: later reads of it see the mod's object. */
    public static void mcc$set$hardenedClay(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.hardened_clay, value);
    }

    /** Block.hay = Blocks.hay_block */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$hay() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.hay_block);
    }

    /** A mod assigned {@code hay}: later reads of it see the mod's object. */
    public static void mcc$set$hay(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.hay_block, value);
    }

    /** Block.hopperBlock = Blocks.hopper */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockHopper mcc$get$hopperBlock() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockHopper.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.hopper);
    }

    /** A mod assigned {@code hopperBlock}: later reads of it see the mod's object. */
    public static void mcc$set$hopperBlock(legacyconnector.v1_7_10.net.minecraft.block.BlockHopper value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.hopper, value);
    }

    /** Block.ice = Blocks.ice */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$ice() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.ice);
    }

    /** A mod assigned {@code ice}: later reads of it see the mod's object. */
    public static void mcc$set$ice(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.ice, value);
    }

    /** Block.jukebox = Blocks.jukebox */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$jukebox() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.jukebox);
    }

    /** A mod assigned {@code jukebox}: later reads of it see the mod's object. */
    public static void mcc$set$jukebox(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.jukebox, value);
    }

    /** Block.ladder = Blocks.ladder */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$ladder() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.ladder);
    }

    /** A mod assigned {@code ladder}: later reads of it see the mod's object. */
    public static void mcc$set$ladder(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.ladder, value);
    }

    /** Block.lavaMoving = Blocks.flowing_lava */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockLiquid mcc$get$lavaMoving() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockLiquid.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.flowing_lava);
    }

    /** A mod assigned {@code lavaMoving}: later reads of it see the mod's object. */
    public static void mcc$set$lavaMoving(legacyconnector.v1_7_10.net.minecraft.block.BlockLiquid value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.flowing_lava, value);
    }

    /** Block.lavaStill = Blocks.lava */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$lavaStill() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.lava);
    }

    /** A mod assigned {@code lavaStill}: later reads of it see the mod's object. */
    public static void mcc$set$lavaStill(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.lava, value);
    }

    /** Block.leaves = Blocks.leaves */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockLeaves mcc$get$leaves() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockLeaves.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.leaves);
    }

    /** A mod assigned {@code leaves}: later reads of it see the mod's object. */
    public static void mcc$set$leaves(legacyconnector.v1_7_10.net.minecraft.block.BlockLeaves value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.leaves, value);
    }

    /** Block.lever = Blocks.lever */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$lever() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.lever);
    }

    /** A mod assigned {@code lever}: later reads of it see the mod's object. */
    public static void mcc$set$lever(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.lever, value);
    }

    /** Block.melon = Blocks.melon_block */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$melon() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.melon_block);
    }

    /** A mod assigned {@code melon}: later reads of it see the mod's object. */
    public static void mcc$set$melon(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.melon_block, value);
    }

    /** Block.melonStem = Blocks.melon_stem */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$melonStem() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.melon_stem);
    }

    /** A mod assigned {@code melonStem}: later reads of it see the mod's object. */
    public static void mcc$set$melonStem(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.melon_stem, value);
    }

    /** Block.mobSpawner = Blocks.mob_spawner */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$mobSpawner() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.mob_spawner);
    }

    /** A mod assigned {@code mobSpawner}: later reads of it see the mod's object. */
    public static void mcc$set$mobSpawner(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.mob_spawner, value);
    }

    /** Block.mushroomBrown = Blocks.brown_mushroom */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockFlower mcc$get$mushroomBrown() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockFlower.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.brown_mushroom);
    }

    /** A mod assigned {@code mushroomBrown}: later reads of it see the mod's object. */
    public static void mcc$set$mushroomBrown(legacyconnector.v1_7_10.net.minecraft.block.BlockFlower value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.brown_mushroom, value);
    }

    /** Block.mushroomCapBrown = Blocks.brown_mushroom_block */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$mushroomCapBrown() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.brown_mushroom_block);
    }

    /** A mod assigned {@code mushroomCapBrown}: later reads of it see the mod's object. */
    public static void mcc$set$mushroomCapBrown(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.brown_mushroom_block, value);
    }

    /** Block.mushroomCapRed = Blocks.red_mushroom_block */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$mushroomCapRed() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.red_mushroom_block);
    }

    /** A mod assigned {@code mushroomCapRed}: later reads of it see the mod's object. */
    public static void mcc$set$mushroomCapRed(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.red_mushroom_block, value);
    }

    /** Block.mushroomRed = Blocks.red_mushroom */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockFlower mcc$get$mushroomRed() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockFlower.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.red_mushroom);
    }

    /** A mod assigned {@code mushroomRed}: later reads of it see the mod's object. */
    public static void mcc$set$mushroomRed(legacyconnector.v1_7_10.net.minecraft.block.BlockFlower value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.red_mushroom, value);
    }

    /** Block.music = Blocks.noteblock */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$music() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.noteblock);
    }

    /** A mod assigned {@code music}: later reads of it see the mod's object. */
    public static void mcc$set$music(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.noteblock, value);
    }

    /** Block.mycelium = Blocks.mycelium */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockMycelium mcc$get$mycelium() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockMycelium.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.mycelium);
    }

    /** A mod assigned {@code mycelium}: later reads of it see the mod's object. */
    public static void mcc$set$mycelium(legacyconnector.v1_7_10.net.minecraft.block.BlockMycelium value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.mycelium, value);
    }

    /** Block.netherBrick = Blocks.nether_brick */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$netherBrick() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.nether_brick);
    }

    /** A mod assigned {@code netherBrick}: later reads of it see the mod's object. */
    public static void mcc$set$netherBrick(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.nether_brick, value);
    }

    /** Block.netherFence = Blocks.nether_brick_fence */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$netherFence() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.nether_brick_fence);
    }

    /** A mod assigned {@code netherFence}: later reads of it see the mod's object. */
    public static void mcc$set$netherFence(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.nether_brick_fence, value);
    }

    /** Block.netherStalk = Blocks.nether_wart */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$netherStalk() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.nether_wart);
    }

    /** A mod assigned {@code netherStalk}: later reads of it see the mod's object. */
    public static void mcc$set$netherStalk(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.nether_wart, value);
    }

    /** Block.netherrack = Blocks.netherrack */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$netherrack() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.netherrack);
    }

    /** A mod assigned {@code netherrack}: later reads of it see the mod's object. */
    public static void mcc$set$netherrack(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.netherrack, value);
    }

    /** Block.obsidian = Blocks.obsidian */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$obsidian() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.obsidian);
    }

    /** A mod assigned {@code obsidian}: later reads of it see the mod's object. */
    public static void mcc$set$obsidian(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.obsidian, value);
    }

    /** Block.oreCoal = Blocks.coal_ore */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$oreCoal() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.coal_ore);
    }

    /** A mod assigned {@code oreCoal}: later reads of it see the mod's object. */
    public static void mcc$set$oreCoal(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.coal_ore, value);
    }

    /** Block.oreDiamond = Blocks.diamond_ore */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$oreDiamond() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.diamond_ore);
    }

    /** A mod assigned {@code oreDiamond}: later reads of it see the mod's object. */
    public static void mcc$set$oreDiamond(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.diamond_ore, value);
    }

    /** Block.oreEmerald = Blocks.emerald_ore */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$oreEmerald() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.emerald_ore);
    }

    /** A mod assigned {@code oreEmerald}: later reads of it see the mod's object. */
    public static void mcc$set$oreEmerald(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.emerald_ore, value);
    }

    /** Block.oreGold = Blocks.gold_ore */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$oreGold() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.gold_ore);
    }

    /** A mod assigned {@code oreGold}: later reads of it see the mod's object. */
    public static void mcc$set$oreGold(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.gold_ore, value);
    }

    /** Block.oreIron = Blocks.iron_ore */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$oreIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.iron_ore);
    }

    /** A mod assigned {@code oreIron}: later reads of it see the mod's object. */
    public static void mcc$set$oreIron(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.iron_ore, value);
    }

    /** Block.oreLapis = Blocks.lapis_ore */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$oreLapis() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.lapis_ore);
    }

    /** A mod assigned {@code oreLapis}: later reads of it see the mod's object. */
    public static void mcc$set$oreLapis(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.lapis_ore, value);
    }

    /** Block.oreNetherQuartz = Blocks.quartz_ore */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$oreNetherQuartz() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.quartz_ore);
    }

    /** A mod assigned {@code oreNetherQuartz}: later reads of it see the mod's object. */
    public static void mcc$set$oreNetherQuartz(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.quartz_ore, value);
    }

    /** Block.oreRedstone = Blocks.redstone_ore */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$oreRedstone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.redstone_ore);
    }

    /** A mod assigned {@code oreRedstone}: later reads of it see the mod's object. */
    public static void mcc$set$oreRedstone(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.redstone_ore, value);
    }

    /** Block.oreRedstoneGlowing = Blocks.lit_redstone_ore */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$oreRedstoneGlowing() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.lit_redstone_ore);
    }

    /** A mod assigned {@code oreRedstoneGlowing}: later reads of it see the mod's object. */
    public static void mcc$set$oreRedstoneGlowing(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.lit_redstone_ore, value);
    }

    /** Block.pistonBase = Blocks.piston */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockPistonBase mcc$get$pistonBase() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockPistonBase.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.piston);
    }

    /** A mod assigned {@code pistonBase}: later reads of it see the mod's object. */
    public static void mcc$set$pistonBase(legacyconnector.v1_7_10.net.minecraft.block.BlockPistonBase value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.piston, value);
    }

    /** Block.pistonExtension = Blocks.piston_head */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockPistonExtension mcc$get$pistonExtension() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockPistonExtension.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.piston_head);
    }

    /** A mod assigned {@code pistonExtension}: later reads of it see the mod's object. */
    public static void mcc$set$pistonExtension(legacyconnector.v1_7_10.net.minecraft.block.BlockPistonExtension value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.piston_head, value);
    }

    /** Block.pistonMoving = Blocks.piston_extension */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockPistonMoving mcc$get$pistonMoving() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockPistonMoving.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.piston_extension);
    }

    /** A mod assigned {@code pistonMoving}: later reads of it see the mod's object. */
    public static void mcc$set$pistonMoving(legacyconnector.v1_7_10.net.minecraft.block.BlockPistonMoving value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.piston_extension, value);
    }

    /** Block.pistonStickyBase = Blocks.sticky_piston */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockPistonBase mcc$get$pistonStickyBase() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockPistonBase.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.sticky_piston);
    }

    /** A mod assigned {@code pistonStickyBase}: later reads of it see the mod's object. */
    public static void mcc$set$pistonStickyBase(legacyconnector.v1_7_10.net.minecraft.block.BlockPistonBase value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.sticky_piston, value);
    }

    /** Block.planks = Blocks.planks */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$planks() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.planks);
    }

    /** A mod assigned {@code planks}: later reads of it see the mod's object. */
    public static void mcc$set$planks(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.planks, value);
    }

    /** Block.plantRed = Blocks.red_flower */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockFlower mcc$get$plantRed() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockFlower.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.red_flower);
    }

    /** A mod assigned {@code plantRed}: later reads of it see the mod's object. */
    public static void mcc$set$plantRed(legacyconnector.v1_7_10.net.minecraft.block.BlockFlower value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.red_flower, value);
    }

    /** Block.plantYellow = Blocks.yellow_flower */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockFlower mcc$get$plantYellow() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockFlower.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.yellow_flower);
    }

    /** A mod assigned {@code plantYellow}: later reads of it see the mod's object. */
    public static void mcc$set$plantYellow(legacyconnector.v1_7_10.net.minecraft.block.BlockFlower value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.yellow_flower, value);
    }

    /** Block.portal = Blocks.portal */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockPortal mcc$get$portal() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockPortal.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.portal);
    }

    /** A mod assigned {@code portal}: later reads of it see the mod's object. */
    public static void mcc$set$portal(legacyconnector.v1_7_10.net.minecraft.block.BlockPortal value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.portal, value);
    }

    /** Block.potato = Blocks.potatoes */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$potato() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.potatoes);
    }

    /** A mod assigned {@code potato}: later reads of it see the mod's object. */
    public static void mcc$set$potato(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.potatoes, value);
    }

    /** Block.pressurePlateGold = Blocks.light_weighted_pressure_plate */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$pressurePlateGold() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.light_weighted_pressure_plate);
    }

    /** A mod assigned {@code pressurePlateGold}: later reads of it see the mod's object. */
    public static void mcc$set$pressurePlateGold(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.light_weighted_pressure_plate, value);
    }

    /** Block.pressurePlateIron = Blocks.heavy_weighted_pressure_plate */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$pressurePlateIron() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.heavy_weighted_pressure_plate);
    }

    /** A mod assigned {@code pressurePlateIron}: later reads of it see the mod's object. */
    public static void mcc$set$pressurePlateIron(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.heavy_weighted_pressure_plate, value);
    }

    /** Block.pressurePlatePlanks = Blocks.wooden_pressure_plate */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$pressurePlatePlanks() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.wooden_pressure_plate);
    }

    /** A mod assigned {@code pressurePlatePlanks}: later reads of it see the mod's object. */
    public static void mcc$set$pressurePlatePlanks(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.wooden_pressure_plate, value);
    }

    /** Block.pressurePlateStone = Blocks.stone_pressure_plate */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$pressurePlateStone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone_pressure_plate);
    }

    /** A mod assigned {@code pressurePlateStone}: later reads of it see the mod's object. */
    public static void mcc$set$pressurePlateStone(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone_pressure_plate, value);
    }

    /** Block.pumpkin = Blocks.pumpkin */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$pumpkin() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.pumpkin);
    }

    /** A mod assigned {@code pumpkin}: later reads of it see the mod's object. */
    public static void mcc$set$pumpkin(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.pumpkin, value);
    }

    /** Block.pumpkinLantern = Blocks.lit_pumpkin */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$pumpkinLantern() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.lit_pumpkin);
    }

    /** A mod assigned {@code pumpkinLantern}: later reads of it see the mod's object. */
    public static void mcc$set$pumpkinLantern(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.lit_pumpkin, value);
    }

    /** Block.pumpkinStem = Blocks.pumpkin_stem */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$pumpkinStem() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.pumpkin_stem);
    }

    /** A mod assigned {@code pumpkinStem}: later reads of it see the mod's object. */
    public static void mcc$set$pumpkinStem(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.pumpkin_stem, value);
    }

    /** Block.rail = Blocks.rail */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$rail() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.rail);
    }

    /** A mod assigned {@code rail}: later reads of it see the mod's object. */
    public static void mcc$set$rail(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.rail, value);
    }

    /** Block.railActivator = Blocks.activator_rail */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$railActivator() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.activator_rail);
    }

    /** A mod assigned {@code railActivator}: later reads of it see the mod's object. */
    public static void mcc$set$railActivator(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.activator_rail, value);
    }

    /** Block.railDetector = Blocks.detector_rail */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$railDetector() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.detector_rail);
    }

    /** A mod assigned {@code railDetector}: later reads of it see the mod's object. */
    public static void mcc$set$railDetector(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.detector_rail, value);
    }

    /** Block.railPowered = Blocks.golden_rail */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$railPowered() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.golden_rail);
    }

    /** A mod assigned {@code railPowered}: later reads of it see the mod's object. */
    public static void mcc$set$railPowered(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.golden_rail, value);
    }

    /** Block.redstoneComparatorActive = Blocks.powered_comparator */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneComparator mcc$get$redstoneComparatorActive() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneComparator.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.powered_comparator);
    }

    /** A mod assigned {@code redstoneComparatorActive}: later reads of it see the mod's object. */
    public static void mcc$set$redstoneComparatorActive(legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneComparator value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.powered_comparator, value);
    }

    /** Block.redstoneComparatorIdle = Blocks.unpowered_comparator */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneComparator mcc$get$redstoneComparatorIdle() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneComparator.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.unpowered_comparator);
    }

    /** A mod assigned {@code redstoneComparatorIdle}: later reads of it see the mod's object. */
    public static void mcc$set$redstoneComparatorIdle(legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneComparator value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.unpowered_comparator, value);
    }

    /** Block.redstoneLampActive = Blocks.lit_redstone_lamp */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$redstoneLampActive() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.lit_redstone_lamp);
    }

    /** A mod assigned {@code redstoneLampActive}: later reads of it see the mod's object. */
    public static void mcc$set$redstoneLampActive(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.lit_redstone_lamp, value);
    }

    /** Block.redstoneLampIdle = Blocks.redstone_lamp */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$redstoneLampIdle() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.redstone_lamp);
    }

    /** A mod assigned {@code redstoneLampIdle}: later reads of it see the mod's object. */
    public static void mcc$set$redstoneLampIdle(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.redstone_lamp, value);
    }

    /** Block.redstoneRepeaterActive = Blocks.powered_repeater */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneRepeater mcc$get$redstoneRepeaterActive() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneRepeater.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.powered_repeater);
    }

    /** A mod assigned {@code redstoneRepeaterActive}: later reads of it see the mod's object. */
    public static void mcc$set$redstoneRepeaterActive(legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneRepeater value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.powered_repeater, value);
    }

    /** Block.redstoneRepeaterIdle = Blocks.unpowered_repeater */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneRepeater mcc$get$redstoneRepeaterIdle() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneRepeater.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.unpowered_repeater);
    }

    /** A mod assigned {@code redstoneRepeaterIdle}: later reads of it see the mod's object. */
    public static void mcc$set$redstoneRepeaterIdle(legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneRepeater value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.unpowered_repeater, value);
    }

    /** Block.redstoneWire = Blocks.redstone_wire */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneWire mcc$get$redstoneWire() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneWire.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.redstone_wire);
    }

    /** A mod assigned {@code redstoneWire}: later reads of it see the mod's object. */
    public static void mcc$set$redstoneWire(legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneWire value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.redstone_wire, value);
    }

    /** Block.reed = Blocks.reeds */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$reed() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.reeds);
    }

    /** A mod assigned {@code reed}: later reads of it see the mod's object. */
    public static void mcc$set$reed(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.reeds, value);
    }

    /** Block.sand = Blocks.sand */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$sand() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.sand);
    }

    /** A mod assigned {@code sand}: later reads of it see the mod's object. */
    public static void mcc$set$sand(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.sand, value);
    }

    /** Block.sandStone = Blocks.sandstone */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$sandStone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.sandstone);
    }

    /** A mod assigned {@code sandStone}: later reads of it see the mod's object. */
    public static void mcc$set$sandStone(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.sandstone, value);
    }

    /** Block.sapling = Blocks.sapling */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$sapling() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.sapling);
    }

    /** A mod assigned {@code sapling}: later reads of it see the mod's object. */
    public static void mcc$set$sapling(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.sapling, value);
    }

    /** Block.signPost = Blocks.standing_sign */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$signPost() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.standing_sign);
    }

    /** A mod assigned {@code signPost}: later reads of it see the mod's object. */
    public static void mcc$set$signPost(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.standing_sign, value);
    }

    /** Block.signWall = Blocks.wall_sign */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$signWall() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.wall_sign);
    }

    /** A mod assigned {@code signWall}: later reads of it see the mod's object. */
    public static void mcc$set$signWall(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.wall_sign, value);
    }

    /** Block.silverfish = Blocks.monster_egg */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$silverfish() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.monster_egg);
    }

    /** A mod assigned {@code silverfish}: later reads of it see the mod's object. */
    public static void mcc$set$silverfish(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.monster_egg, value);
    }

    /** Block.skull = Blocks.skull */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$skull() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.skull);
    }

    /** A mod assigned {@code skull}: later reads of it see the mod's object. */
    public static void mcc$set$skull(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.skull, value);
    }

    /** Block.slowSand = Blocks.soul_sand */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$slowSand() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.soul_sand);
    }

    /** A mod assigned {@code slowSand}: later reads of it see the mod's object. */
    public static void mcc$set$slowSand(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.soul_sand, value);
    }

    /** Block.snow = Blocks.snow_layer */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$snow() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.snow_layer);
    }

    /** A mod assigned {@code snow}: later reads of it see the mod's object. */
    public static void mcc$set$snow(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.snow_layer, value);
    }

    /** Block.sponge = Blocks.sponge */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$sponge() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.sponge);
    }

    /** A mod assigned {@code sponge}: later reads of it see the mod's object. */
    public static void mcc$set$sponge(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.sponge, value);
    }

    /** Block.stainedClay = Blocks.stained_hardened_clay */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$stainedClay() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.stained_hardened_clay);
    }

    /** A mod assigned {@code stainedClay}: later reads of it see the mod's object. */
    public static void mcc$set$stainedClay(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.stained_hardened_clay, value);
    }

    /** Block.stairsBrick = Blocks.brick_stairs */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$stairsBrick() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.brick_stairs);
    }

    /** A mod assigned {@code stairsBrick}: later reads of it see the mod's object. */
    public static void mcc$set$stairsBrick(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.brick_stairs, value);
    }

    /** Block.stairsCobblestone = Blocks.stone_stairs */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$stairsCobblestone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone_stairs);
    }

    /** A mod assigned {@code stairsCobblestone}: later reads of it see the mod's object. */
    public static void mcc$set$stairsCobblestone(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone_stairs, value);
    }

    /** Block.stairsNetherBrick = Blocks.nether_brick_stairs */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$stairsNetherBrick() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.nether_brick_stairs);
    }

    /** A mod assigned {@code stairsNetherBrick}: later reads of it see the mod's object. */
    public static void mcc$set$stairsNetherBrick(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.nether_brick_stairs, value);
    }

    /** Block.stairsNetherQuartz = Blocks.quartz_stairs */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$stairsNetherQuartz() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.quartz_stairs);
    }

    /** A mod assigned {@code stairsNetherQuartz}: later reads of it see the mod's object. */
    public static void mcc$set$stairsNetherQuartz(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.quartz_stairs, value);
    }

    /** Block.stairsSandStone = Blocks.sandstone_stairs */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$stairsSandStone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.sandstone_stairs);
    }

    /** A mod assigned {@code stairsSandStone}: later reads of it see the mod's object. */
    public static void mcc$set$stairsSandStone(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.sandstone_stairs, value);
    }

    /** Block.stairsStoneBrick = Blocks.stone_brick_stairs */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$stairsStoneBrick() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone_brick_stairs);
    }

    /** A mod assigned {@code stairsStoneBrick}: later reads of it see the mod's object. */
    public static void mcc$set$stairsStoneBrick(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone_brick_stairs, value);
    }

    /** Block.stairsWoodBirch = Blocks.birch_stairs */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$stairsWoodBirch() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.birch_stairs);
    }

    /** A mod assigned {@code stairsWoodBirch}: later reads of it see the mod's object. */
    public static void mcc$set$stairsWoodBirch(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.birch_stairs, value);
    }

    /** Block.stairsWoodJungle = Blocks.jungle_stairs */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$stairsWoodJungle() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.jungle_stairs);
    }

    /** A mod assigned {@code stairsWoodJungle}: later reads of it see the mod's object. */
    public static void mcc$set$stairsWoodJungle(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.jungle_stairs, value);
    }

    /** Block.stairsWoodOak = Blocks.oak_stairs */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$stairsWoodOak() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.oak_stairs);
    }

    /** A mod assigned {@code stairsWoodOak}: later reads of it see the mod's object. */
    public static void mcc$set$stairsWoodOak(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.oak_stairs, value);
    }

    /** Block.stairsWoodSpruce = Blocks.spruce_stairs */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$stairsWoodSpruce() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.spruce_stairs);
    }

    /** A mod assigned {@code stairsWoodSpruce}: later reads of it see the mod's object. */
    public static void mcc$set$stairsWoodSpruce(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.spruce_stairs, value);
    }

    /** Block.stone = Blocks.stone */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$stone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone);
    }

    /** A mod assigned {@code stone}: later reads of it see the mod's object. */
    public static void mcc$set$stone(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone, value);
    }

    /** Block.stoneBrick = Blocks.stonebrick */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$stoneBrick() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.stonebrick);
    }

    /** A mod assigned {@code stoneBrick}: later reads of it see the mod's object. */
    public static void mcc$set$stoneBrick(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.stonebrick, value);
    }

    /** Block.stoneButton = Blocks.stone_button */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$stoneButton() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone_button);
    }

    /** A mod assigned {@code stoneButton}: later reads of it see the mod's object. */
    public static void mcc$set$stoneButton(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone_button, value);
    }

    /** Block.stoneDoubleSlab = Blocks.double_stone_slab */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockSlab mcc$get$stoneDoubleSlab() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockSlab.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.double_stone_slab);
    }

    /** A mod assigned {@code stoneDoubleSlab}: later reads of it see the mod's object. */
    public static void mcc$set$stoneDoubleSlab(legacyconnector.v1_7_10.net.minecraft.block.BlockSlab value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.double_stone_slab, value);
    }

    /** Block.stoneSingleSlab = Blocks.stone_slab */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockSlab mcc$get$stoneSingleSlab() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockSlab.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone_slab);
    }

    /** A mod assigned {@code stoneSingleSlab}: later reads of it see the mod's object. */
    public static void mcc$set$stoneSingleSlab(legacyconnector.v1_7_10.net.minecraft.block.BlockSlab value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone_slab, value);
    }

    /** Block.tallGrass = Blocks.tallgrass */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockTallGrass mcc$get$tallGrass() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockTallGrass.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.tallgrass);
    }

    /** A mod assigned {@code tallGrass}: later reads of it see the mod's object. */
    public static void mcc$set$tallGrass(legacyconnector.v1_7_10.net.minecraft.block.BlockTallGrass value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.tallgrass, value);
    }

    /** Block.thinGlass = Blocks.glass_pane */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$thinGlass() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.glass_pane);
    }

    /** A mod assigned {@code thinGlass}: later reads of it see the mod's object. */
    public static void mcc$set$thinGlass(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.glass_pane, value);
    }

    /** Block.tilledField = Blocks.farmland */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$tilledField() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.farmland);
    }

    /** A mod assigned {@code tilledField}: later reads of it see the mod's object. */
    public static void mcc$set$tilledField(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.farmland, value);
    }

    /** Block.tnt = Blocks.tnt */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$tnt() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.tnt);
    }

    /** A mod assigned {@code tnt}: later reads of it see the mod's object. */
    public static void mcc$set$tnt(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.tnt, value);
    }

    /** Block.torchRedstoneActive = Blocks.redstone_torch */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$torchRedstoneActive() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.redstone_torch);
    }

    /** A mod assigned {@code torchRedstoneActive}: later reads of it see the mod's object. */
    public static void mcc$set$torchRedstoneActive(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.redstone_torch, value);
    }

    /** Block.torchRedstoneIdle = Blocks.unlit_redstone_torch */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$torchRedstoneIdle() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.unlit_redstone_torch);
    }

    /** A mod assigned {@code torchRedstoneIdle}: later reads of it see the mod's object. */
    public static void mcc$set$torchRedstoneIdle(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.unlit_redstone_torch, value);
    }

    /** Block.torchWood = Blocks.torch */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$torchWood() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.torch);
    }

    /** A mod assigned {@code torchWood}: later reads of it see the mod's object. */
    public static void mcc$set$torchWood(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.torch, value);
    }

    /** Block.trapdoor = Blocks.trapdoor */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$trapdoor() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.trapdoor);
    }

    /** A mod assigned {@code trapdoor}: later reads of it see the mod's object. */
    public static void mcc$set$trapdoor(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.trapdoor, value);
    }

    /** Block.tripWire = Blocks.tripwire */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$tripWire() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.tripwire);
    }

    /** A mod assigned {@code tripWire}: later reads of it see the mod's object. */
    public static void mcc$set$tripWire(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.tripwire, value);
    }

    /** Block.tripWireSource = Blocks.tripwire_hook */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockTripWireHook mcc$get$tripWireSource() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockTripWireHook.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.tripwire_hook);
    }

    /** A mod assigned {@code tripWireSource}: later reads of it see the mod's object. */
    public static void mcc$set$tripWireSource(legacyconnector.v1_7_10.net.minecraft.block.BlockTripWireHook value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.tripwire_hook, value);
    }

    /** Block.vine = Blocks.vine */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$vine() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.vine);
    }

    /** A mod assigned {@code vine}: later reads of it see the mod's object. */
    public static void mcc$set$vine(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.vine, value);
    }

    /** Block.waterMoving = Blocks.flowing_water */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockLiquid mcc$get$waterMoving() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockLiquid.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.flowing_water);
    }

    /** A mod assigned {@code waterMoving}: later reads of it see the mod's object. */
    public static void mcc$set$waterMoving(legacyconnector.v1_7_10.net.minecraft.block.BlockLiquid value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.flowing_water, value);
    }

    /** Block.waterStill = Blocks.water */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$waterStill() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.water);
    }

    /** A mod assigned {@code waterStill}: later reads of it see the mod's object. */
    public static void mcc$set$waterStill(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.water, value);
    }

    /** Block.waterlily = Blocks.waterlily */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$waterlily() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.waterlily);
    }

    /** A mod assigned {@code waterlily}: later reads of it see the mod's object. */
    public static void mcc$set$waterlily(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.waterlily, value);
    }

    /** Block.web = Blocks.web */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$web() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.web);
    }

    /** A mod assigned {@code web}: later reads of it see the mod's object. */
    public static void mcc$set$web(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.web, value);
    }

    /** Block.whiteStone = Blocks.end_stone */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$whiteStone() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.end_stone);
    }

    /** A mod assigned {@code whiteStone}: later reads of it see the mod's object. */
    public static void mcc$set$whiteStone(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.end_stone, value);
    }

    /** Block.wood = Blocks.log */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$wood() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.log);
    }

    /** A mod assigned {@code wood}: later reads of it see the mod's object. */
    public static void mcc$set$wood(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.log, value);
    }

    /** Block.woodDoubleSlab = Blocks.double_wooden_slab */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockSlab mcc$get$woodDoubleSlab() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockSlab.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.double_wooden_slab);
    }

    /** A mod assigned {@code woodDoubleSlab}: later reads of it see the mod's object. */
    public static void mcc$set$woodDoubleSlab(legacyconnector.v1_7_10.net.minecraft.block.BlockSlab value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.double_wooden_slab, value);
    }

    /** Block.woodSingleSlab = Blocks.wooden_slab */
    public static legacyconnector.v1_7_10.net.minecraft.block.BlockSlab mcc$get$woodSingleSlab() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.BlockSlab.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.wooden_slab);
    }

    /** A mod assigned {@code woodSingleSlab}: later reads of it see the mod's object. */
    public static void mcc$set$woodSingleSlab(legacyconnector.v1_7_10.net.minecraft.block.BlockSlab value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.wooden_slab, value);
    }

    /** Block.woodenButton = Blocks.wooden_button */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$woodenButton() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.wooden_button);
    }

    /** A mod assigned {@code woodenButton}: later reads of it see the mod's object. */
    public static void mcc$set$woodenButton(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.wooden_button, value);
    }

    /** Block.workbench = Blocks.crafting_table */
    public static legacyconnector.v1_7_10.net.minecraft.block.Block mcc$get$workbench() {
        return Ids.vanillaStatic(legacyconnector.v1_7_10.net.minecraft.block.Block.class, legacyconnector.v1_7_10.net.minecraft.init.Blocks.crafting_table);
    }

    /** A mod assigned {@code workbench}: later reads of it see the mod's object. */
    public static void mcc$set$workbench(legacyconnector.v1_7_10.net.minecraft.block.Block value) {
        Ids.assignStatic(legacyconnector.v1_7_10.net.minecraft.init.Blocks.crafting_table, value);
    }

    // END GENERATED

    private static final java.util.Map<legacyconnector.v1_7_10.net.minecraft.block.Block[], boolean[]> HAS_TILE = new java.util.IdentityHashMap<>();
    private static long hasTileRead;

    /**
     * 1.0 to 1.2.5 {@code Block.isBlockContainer} (the loader names it {@code mcc125$<Feather name>}): whether the block of an id has a tile entity. One table per id space,
     * brought up to date when it is read (at most every 50 ms, mods read it inside loops over blocks); what a mod wrote itself stays set.
     */
    public static synchronized boolean[] mcc$get$mcc125$HAS_BLOCK_ENTITY() {
        legacyconnector.v1_7_10.net.minecraft.block.Block[] blocks = Ids.blocksList();
        boolean[] table = HAS_TILE.get(blocks);
        long now = System.currentTimeMillis();
        if (table != null && now - hasTileRead < 50 && now >= hasTileRead) return table;
        if (table == null) HAS_TILE.put(blocks, table = new boolean[blocks.length]);
        hasTileRead = now;
        for (int i = 0; i < blocks.length; i++) if (blocks[i] != null && blocks[i].hasTileEntity()) table[i] = true;
        return table;
    }
}
