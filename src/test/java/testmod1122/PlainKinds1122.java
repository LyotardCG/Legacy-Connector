package testmod1122;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFalling;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFurnace;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTorch;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes;
import legacyconnector.v1_12_2.net.minecraft.util.SoundCategory;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's blocks of vanilla kinds that say nothing about their particles, and a world that notes what it is shown. */
public final class PlainKinds1122 {
    public static class Torch extends BlockTorch { }

    public static class Oven extends BlockFurnace {
        public Oven(boolean lit) { super(lit); }
    }

    public static class Dune extends BlockFalling {
        public Dune() { super(Material.SAND); }
    }

    /** Made without a constructor: call {@link #reset} first. */
    public static class Notes extends World {
        private Map<BlockPos, IBlockState> states;
        public List<String> log;

        protected Notes() { super((net.minecraft.world.level.LevelAccessor) null); }

        public Notes reset() {
            states = new HashMap<>();
            log = new ArrayList<>();
            return this;
        }

        @Override public long getSeed() { return 1; }
        @Override public legacyconnector.v1_12_2.net.minecraft.world.chunk.IChunkProvider getChunkProvider() { return null; }
        public void put(BlockPos pos, IBlockState state) { states.put(pos, state); }

        @Override public IBlockState getBlockState(BlockPos pos) { return states.getOrDefault(pos, Blocks.AIR.getDefaultState()); }
        @Override public void spawnParticle(EnumParticleTypes type, double x, double y, double z, double vx, double vy, double vz, int... args) {
            log.add(String.format(java.util.Locale.ROOT, "%s %.2f %.2f %.2f", type, x, y, z));
        }
        @Override public void playSound(double x, double y, double z, SoundEvent sound, SoundCategory category, float volume, float pitch, boolean delay) { log.add("sound"); }
    }

    private PlainKinds1122() { }
}
