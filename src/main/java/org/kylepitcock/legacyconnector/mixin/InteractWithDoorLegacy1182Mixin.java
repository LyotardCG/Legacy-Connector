package org.kylepitcock.legacyconnector.mixin;

import com.google.common.collect.Sets;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.InteractWithDoor;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import org.kylepitcock.legacyconnector.mixinplugin.LegacyMixinPlugin;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.LegacyDoorBehavior1182;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.LegacyInteractWithDoor1182;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Up to 1.19.2 {@code InteractWithDoor} was a behavior object: {@code start(level, entity, time)} opened the wooden doors on the mob's path, remembered
 * them ({@code rememberDoorToClose}) and closed the ones it had passed ({@code closeDoorsThatIHaveOpenedOrPassedThrough(level, entity, previous,
 * next)}). 1.19.3 rebuilt it as lambdas. Mods hooked those methods, capturing their locals (Dramatic Doors opens its tall doors there). The three are
 * put back here with 1.18.2's bodies and locals (mixin-targets.tsv E rows), and when a legacy mixin applied to the class
 * ({@link LegacyMixinPlugin#LEGACY_INTERACT_WITH_DOOR}) {@code create()} gives out the 1.18.2 behavior ({@link LegacyInteractWithDoor1182}) that runs
 * them. Without one 1.21.1's behavior runs as it is. Applied before mods' mixins (priority).
 */
@Mixin(value = InteractWithDoor.class, priority = 100)
public abstract class InteractWithDoorLegacy1182Mixin implements LegacyDoorBehavior1182 {
    @Nullable
    private Node lastCheckedNode;
    private int remainingCooldown;

    @Shadow
    private static boolean isDoorTooFarAway(ServerLevel level, LivingEntity entity, GlobalPos pos) {
        throw new AssertionError();
    }

    @Shadow
    private static boolean areOtherMobsComingThroughDoor(LivingEntity entity, BlockPos pos, Optional<List<LivingEntity>> nearby) {
        throw new AssertionError();
    }

    @Inject(method = "create", at = @At("RETURN"), cancellable = true)
    private static void lc$legacyBehavior(CallbackInfoReturnable<BehaviorControl<LivingEntity>> cir) {
        if (Boolean.getBoolean(LegacyMixinPlugin.LEGACY_INTERACT_WITH_DOOR))
            cir.setReturnValue(new LegacyInteractWithDoor1182((LegacyDoorBehavior1182) (Object) new InteractWithDoor()));
    }

    /** 1.18.2 {@code checkExtraStartConditions}: once per new path node, else after a 20-tick cooldown. */
    @Override
    public boolean legacyconnector$canStart(ServerLevel level, LivingEntity entity) {
        Path path = entity.getBrain().getMemory(MemoryModuleType.PATH).get();
        if (!path.notStarted() && !path.isDone()) {
            if (!Objects.equals(this.lastCheckedNode, path.getNextNode())) {
                this.remainingCooldown = 20;
                return true;
            }
            if (this.remainingCooldown > 0) --this.remainingCooldown;
            return this.remainingCooldown == 0;
        }
        return false;
    }

    @Override
    public void legacyconnector$start(ServerLevel level, LivingEntity entity, long time) {
        start(level, entity, time);
    }

    /** 1.18.2 {@code start}: opens the wooden doors of the previous and the next path node, then closes the ones passed. Locals as 1.18.2's. */
    protected void start(ServerLevel level, LivingEntity entity, long time) {
        Path path = entity.getBrain().getMemory(MemoryModuleType.PATH).get();
        this.lastCheckedNode = path.getNextNode();
        Node node = path.getPreviousNode();
        Node node1 = path.getNextNode();
        BlockPos blockpos = node.asBlockPos();
        BlockState blockstate = level.getBlockState(blockpos);
        if (blockstate.is(BlockTags.WOODEN_DOORS, s -> s.getBlock() instanceof DoorBlock)) {
            DoorBlock doorblock = (DoorBlock) blockstate.getBlock();
            if (!doorblock.isOpen(blockstate)) {
                doorblock.setOpen(entity, level, blockstate, blockpos, true);
            }
            this.rememberDoorToClose(level, entity, blockpos);
        }
        BlockPos blockpos1 = node1.asBlockPos();
        BlockState blockstate1 = level.getBlockState(blockpos1);
        if (blockstate1.is(BlockTags.WOODEN_DOORS, s -> s.getBlock() instanceof DoorBlock)) {
            DoorBlock doorblock1 = (DoorBlock) blockstate1.getBlock();
            if (!doorblock1.isOpen(blockstate1)) {
                doorblock1.setOpen(entity, level, blockstate1, blockpos1, true);
                this.rememberDoorToClose(level, entity, blockpos1);
            }
        }
        closeDoorsThatIHaveOpenedOrPassedThrough(level, entity, node, node1);
    }

    /** 1.18.2 {@code rememberDoorToClose}: adds the door to the mob's doors-to-close memory. */
    private void rememberDoorToClose(ServerLevel level, LivingEntity entity, BlockPos pos) {
        Brain<?> brain = entity.getBrain();
        GlobalPos globalpos = GlobalPos.of(level.dimension(), pos);
        if (brain.getMemory(MemoryModuleType.DOORS_TO_CLOSE).isPresent()) {
            brain.getMemory(MemoryModuleType.DOORS_TO_CLOSE).get().add(globalpos);
        } else {
            brain.setMemory(MemoryModuleType.DOORS_TO_CLOSE, Sets.newHashSet(globalpos));
        }
    }

    /**
     * 1.18.2 {@code closeDoorsThatIHaveOpenedOrPassedThrough(level, entity, previous, next)}: closes remembered doors the mob left. Locals as 1.18.2's.
     * Public in 1.18.2; private here (Mixin adds no other static): mods' calls reach it through LegacyInteractWithDoor1182 (mc-calls row).
     */
    private static void closeDoorsThatIHaveOpenedOrPassedThrough(ServerLevel level, LivingEntity entity, @Nullable Node previous, @Nullable Node next) {
        Brain<?> brain = entity.getBrain();
        if (brain.hasMemoryValue(MemoryModuleType.DOORS_TO_CLOSE)) {
            Iterator<GlobalPos> iterator = brain.getMemory(MemoryModuleType.DOORS_TO_CLOSE).get().iterator();
            while (iterator.hasNext()) {
                GlobalPos globalpos = iterator.next();
                BlockPos blockpos = globalpos.pos();
                if ((previous == null || !previous.asBlockPos().equals(blockpos)) && (next == null || !next.asBlockPos().equals(blockpos))) {
                    if (isDoorTooFarAway(level, entity, globalpos)) {
                        iterator.remove();
                    } else {
                        BlockState blockstate = level.getBlockState(blockpos);
                        if (!blockstate.is(BlockTags.WOODEN_DOORS, s -> s.getBlock() instanceof DoorBlock)) {
                            iterator.remove();
                        } else {
                            DoorBlock doorblock = (DoorBlock) blockstate.getBlock();
                            if (!doorblock.isOpen(blockstate)) {
                                iterator.remove();
                            } else if (areOtherMobsComingThroughDoor(entity, blockpos, brain.getMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES))) {
                                iterator.remove();
                            } else {
                                doorblock.setOpen(entity, level, blockstate, blockpos, false);
                                iterator.remove();
                            }
                        }
                    }
                }
            }
        }
    }
}
