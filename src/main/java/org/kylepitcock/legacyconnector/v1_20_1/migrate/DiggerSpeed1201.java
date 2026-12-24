package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.component.Tool;
import org.kylepitcock.legacyconnector.mixin.RegistrationEventsAccess;

/**
 * 1.20.1's {@code DiggerItem.speed} field: the mining speed on the blocks the tool is for ({@code getDestroySpeed} answered it for those blocks).
 * 1.21.1 keeps it in the item's default {@code Tool} component, as the speed of the rule for those blocks ({@code Tier.createToolProperties}).
 * <p>
 * The same for 1.19.2 (forward/1.19.2 rows). A read answers that rule's speed. A write (a scripting mod's item modification, posted at load complete) gives the item a new default Tool
 * component with the written speed in the rules that carried the old one, through NeoForge's own {@code Item.modifyDefaultComponentsFrom}; its
 * window ({@code ModifyDefaultComponentsEvent}) has closed by then, so it is opened for that call only. Stacks made before the write keep the old
 * defaults (in 1.20.1 every stack read the field); at load complete that is the few stacks mods keep in static fields.
 */
public final class DiggerSpeed1201 {
    private DiggerSpeed1201() {}

    /** The field row's read helper. */
    public static float speed(DiggerItem item) {
        Tool tool = item.components().get(DataComponents.TOOL);
        if (tool != null) {
            for (Tool.Rule rule : tool.rules()) {
                if (rule.speed().isPresent()) return rule.speed().get();
            }
        }
        return item.getTier().getSpeed();
    }

    /** The field row's write helper. */
    public static synchronized void setSpeed(DiggerItem item, float speed) {
        Tool tool = item.components().get(DataComponents.TOOL);
        if (tool == null) return;
        float old = speed(item);
        List<Tool.Rule> rules = new ArrayList<>(tool.rules().size());
        boolean changed = false;
        for (Tool.Rule rule : tool.rules()) {
            if (rule.speed().isPresent() && rule.speed().get() == old) {
                rules.add(new Tool.Rule(rule.blocks(), Optional.of(speed), rule.correctForDrops()));
                changed = true;
            } else {
                rules.add(rule);
            }
        }
        if (!changed) return;
        DataComponentPatch patch = DataComponentPatch.builder()
                .set(DataComponents.TOOL, new Tool(List.copyOf(rules), tool.defaultMiningSpeed(), tool.damagePerBlock())).build();
        RegistrationEventsAccess.legacyconnector$setCanModifyComponents(true);
        try {
            item.modifyDefaultComponentsFrom(patch);
        } finally {
            RegistrationEventsAccess.legacyconnector$setCanModifyComponents(false);
        }
    }
}
