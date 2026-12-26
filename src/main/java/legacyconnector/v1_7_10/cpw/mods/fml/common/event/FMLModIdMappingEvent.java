package legacyconnector.v1_7_10.cpw.mods.fml.common.event;

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Numbers of blocks and items changed: a world was opened or left, or a server joined. Mods that keep numbers renew them here. Posted after every such
 * change, with an empty list when the numbers of the start are back, as in 1.7.10.
 */
public class FMLModIdMappingEvent extends FMLEvent {
    public enum RemapTarget {
        BLOCK, ITEM
    }

    public class ModRemapping {
        public final int oldId;
        public final int newId;
        public final String tag;
        public final RemapTarget remapTarget;

        public ModRemapping(int oldId, int newId, String tag) {
            this.oldId = oldId;
            this.newId = newId;
            this.tag = tag.substring(1);
            this.remapTarget = tag.charAt(0) == '\u0001' ? RemapTarget.BLOCK : RemapTarget.ITEM;
        }
    }

    public final ImmutableList<ModRemapping> remappedIds;

    /** @param mappings the name, behind a character 1 for a block, to the old and the new number */
    public FMLModIdMappingEvent(Map<String, Integer[]> mappings) {
        List<ModRemapping> remappings = new ArrayList<>();
        mappings.forEach((tag, ids) -> remappings.add(new ModRemapping(ids[0], ids[1], tag)));
        remappings.sort(java.util.Comparator.comparingInt(r -> r.newId));
        remappedIds = ImmutableList.copyOf(remappings);
    }
}
