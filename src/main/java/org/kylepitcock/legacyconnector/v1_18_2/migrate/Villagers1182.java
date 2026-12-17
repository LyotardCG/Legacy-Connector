package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import com.google.common.collect.ImmutableSet;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;

/**
 * Minecraft 1.18.2's point of interest types and villager professions (forward stage B): {@code PoiType.BUTCHER} and the others were the
 * types themselves (1.19: keys in {@code PoiTypes}), a type had a name, and a profession named its one job site type (1.19: predicates over
 * holders).
 */
public final class Villagers1182 {
    private Villagers1182() {}

    /** {@code PoiType.X} read as 1.19's {@code PoiTypes.X} key: the registered vanilla type. */
    public static PoiType poiType(ResourceKey<PoiType> key) {
        return BuiltInRegistries.POINT_OF_INTEREST_TYPE.getOrThrow(key);
    }

    /** {@code PoiType.getBlockStates(block)} (private static in 1.18.2, on {@code PoiTypes} from 1.19): every state of the block. */
    public static Set<net.minecraft.world.level.block.state.BlockState> blockStates(net.minecraft.world.level.block.Block block) {
        return com.google.common.collect.ImmutableSet.copyOf(block.getStateDefinition().getPossibleStates());
    }

    /** {@code new PoiType(name, states, maxTickets, validRange)}: the name comes from the registry entry since 1.19. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static PoiType newPoiType(String name, Set states, int maxTickets, int validRange) {
        return new PoiType(states, maxTickets, validRange);
    }

    /**
     * {@code new VillagerProfession(name, jobSite, requestedItems, secondaryPoi, workSound)}: the job site type is matched by the holder's value
     * (the type object the mod registered, or a vanilla one); a profession without a job site ({@code PoiType.UNEMPLOYED}, null here) takes none.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static VillagerProfession newProfession(String name, PoiType jobSite, ImmutableSet requestedItems, ImmutableSet secondaryPoi, SoundEvent workSound) {
        java.util.function.Predicate<Holder<PoiType>> site = jobSite(jobSite);
        return new VillagerProfession(name, site, site, requestedItems, secondaryPoi, workSound);
    }

    /** A 1.18.2 profession's one job site type as 1.19's predicate over holders (a mod subclass's super call takes it too); none for null. */
    public static java.util.function.Predicate<Holder<PoiType>> jobSite(PoiType jobSite) {
        return jobSite == null ? holder -> false : holder -> holder.value() == jobSite;
    }
}
