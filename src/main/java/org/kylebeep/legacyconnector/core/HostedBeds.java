package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;

/**
 * Beds of 1.7.10 and 1.12.2 mods. Their blocks answer NeoForge's {@code isBed}, but have no modern {@code FACING} property (the direction is in the
 * metadata), and the game does three things only for a block that has one: the rules of lying down (night, distance, monsters), the respawn point and
 * the place beside the bed a sleeper gets up to, where it would even fail on the missing property.
 */
public final class HostedBeds {
    /** A block that stands for a legacy one. */
    public interface Host {}

    private static boolean installed;

    /** A version's say in the time of sleeping: true (now), false (not now), or null (by night, as always). */
    @FunctionalInterface
    public interface Time {
        Boolean allows(ServerPlayer player, BlockPos pos, BlockState bed);
    }

    /** 1.12.2's {@code SleepingTimeCheckEvent}; 1.7.10 had none. */
    private static volatile Time time = (player, pos, bed) -> null;

    /** Whether a hosted mob keeps the player awake. The game asks its own Monster class, which no hosted mob has. */
    private static final java.util.List<java.util.function.BiPredicate<net.minecraft.world.entity.Entity, Player>> KEEP_AWAKE = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** The setSpawn argument of a legacy wakeUpPlayer that is running on this thread; none while the game itself wakes somebody. */
    private static final ThreadLocal<Boolean> SETS_SPAWN = new ThreadLocal<>();

    private HostedBeds() {}

    public static synchronized void install(IEventBus game) {
        if (installed) return;
        installed = true;
        game.addListener(EventPriority.HIGHEST, HostedBeds::liesDown);
        game.addListener(HostedBeds::wakesUp);
    }

    public static void askTime(Time asked) {
        time = asked;
    }

    /** A version's hostile mobs, which let nobody near them sleep. */
    public static void askMobs(java.util.function.BiPredicate<net.minecraft.world.entity.Entity, Player> keepsAwake) {
        KEEP_AWAKE.add(keepsAwake);
    }

    static boolean hostedKeepsAwake(net.minecraft.world.entity.Entity mob, Player player) {
        for (var version : KEEP_AWAKE) {
            if (version.test(mob, player)) return true;
        }
        return false;
    }

    /** Runs a legacy {@code wakeUpPlayer(immediately, updateWorld, setSpawn)}: whether the bed becomes the spawn point is the caller's choice. */
    public static void waking(boolean setSpawn, Runnable wake) {
        Boolean outer = SETS_SPAWN.get();
        SETS_SPAWN.set(setSpawn);
        try {
            wake.run();
        } finally {
            if (outer == null) SETS_SPAWN.remove();
            else SETS_SPAWN.set(outer);
        }
    }

    /** Whether waking up makes the bed the spawn point; the game's own calls did that when they did not wake at once. */
    public static boolean setsSpawn(boolean immediately) {
        Boolean asked = SETS_SPAWN.get();
        return asked != null ? asked : !immediately;
    }

    static boolean isTime(ServerPlayer player, BlockPos pos, BlockState bed, boolean day) {
        Boolean own = time.allows(player, pos, bed);
        return own != null ? own : !day;
    }

    /** Whether the state is a mod's bed whose direction the game cannot read. */
    public static boolean isBed(Level level, BlockPos pos, BlockState state, LivingEntity sleeper) {
        return state.getBlock() instanceof Host && !state.hasProperty(HorizontalDirectionalBlock.FACING) && state.isBed(level, pos, sleeper);
    }

