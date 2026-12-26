package org.kylebeep.legacyconnector.compat.backport;

import java.util.IdentityHashMap;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge;
import org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaEquivalents;

/**
 * The deepslate form a back-port mod has for another mod's ore ({@code DeepslateOreRegistry}: its own ones, the ones other mods add). The mod exchanged the
 * ores where its own deepslate went; that deepslate is off, the ground is the game's, so the form is taken where a legacy ore is placed over it, as the
 * game's ore features pick it.
 */
public final class BackportOres {
    private static final int ANY = Short.MAX_VALUE;
    /** What was built from the mod's list, for its size then: mods add to it until loading ends. */
    private record Forms(int size, Map<BlockState, BlockState> of) {}

    private static volatile Forms forms = new Forms(0, Map.of());
    private static volatile Map<?, ?> list = Map.of();

    private BackportOres() {}

    /** The deepslate form of {@code ore}, or null when the mod has none (or runs with its own deepslate). */
    public static BlockState deep(BlockState ore) {
        if (!BackportSwitches.any() || !BackportSwitches.replaced(BackportHosted.MOD, "deepslateGenerationMode")) return null;
        Map<?, ?> all = list();
        if (all.isEmpty()) return null;
        Forms f = forms;
        if (f.size != all.size()) forms = f = new Forms(all.size(), build(all));
        return f.of.get(ore);
    }

    /** The mod's own map object, asked for until it holds something. */
    private static Map<?, ?> list() {
        Map<?, ?> m = list;
        if (m.isEmpty()) list = m = BackportHosted.map("api.DeepslateOreRegistry", "getOreMap");
        return m;
    }

    /** For tests: the list to read. */
    static void use(Map<?, ?> other) {
        list = other;
        forms = new Forms(0, Map.of());
    }

    static Map<BlockState, BlockState> build(Map<?, ?> list) {
        Map<BlockState, BlockState> out = new IdentityHashMap<>();
        Map<BlockState, BlockState> any = new IdentityHashMap<>();
        for (Map.Entry<?, ?> e : list.entrySet()) {
            BackportHosted.Mapping from = BackportHosted.mapping(e.getKey());
            BackportHosted.Mapping to = BackportHosted.mapping(e.getValue());
            if (from == null || to == null || !registered(from.block()) || !registered(to.block())) continue;
            BlockState form = BlockBridge.toModern(to.block(), to.meta() == ANY ? 0 : to.meta());
            if (form.isAir()) continue;
            if (from.meta() == ANY) for (int m = 0; m < 16; m++) any.putIfAbsent(BlockBridge.toModern(from.block(), m), form);
            else out.put(BlockBridge.toModern(from.block(), from.meta()), form);
        }
        any.forEach(out::putIfAbsent);
        return out;
    }

    /** A block the pack left out of the game is in no world. */
    private static boolean registered(Block b) {
        return b.mcc$modern != null || b.mcc$vanilla != null || VanillaEquivalents.state(b, 0) != null;
    }
}
