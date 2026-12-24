package org.kylepitcock.legacyconnector.mixinplugin;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Which methods the layer put back for legacy mixins are hooked by a mixin of a translated jar. Some put-backs differ from 1.21.1's behaviour (the
 * 1.20.1 body of {@code Sheep.onSheared}): they take the 1.20.1 path only when a legacy mixin targets them, so a pack without one keeps 1.21.1's
 * behaviour and native mods' hooks. {@link LegacyMixinPlugin} records the selectors while Mixin prepares a watched class (before the class exists),
 * so the answer is final by the time the put-back first runs.
 */
public final class LegacyHookTargets {
    /** The classes whose put-backs ask {@link #hooked}: only their mixins are read. */
    static final Set<String> WATCHED = Set.of(
            "net/minecraft/world/entity/animal/Sheep",
            "net/minecraft/server/level/ChunkMap",
            "net/minecraft/world/item/DiggerItem",
            "net/minecraft/world/item/WritableBookItem",
            "net/minecraft/world/item/WrittenBookItem",
            "net/minecraft/world/entity/decoration/HangingEntity",
            "net/minecraft/client/multiplayer/ClientPacketListener",
            "mezz/jei/neoforge/platform/FluidHelper",
            "net/neoforged/neoforge/client/ClientHooks",
            // the stand-in of PotionUtils: its put-back addPotionTooltip takes the potion items' tooltips only when hooked (PotionTooltipLegacy1201Mixin)
            "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyPotionUtils",
            // zip packs: 1.21.1 reads through the put-back 1.19.2 reads only when hooked (FilePackResourcesLegacy1201Mixin, LegacyPackReads1201)
            "net/minecraft/server/packs/FilePackResources");

    /**
     * Put-back mixins of the layer applied only when a translated mixin hooks the method they put back: mixin class name -> {owner, name, desc}.
     * Their target is another mod's class (JEI), which a pack without such a hook must get untouched; the put-backs on Minecraft classes stay
     * applied and choose their path at run time ({@link #hooked}).
     */
    static final java.util.Map<String, String[]> ONLY_WHEN_HOOKED = java.util.Map.of(
            "org.kylepitcock.legacyconnector.mixin.JeiFluidHelperTooltipLegacy1201Mixin",
            new String[] {"mezz/jei/neoforge/platform/FluidHelper", "getTooltip",
                    "(Lmezz/jei/api/gui/builder/ITooltipBuilder;Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/minecraft/world/item/TooltipFlag;)V"});

    /** False for a put-back mixin of {@link #ONLY_WHEN_HOOKED} whose method no translated mixin hooks (call after the class's hooks are recorded). */
    static boolean keep(String mixinClassName) {
        String[] t = ONLY_WHEN_HOOKED.get(mixinClassName);
        return t == null || hooked(t[0], t[1], t[2]);
    }

    /** {@code owner.selector} of every injector or overwrite of a translated mixin on a watched class (selector without its owner part). */
    private static final Set<String> HOOKS = ConcurrentHashMap.newKeySet();

    private LegacyHookTargets() {}

    static boolean watched(String target) {
        return WATCHED.contains(target);
    }

    /** Records what the translated mixin {@code mixin} hooks on {@code target}. */
    static void record(String target, ClassNode mixin) {
        if (mixin == null || mixin.methods == null) return;
        for (MethodNode m : mixin.methods) {
            for (List<AnnotationNode> list : List.of(m.visibleAnnotations == null ? List.<AnnotationNode>of() : m.visibleAnnotations,
                    m.invisibleAnnotations == null ? List.<AnnotationNode>of() : m.invisibleAnnotations)) {
                for (AnnotationNode a : list) {
                    if (a.desc.equals("Lorg/spongepowered/asm/mixin/Overwrite;")) HOOKS.add(target + "." + m.name + m.desc);
                    Object methods = value(a, "method");
                    if (methods instanceof List<?> l) for (Object s : l) if (s instanceof String sel) HOOKS.add(target + "." + bare(sel));
                }
            }
        }
    }

    /**
     * True when a translated mixin hooks {@code owner.name} with that descriptor, by its exact selector, its bare name or a wildcard of the name
     * ({@code owner} and {@code desc} internal / descriptor form).
     */
    public static boolean hooked(String owner, String name, String desc) {
        String k = owner + "." + name;
        return HOOKS.contains(k + desc) || HOOKS.contains(k) || HOOKS.contains(k + "*");
    }

    private static String bare(String selector) {
        String s = selector.trim();
        if (s.startsWith("L")) {
            int semi = s.indexOf(';');
            if (semi > 0) s = s.substring(semi + 1);
        }
        return s;
    }

    private static Object value(AnnotationNode a, String key) {
        if (a.values == null) return null;
        for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }
}
