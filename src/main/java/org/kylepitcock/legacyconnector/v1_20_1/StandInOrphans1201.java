package org.kylepitcock.legacyconnector.v1_20_1;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * A block or item whose supplier fails gets a plain stand-in under its id ({@code ForgeApi1201.standIn}). The object the supplier was building had
 * already asked its registry for an intrusive holder (vanilla does that in the Block/Item constructor) before it failed, and at freeze vanilla stops the
 * game over that holder: "Some intrusive holders were not registered". The objects created while a supplier runs are noted; when the supplier fails
 * they are orphans, and the freeze leaves those out if they are still unregistered (MappedRegistryUnregisteredReportMixin). An object that did register
 * (an entry another supplier resolved on the way) is no longer pending and is not touched.
 */
public final class StandInOrphans1201 {
    private static final ThreadLocal<List<Object>> BUILDING = new ThreadLocal<>();
    private static final Set<Object> ORPHANS = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    private StandInOrphans1201() {}

    /** Starts noting; returns the list of an enclosing supplier, to be handed to {@link #end}. */
    public static List<Object> begin() {
        List<Object> outer = BUILDING.get();
        BUILDING.set(new ArrayList<>());
        return outer;
    }

    /** Stops noting; the objects built since {@link #begin} become orphans when the supplier failed, and also count for an enclosing supplier. */
    public static void end(List<Object> outer, boolean failed) {
        List<Object> built = BUILDING.get();
        BUILDING.set(outer);
        if (built == null) return;
        if (failed) ORPHANS.addAll(built);
        if (outer != null) outer.addAll(built);
    }

    /** The mod that was loading when each object was built (weak: only objects nobody registered stay in the registry's pending map). */
    private static final java.util.Map<Object, String> OWNER = Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** Called when a registry makes an intrusive holder for {@code value}. */
    public static void noteHolder(Object value) {
        List<Object> built = BUILDING.get();
        if (built != null) built.add(value);
        String mod = activeMod();
        if (mod != null) noteOwner(value, mod);
        String site = site();
        if (site != null) SITE.put(value, site);
    }

    /** The first mod frame that built each object (weak, like {@link #OWNER}): the freeze report names it for objects nobody registered. */
    private static final java.util.Map<Object, String> SITE = Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final StackWalker WALKER = StackWalker.getInstance();

    private static String site() {
        return WALKER.walk(frames -> frames.limit(32).map(f -> f.getClassName() + "." + f.getMethodName())
                .filter(n -> !n.startsWith("net.minecraft.") && !n.startsWith("net.neoforged.") && !n.startsWith("java.") && !n.startsWith("jdk.")
                        && !n.startsWith("com.mojang.") && !n.startsWith("org.kylepitcock.legacyconnector.") && !n.startsWith("legacyconnector."))
                .findFirst().orElse(null));
    }

    /** Who built {@code value}: the loading mod and the first mod frame, for the freeze report ({@code "?"} when unknown). */
    public static String describe(Object value) {
        String mod = OWNER.get(value), site = SITE.get(value);
        return (mod == null ? "?" : mod) + " at " + (site == null ? "?" : site);
    }

    static void noteOwner(Object value, String mod) {
        OWNER.put(value, mod);
    }

    private static String activeMod() {
        try {
            String ns = net.minecraftforge.fml.ModLoadingContext.get().getActiveNamespace();
            return ns == null || ns.equals("minecraft") ? null : ns;
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    public static boolean orphan(Object value) {
        return ORPHANS.contains(value);
    }

    /**
     * Whether {@code value} was built while a mod loaded that has since failed and been contained (LoadGuard1201): such a mod's later events do not
     * run, so what it built for them (an entity type made at the item event for its spawn eggs) is never registered.
     */
    public static boolean ofFailedMod(Object value, java.util.Set<String> failedMods) {
        String mod = OWNER.get(value);
        return mod != null && failedMods.contains(mod);
    }
}
