package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyStepSound1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** 1.19.2's look at the block above in {@code Entity.playStepSound}, for hooks at that call; the sound itself stays 1.21.1's unless a hook answers another block. */
@Mixin(value = Entity.class, priority = 100)
public abstract class EntityStepSoundLegacy1192Mixin implements LegacyStepSound1192 {
    @Unique
    private static byte legacyconnector$stepPath;
    /** What {@code lc$stepSound} was left with; null when a hook cancelled it or it played the sound itself. */
    @Unique
    private BlockState legacyconnector$stepState;

    @Shadow
    public abstract Level level();

    @Shadow
    public abstract void playSound(SoundEvent sound, float volume, float pitch);

    /** The block above as the level has it, to see that a hook answered another. */
    @Unique
    private BlockState legacyconnector$stepAbove;

    private void lc$stepSound(BlockPos pos, BlockState state) {
        BlockState above = this.level().getBlockState(pos.above());
        if (above == this.legacyconnector$stepAbove) {
            this.legacyconnector$stepState = state;
            return;
        }
        // the old body: the answered block's sound when it is stepped in, else the floor's; 1.21.1's choice between the two is not asked. The old choice was
        // snow, with 1.18 powder snow, with 1.19 sculk veins too; 1.21.1's tag has the last two, not snow, and four plants of 1.20
        SoundType sound = above.is(net.minecraft.world.level.block.Blocks.SNOW) || above.is(BlockTags.INSIDE_STEP_SOUND_BLOCKS) ? above.getSoundType(this.level(), pos.above(), (Entity) (Object) this)
                : state.getSoundType(this.level(), pos, (Entity) (Object) this);
        this.playSound(sound.getStepSound(), sound.getVolume() * 0.15F, sound.getPitch());
    }

    @Override
    public BlockState legacyconnector$askStepSound(BlockPos pos, BlockState state) {
        byte b = legacyconnector$stepPath;
        if (b == 0) legacyconnector$stepPath = b = LegacyHookTargets.hooked("net/minecraft/world/entity/Entity", "lc$stepSound",
                "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V") ? (byte) 2 : (byte) 1;
        // 1.19.2 returned for a liquid before it looked up
        if (b == 1 || state.liquid()) return state;
        this.legacyconnector$stepState = null;
        this.legacyconnector$stepAbove = this.level().getBlockState(pos.above());
        lc$stepSound(pos, state);
        this.legacyconnector$stepAbove = null;
        BlockState asked = this.legacyconnector$stepState;
        this.legacyconnector$stepState = null;
        return asked;
    }

    @WrapMethod(method = "playStepSound")
    private void legacyconnector$oldStep(BlockPos pos, BlockState state, Operation<Void> original) {
        // a player asked in Player.playStepSound, with the block it stands on
        BlockState asked = (Object) this instanceof Player ? state : legacyconnector$askStepSound(pos, state);
        if (asked != null) original.call(pos, asked);
    }
}
