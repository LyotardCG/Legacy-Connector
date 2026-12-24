package legacyconnector.v1_12_2.net.minecraft.stats;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;

/**
 * 1.12.2's statistics of a player. A view of a modern stats counter ({@link #mcc$of}, the client player's) reads and writes the modern
 * values of the statistics that became modern ones; other statistics (mods' own) are counted here.
 */
public class StatisticsManager {
    private final Map<StatBase, Integer> mcc$values = new ConcurrentHashMap<>();
    private final net.minecraft.stats.StatsCounter mcc$modern;
    /** The player whose statistics these are, when known (1.11.2's achievement checks read the player's record). */
    private net.minecraft.world.entity.player.Player mcc$owner;

    public StatisticsManager() {
        this(null);
    }

    protected StatisticsManager(net.minecraft.stats.StatsCounter modern) {
        this.mcc$modern = modern;
    }

    public static StatisticsManager mcc$of(net.minecraft.stats.StatsCounter modern) {
        return modern == null ? null : new StatisticsManager(modern);
    }

    /** Ties the view to its player (for the 1.11.2 achievement methods). */
    public StatisticsManager mcc$owner(net.minecraft.world.entity.player.Player owner) {
        this.mcc$owner = owner;
        return this;
    }

    /** 1.11.2: whether the player earned the achievement (unknown on a client: false). */
    public boolean hasAchievementUnlocked(Achievement achievement) {
        return org.kylepitcock.legacyconnector.v1_11_2.bridge.Achievements1112.unlocked(mcc$owner, achievement);
    }

    /** 1.11.2: whether the achievement's parent is earned (an achievement without one always can be). */
    public boolean canUnlockAchievement(Achievement achievement) {
        return achievement != null && (achievement.parentAchievement == null || hasAchievementUnlocked(achievement.parentAchievement));
    }

    public void increaseStat(EntityPlayer player, StatBase stat, int amount) {
        if (stat == null) return;
        unlockAchievement(player, stat, readStat(stat) + amount);
    }

    public void unlockAchievement(EntityPlayer playerIn, StatBase statIn, int value) {
        if (statIn == null) return;
        if (statIn instanceof Achievement achievement) {
            // 1.11.2 recorded an achievement here; the player's record and advancement are the store now
            if (value > 0 && playerIn != null) playerIn.addStat(achievement);
            return;
        }
        var modern = mcc$modern == null ? null : statIn.mcc$modern();
        if (modern != null) {
            mcc$modern.setValue(playerIn == null ? null : playerIn.mcc$player(), modern, value);
        } else {
            mcc$store(statIn, value);
        }
    }

    private static final String MCC_TAG = "legacyconnector_mod_stats";

    /**
     * A statistic a mod made has no modern counterpart. Every {@code getStatFile()} call returns a fresh view, so the count is kept on the
     * player (its persistent data, which NeoForge saves and copies over a death), not in the view: otherwise a mod's own statistics never
     * add up (IC2 Classic's advancements read them back through {@code readStat}).
     */
    /** The player's record of mod statistics, under "PlayerPersisted" (kept through death, as in 1.12). */
    private static net.minecraft.nbt.CompoundTag mcc$tag(net.minecraft.world.entity.player.Player player, boolean create) {
        var data = player.getPersistentData();
        if (!create && !data.contains("PlayerPersisted")) return new net.minecraft.nbt.CompoundTag();
        var persisted = data.getCompound("PlayerPersisted");
        var tag = persisted.getCompound(MCC_TAG);
        if (create) {
            persisted.put(MCC_TAG, tag);
            data.put("PlayerPersisted", persisted);
        }
        return tag;
    }

    /** Adds to a mod's own statistic of a player ({@code EntityPlayer.addStat}); false when the player cannot hold one. */
    public static boolean mcc$add(net.minecraft.world.entity.player.Player player, StatBase stat, int amount) {
        if (player == null || stat == null) return false;
        try {
            var tag = mcc$tag(player, true);
            tag.putInt(stat.statId, tag.getInt(stat.statId) + amount);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private void mcc$store(StatBase stat, int value) {
        if (mcc$owner != null) {
            try {
                mcc$tag(mcc$owner, true).putInt(stat.statId, value);
                return;
            } catch (RuntimeException e) {
                // fall through to the view's own map
            }
        }
        mcc$values.put(stat, value);
    }

    private int mcc$load(StatBase stat) {
        if (mcc$owner != null) {
            try {
                var tag = mcc$tag(mcc$owner, false);
                if (tag.contains(stat.statId)) return tag.getInt(stat.statId);
            } catch (RuntimeException e) {
                // fall through
            }
        }
        Integer v = mcc$values.get(stat);
        return v == null ? 0 : v;
    }

    /** 1.11.2: the progress value of a statistic (null when none was set), kept with the player ({@code StatProgress1112}). */
    @SuppressWarnings("unchecked")
    public <T extends legacyconnector.v1_12_2.net.minecraft.util.IJsonSerializable> T getProgress(StatBase stat) {
        return (T) org.kylepitcock.legacyconnector.v1_11_2.bridge.StatProgress1112.get(mcc$owner, stat);
    }

    /** 1.11.2: sets the progress value of a statistic; the mod may change the value in place afterwards, as in 1.11.2. */
    public <T extends legacyconnector.v1_12_2.net.minecraft.util.IJsonSerializable> T setProgress(StatBase stat, T progress) {
        org.kylepitcock.legacyconnector.v1_11_2.bridge.StatProgress1112.set(mcc$owner, stat, progress);
        return progress;
    }

    public int readStat(StatBase stat) {
        if (stat == null) return 0;
        var modern = mcc$modern == null ? null : stat.mcc$modern();
        if (modern != null) return mcc$modern.getValue(modern);
        return mcc$load(stat);
    }
}
