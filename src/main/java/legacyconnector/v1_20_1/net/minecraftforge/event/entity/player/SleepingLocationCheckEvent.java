package legacyconnector.v1_20_1.net.minecraftforge.event.entity.player;

import legacyconnector.v1_20_1.net.minecraftforge.eventbus.api.Event$Result;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/**
 * Forge 1.20.1's "is the entity's sleeping position still valid" event (mods let players sleep on hammocks and sleeping bags). Posted from NeoForge's
 * {@code CanContinueSleepingEvent}; ALLOW keeps the entity asleep, DENY wakes it.
 */
public class SleepingLocationCheckEvent extends LivingEvent {
    private final BlockPos sleepingLocation;

    public SleepingLocationCheckEvent(LivingEntity sleeper, BlockPos sleepingLocation) {
        super(sleeper);
        this.sleepingLocation = sleepingLocation;
    }

    public BlockPos getSleepingLocation() {
        return sleepingLocation;
    }

    /** A translated handler's {@code setResult} is kept by the layer ({@code ForgeApi1201.eventSetResult}), so the answer is there. */
    public Event$Result getResult() {
        return legacyconnector.v1_20_1.ForgeApi1201.eventGetResult(this);
    }

    public void setResult(Event$Result result) {
        legacyconnector.v1_20_1.ForgeApi1201.eventSetResult(this, result);
    }

    public boolean hasResult() {
        return true;
    }
}
