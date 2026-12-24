package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.scores.ScoreAccess;

/**
 * Stand-in for 1.20.1's {@code net.minecraft.world.scores.Score} (a class holding one player's value for one objective). 1.21.1 hands out a
 * {@link ScoreAccess} instead; this wraps it and keeps the old method names ({@code mc-classes.tsv} renames {@code Score} to this class).
 */
public final class LegacyScore {
    private final ScoreAccess access;
    private final String owner;

    public LegacyScore(ScoreAccess access, String owner) {
        this.access = access;
        this.owner = owner;
    }

    /** 1.16 to 1.20's {@code new Score(scoreboard, objective, owner)}: the owner's score for the objective (created when missing, as 1.21.1 does). */
    public LegacyScore(net.minecraft.world.scores.Scoreboard scoreboard, net.minecraft.world.scores.Objective objective, String owner) {
        this(scoreboard.getOrCreatePlayerScore(net.minecraft.world.scores.ScoreHolder.forNameOnly(owner), objective), owner);
    }

    /** {@code Score.isLocked()}: a trigger objective's score is locked until the player is allowed to trigger it again. */
    public boolean isLocked() {
        return access.locked();
    }

    /** {@code Score.setLocked(boolean)}. */
    public void setLocked(boolean locked) {
        if (locked) access.lock();
        else access.unlock();
    }

    public int getScore() {
        return access.get();
    }

    public void setScore(int value) {
        access.set(value);
    }

    public void add(int amount) {
        access.add(amount);
    }

    public void increment() {
        access.increment();
    }

    public void reset() {
        access.reset();
    }

    public String getOwner() {
        return owner;
    }
}
