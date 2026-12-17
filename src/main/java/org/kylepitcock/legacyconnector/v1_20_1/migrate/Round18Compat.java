package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRewards;

/**
 * 1.20.1 calls that reached 1.21.1 with no target (found by scanning translated jars against the 1.21.1 member index): an advancement's
 * rewards and their JSON form.
 */
public final class Round18Compat {
    private Round18Compat() {}

    /** {@code Advancement.getRewards()}: the old class is the holder now, its rewards are on the record. */
    public static AdvancementRewards rewards(AdvancementHolder holder) {
        return holder.value().rewards();
    }

    /** {@code AdvancementRewards.serializeToJson()}: the rewards' codec writes the same JSON. */
    public static JsonElement rewardsToJson(AdvancementRewards rewards) {
        return AdvancementRewards.CODEC.encodeStart(JsonOps.INSTANCE, rewards).getOrThrow();
    }
}
