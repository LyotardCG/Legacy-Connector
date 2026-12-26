package legacyconnector.v1_12_2.net.minecraftforge.fml.common.event;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/**
 * Numbers changed: a world was opened or left, or a server joined. Mods that keep numbers renew them here. Posted after every such change; {@link #isFrozen}
 * when the numbers of the start are back, then without any registry, as in 1.12.2.
 */
public class FMLModIdMappingEvent extends FMLEvent {
    /** 1.8.9 to 1.11.2 knew these two only. */
    public enum RemapTarget {
        BLOCK, ITEM
    }

    public class ModRemapping {
        public final ResourceLocation registry;
        public final ResourceLocation key;
        public final int oldId;
        public final int newId;
        /** 1.8.9 to 1.11.2: the name again, and which of the two it is. */
        public final ResourceLocation resourceLocation;
        public final String tag;
        public final RemapTarget remapTarget;

        private ModRemapping(ResourceLocation registry, ResourceLocation key, int oldId, int newId) {
            this.registry = registry;
            this.key = key;
            this.oldId = oldId;
            this.newId = newId;
            this.resourceLocation = key;
            this.tag = key.toString();
            this.remapTarget = registry.getResourcePath().equals("blocks") ? RemapTarget.BLOCK : registry.getResourcePath().equals("items") ? RemapTarget.ITEM : null;
        }
    }

    private final Map<ResourceLocation, ImmutableList<ModRemapping>> remaps = new HashMap<>();
    private final ImmutableSet<ResourceLocation> keys;
    public final boolean isFrozen;
    /** 1.8.9 to 1.11.2: blocks and items together. */
    public final ImmutableList<ModRemapping> remappedIds;

    public FMLModIdMappingEvent(Map<ResourceLocation, Map<ResourceLocation, Integer[]>> remaps, boolean isFrozen) {
        this.isFrozen = isFrozen;
        remaps.forEach((registry, moved) -> {
            List<ModRemapping> list = new ArrayList<>();
            moved.forEach((key, ids) -> list.add(new ModRemapping(registry, key, ids[0], ids[1])));
            list.sort(java.util.Comparator.comparingInt(r -> r.newId));
            this.remaps.put(registry, ImmutableList.copyOf(list));
        });
        this.keys = ImmutableSet.copyOf(this.remaps.keySet());
        List<ModRemapping> old = new ArrayList<>();
        this.remaps.values().forEach(l -> l.forEach(r -> {
            if (r.remapTarget != null) old.add(r);
        }));
        old.sort(java.util.Comparator.comparingInt(r -> r.newId));
        this.remappedIds = ImmutableList.copyOf(old);
    }

    public ImmutableSet<ResourceLocation> getRegistries() {
        return keys;
    }

    public ImmutableList<ModRemapping> getRemaps(ResourceLocation registry) {
        return remaps.get(registry);
    }
}