    /**
     * Before the mods' own handlers, which may answer otherwise. Forge 1.20.1 asks before the game's own rules: for a bed of the game only the old mods'
     * monsters are looked for here, and only when its time and place let the player lie down; the mods' say in the time is Forge's SleepingTimeCheckEvent.
     */
    private static void liesDown(PlayerSleepInBedEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer player) || e.getOptionalPos().isEmpty() || e.getResultStatus() != null) return;
        Level level = player.level();
        BlockPos pos = e.getPos();
        BlockState state = level.getBlockState(pos);
        if (isBed(level, pos, state, player)) e.setResult(problem(player, pos, state));
        else if (level.dimensionType().natural() && !player.isCreative() && isTime(player, pos, state, level.isDay()) && hostedNear(player, pos)) {
            e.setResult(Player.BedSleepingProblem.NOT_SAFE); // the game counts its own monsters only
        }
    }

    /**
     * The old game's rules of lying down, in its order. Monsters count for a creative player too, as they did (the modern game excuses creative players
     * from them). A mod's PlayerSleepInBedEvent handler, which the old game asked before these rules, is asked after them and has the last word.
     */
    static Player.BedSleepingProblem problem(ServerPlayer player, BlockPos pos, BlockState state) {
        Level level = player.level();
        if (player.isSleeping() || !player.isAlive()) return Player.BedSleepingProblem.OTHER_PROBLEM;
        if (!level.dimensionType().natural()) return Player.BedSleepingProblem.NOT_POSSIBLE_HERE;
        if (!isTime(player, pos, state, level.isDay())) return Player.BedSleepingProblem.NOT_POSSIBLE_NOW;
        var foot = pos.relative(state.getBedDirection(level, pos).getOpposite());
        if (!reaches(player.position(), pos) && !reaches(player.position(), foot)) return Player.BedSleepingProblem.TOO_FAR_AWAY;
        return monstersNear(player, around(Vec3.atLowerCornerOf(pos)), true) || hostedNear(player, pos) ? Player.BedSleepingProblem.NOT_SAFE : null;
    }

    static AABB around(Vec3 bed) {
        return new AABB(bed.x - 8, bed.y - 5, bed.z - 8, bed.x + 8, bed.y + 5, bed.z + 8);
    }

    /** Old mods' hostile mobs, from the bed's corner, as both old games measured it. */
    private static boolean hostedNear(ServerPlayer player, BlockPos pos) {
        return monstersNear(player, around(Vec3.atLowerCornerOf(pos)), false);
    }

    /** Monsters of the game's own class ({@code game}) or else those of old mods. */
    private static boolean monstersNear(ServerPlayer player, AABB around, boolean game) {
        return !player.level().getEntitiesOfClass(LivingEntity.class, around, m -> keepsAwake(m, player, game)).isEmpty();
    }

    static boolean keepsAwake(LivingEntity mob, Player player, boolean game) {
        return mob instanceof Monster monster ? game && monster.isPreventingPlayerRest(player) : !game && hostedKeepsAwake(mob, player);
    }

    static boolean reaches(Vec3 player, BlockPos bed) {
        Vec3 at = Vec3.atBottomCenterOf(bed);
        return Math.abs(player.x - at.x) <= 3 && Math.abs(player.y - at.y) <= 2 && Math.abs(player.z - at.z) <= 3;
    }

    /** Getting up by oneself or in the morning made the bed the spawn point; being hurt or losing the bed did not. A mod that wakes somebody says so itself. */
    private static void wakesUp(PlayerWakeUpEvent e) {
        if (!setsSpawn(e.wakeImmediately()) || !(e.getEntity() instanceof ServerPlayer player)) return;
        var pos = player.getSleepingPos().orElse(null);
        if (pos == null || !player.level().hasChunkAt(pos) || !isBed(player.level(), pos, player.level().getBlockState(pos), player)) return;
        player.setRespawnPosition(player.level().dimension(), pos, player.getYRot(), false, true);
    }

    /** Before the game's {@code stopSleeping}: frees the mod's bed and puts the sleeper beside it, which the game can only do by the property. */
    public static void leave(LivingEntity sleeper) {
        var pos = sleeper.getSleepingPos().orElse(null);
        Level level = sleeper.level();
        if (pos == null || !level.hasChunkAt(pos)) return;
        BlockState state = level.getBlockState(pos);
        if (!isBed(level, pos, state, sleeper)) return;
        state.setBedOccupied(level, pos, sleeper, false);
        var spot = state.getRespawnPosition(sleeper.getType(), level, pos, sleeper.getYRot(), sleeper);
        Vec3 beside = spot.isPresent() ? spot.get() : Vec3.atBottomCenterOf(pos.above()).add(0, 0.1, 0);
        Vec3 towards = Vec3.atBottomCenterOf(pos).subtract(beside).normalize();
        sleeper.setPos(beside.x, beside.y, beside.z);
        sleeper.setYRot((float) Mth.wrapDegrees(Mth.atan2(towards.z, towards.x) * 180 / Math.PI - 90));
        sleeper.setXRot(0);
        sleeper.clearSleepingPos();
    }
}
