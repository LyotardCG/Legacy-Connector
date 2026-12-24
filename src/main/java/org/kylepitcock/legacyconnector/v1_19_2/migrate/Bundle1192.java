package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.lang.reflect.Method;
import java.util.Optional;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 1.19.2 listed the bundle in the tools tab only when {@code Items.ifPart2(tab)} answered present, which a mod's injection can make it do (a mod that
 * enables the bundle). 1.21.1 lists it when the bundle feature flag is on; the item itself is usable either way. When the flag is off and the put-back
 * {@code ifPart2} ({@code ItemsIfPart2Legacy1192Mixin}) answers present, the tools tab gets the bundle after the lead, where 1.21.1 lists it.
 */
public final class Bundle1192 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector");
    private static Method ifPart2;
    private static boolean looked;

    private Bundle1192() {}

    /** The put-back {@code Items.ifPart2(value)} with mods' injections; false when it is absent, empty or fails. */
    public static boolean part2(Object value) {
        Method m = method();
        if (m == null) return false;
        try {
            return m.invoke(null, value) instanceof Optional<?> o && o.isPresent();
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOG.warn("1.19.2 Items.ifPart2 failed: {}", e.toString());
            return false;
        }
    }

    private static synchronized Method method() {
        if (looked) return ifPart2;
        looked = true;
        try {
            Method m = Items.class.getDeclaredMethod("ifPart2", Object.class);
            m.setAccessible(true);
            ifPart2 = m;
        } catch (ReflectiveOperationException | RuntimeException e) {
            ifPart2 = null;
        }
        return ifPart2;
    }

    /** Tools tab contents: the bundle when a 1.19.2 mod's injection opens {@code ifPart2} and the flag would leave it out. */
    public static void onTabContents(BuildCreativeModeTabContentsEvent event) {
        if (!CreativeModeTabs.TOOLS_AND_UTILITIES.equals(event.getTabKey()) || event.getFlags().contains(FeatureFlags.BUNDLE)) return;
        if (!part2(event.getTab())) return; // 1.19.2 passed the tab itself
        event.insertAfter(new ItemStack(Items.LEAD), new ItemStack(Items.BUNDLE), net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
    }
}
