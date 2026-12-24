package org.kylepitcock.legacyconnector.core;

/**
 * NeoForge's dedicated server runs {@code Commands.validate()} in {@code Main}, before {@code ServerModLoader.load()} has constructed any mod and fired the
 * registry events, so an argument type that a mod registers through a {@code DeferredRegister<ArgumentTypeInfo>} (Forge 1.20.1's way) is unknown at that
 * point. Commands that a mod adds to {@code Commands} directly (a mixin on its constructor, which Forge 1.20.1 let run after mod loading) then fail the whole
 * server start with "Unregistered argument types". During that one check, argument types of classes of translated Forge 1.20.1 mods count as registered;
 * every later use goes through the normal registry, so a type that is really never registered still fails when its command is used.
 */
public final class CommandArgumentValidation {
    private CommandArgumentValidation() {}

    /** Set only while {@code Commands.validate()} runs (single-threaded bootstrap). */
    public static volatile boolean inValidate;

    private static volatile java.util.Set<String> translatedMods;

    /**
     * True for an argument class that belongs to a translated Forge 1.20.1 mod: its module is named after the mod id, which the loader has put in the
     * {@code legacyconnector.forge1201.mods} flag before {@code Main} runs. Classes of Minecraft, NeoForge and native mods stay native (false).
     */
    public static boolean deferredToModLoading(Class<?> argumentClass) {
        return deferredToModLoading(argumentClass.getModule().isNamed() ? argumentClass.getModule().getName() : null, translatedMods());
    }

    /** The decision itself: the class's module name against the translated mods' ids. */
    public static boolean deferredToModLoading(String moduleName, java.util.Set<String> translated) {
        return moduleName != null && translated.contains(moduleName);
    }

    private static java.util.Set<String> translatedMods() {
        java.util.Set<String> s = translatedMods;
        if (s == null) {
            s = new java.util.HashSet<>(java.util.Arrays.asList(org.kylepitcock.legacyconnector.core.flags.Flags.FORGE1201_MODS.get("").split(",")));
            s.remove("");
            translatedMods = s;
        }
        return s;
    }

    private static final java.util.Set<Class<?>> REPORTED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * What the command tree sends for {@code argument}: null when its type is registered (or belongs to Minecraft, NeoForge or a native mod: those stay as
     * they are and fail as they would); for a translated mod's type that was never registered, a word argument. Minecraft 1.18.2 sent such a type with an
     * empty name ("will not be sent to client") and the player still joined; 1.21.1 refuses the whole command tree, so nobody could join (QuarryPlus's
     * selector argument in the ATM 7 pack). The server parses the command with the mod's own type; the client only completes it as one word. Logged once
     * per class.
     */
    public static com.mojang.brigadier.arguments.ArgumentType<?> unregisteredFallback(com.mojang.brigadier.arguments.ArgumentType<?> argument) {
        if (argument == null) return null;
        Class<?> c = argument.getClass();
        if (net.minecraft.commands.synchronization.ArgumentTypeInfos.isClassRecognized(c) || !deferredToModLoading(c)) return null;
        if (REPORTED.add(c)) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Commands").warn(
                    "Argument type {} of mod {} was never registered; its command nodes are sent to clients as a word argument (Minecraft 1.18.2 sent "
                            + "them without a type)", c.getName(), c.getModule().getName());
        }
        return com.mojang.brigadier.arguments.StringArgumentType.word();
    }
}
