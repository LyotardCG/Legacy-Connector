package org.kylepitcock.legacyconnector.core.crossversion;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.kylepitcock.legacyconnector.core.LegacyMods;
import org.kylepitcock.legacyconnector.core.flags.Flags;

/**
 * Inter-mod messages across versions. Each legacy version keeps its own FMLInterModComms queue; a message one version's mod sends to a mod of
 * another version (a 1.12.2 add-on sending to a library mod installed for 1.7.10) went into a queue nobody read. Such a
 * message now goes to the queue of the target's version, its value converted through the modern object ({@link CrossVersion}): an NBT compound
 * or a stack arrives as the receiving version's type, strings (and 1.12.2 resource locations, as text) as strings. A 1.20.1 mod, translated in
 * place, gets it through NeoForge's own InterModComms.
 * <p>
 * The other way, a 1.20.1 mod (or any NeoForge mod) sends with NeoForge's {@code InterModComms.sendTo("<legacy mod's id>", ...)}. Legacy mods
 * are NeoForge mods under their modern ids, so the message is queued for them, but their legacy IMC phase ran during registration, long before
 * NeoForge's. At NeoForge's IMC phase ({@link #deliverModern}) those messages go to the legacy mod's own queue and the mod gets a second IMC
 * event with them, as FML delivered messages sent after its IMC phase.
 */
public final class CrossImc {
    /** A version's queue: {@code value} is a String, a modern CompoundTag or a modern ItemStack. */
    public interface Sink {
        void deliver(String modId, String key, Object value, String sender);
    }

    private record Entry(String family, Sink sink) {}

    private static final List<Entry> SINKS = new CopyOnWriteArrayList<>();

    /**
     * A message whose format changed between the sender's and the receiver's release of the receiving mod (1.7.10 EnderIO's
     * {@code recipe:alloysmelter} XML, which 1.12.2 EnderIO no longer reads): the translator carries it out in the receiver's terms.
     */
    public interface Translator {
        /**
         * @param value the sender's own value (a String, or the sender version's NBT compound or stack)
         * @return true when the message was handled (it is then not delivered as is)
         */
        boolean translate(String key, Object value, String sender);
    }

    private record Translation(String fromFamily, String toFamily, String modId, Translator translator) {}

    private static final List<Translation> TRANSLATORS = new CopyOnWriteArrayList<>();

    /** Messages from mods of {@code fromFamily} to {@code modId} (any case) hosted at {@code toFamily} go through {@code translator} first. */
    public static void registerTranslator(String fromFamily, String toFamily, String modId, Translator translator) {
        TRANSLATORS.add(new Translation(fromFamily, toFamily, modId.toLowerCase(java.util.Locale.ROOT), translator));
    }

    private CrossImc() {}

    /** Hooks around a legacy mod's IMC event, keyed by family and lower-case mod id. */
    private static final java.util.Map<String, List<Runnable>> BEFORE = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<String, List<Runnable>> AFTER = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Set<String> STARTED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final java.util.Set<String> DONE = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static String phaseKey(String family, String modId) {
        return family + "/" + modId.toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * Runs {@code hook} right before {@code modId} of {@code family} gets its IMC event (every mod's init is done, so the pack's registries
     * are complete), or at once when that has passed. A translator that has to look things up in the receiver's version queues its messages
     * here.
     */
    public static void beforeImc(String family, String modId, Runnable hook) {
        String key = phaseKey(family, modId);
        if (STARTED.contains(key)) run(hook);
        else BEFORE.computeIfAbsent(key, k -> new CopyOnWriteArrayList<>()).add(hook);
    }

    /**
     * Runs {@code hook} right after {@code modId} of {@code family} handled its IMC event (a mod that builds its tables there, such as from its
     * own recipe files, has them), or at once when that has passed.
     */
    public static void afterImc(String family, String modId, Runnable hook) {
        String key = phaseKey(family, modId);
        if (DONE.contains(key)) run(hook);
        else AFTER.computeIfAbsent(key, k -> new CopyOnWriteArrayList<>()).add(hook);
    }

    /** The platform of {@code family}: {@code modId}'s IMC event is about to be posted. */
    public static void imcStarting(String family, String modId) {
        String key = phaseKey(family, modId);
        STARTED.add(key);
        List<Runnable> hooks = BEFORE.remove(key);
        if (hooks != null) hooks.forEach(CrossImc::run);
    }

    /** The platform of {@code family}: {@code modId} handled its IMC event. */
    public static void imcDone(String family, String modId) {
        String key = phaseKey(family, modId);
        DONE.add(key);
        List<Runnable> hooks = AFTER.remove(key);
        if (hooks != null) hooks.forEach(CrossImc::run);
    }

    private static void run(Runnable hook) {
        try {
            hook.run();
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("Legacy Connector: an IMC phase hook failed", e);
        }
    }

    public static void register(String family, Sink sink) {
        SINKS.add(new Entry(family, sink));
    }

    /** True when {@code modId} is not a mod of {@code family} but of another legacy version, or a 1.20.1 mod: its messages go through here. */
    public static boolean elsewhere(String modId, String family) {
        if (modId == null || !CrossVersion.enabled()) return false;
        if (LegacyMods.onlyOtherVersions(modId, family)) return true;
        if (LegacyMods.byLegacyId(modId) != null) return false;
        for (String id : Flags.FORGE1201_MODS.get("").split(",")) if (!id.isEmpty() && id.equalsIgnoreCase(modId)) return true;
        return false;
    }

    /**
     * Delivers a message from {@code family} to a mod of another version.
     *
     * @param value the sender's value: a String, a legacy NBT compound, a legacy stack, or anything else (sent as its text)
     * @return true when a version took it
     */
    public static boolean forward(String family, String modId, String key, Object value, String sender) {
        CrossVersion.installAll();
        Object portable = portable(value);
        String target = null;
        for (var record : LegacyMods.all()) {
            if (!record.legacyId.equalsIgnoreCase(modId) && !record.modernId.equalsIgnoreCase(modId)) continue;
            if (LegacyMods.family(record.version).equals(LegacyMods.family(family))) continue;
            target = LegacyMods.family(record.version);
            String to = record.legacyId;
            for (Translation t : TRANSLATORS) {
                if (!t.fromFamily.equals(LegacyMods.family(family)) || !t.toFamily.equals(target) || !t.modId.equals(to.toLowerCase(java.util.Locale.ROOT))) continue;
                try {
                    if (t.translator.translate(key, value, sender)) return true;
                } catch (RuntimeException | LinkageError e) {
                    LOG.warn("Legacy Connector: message {} from {} to {} could not be translated for {}", key, sender, to, target, e);
                }
            }
            for (Entry e : SINKS) {
                if (!e.family.equals(target)) continue;
                e.sink.deliver(to, key, portable, sender);
                return true;
            }
        }
        if (target == null) {
            // a 1.20.1 mod: NeoForge delivers it at its own IMC phase
            for (String id : Flags.FORGE1201_MODS.get("").split(",")) {
                if (id.isEmpty() || !id.equalsIgnoreCase(modId)) continue;
                Object v = portable;
                net.minecraftforge.fml.InterModComms.sendTo(sender, id, key, () -> v);
                return true;
            }
        }
        return false;
    }

    /**
     * A message to {@code modId} of {@code family}, straight to that version's queue (a translator's rewritten message). {@code value} is a
     * String, a modern CompoundTag or a modern ItemStack.
     *
     * @return true when the queue took it
     */
    public static boolean deliver(String family, String modId, String key, Object value, String sender) {
        for (Entry e : SINKS) {
            if (!e.family.equals(family)) continue;
            e.sink.deliver(modId, key, value, sender);
            return true;
        }
        return false;
    }

    /**
     * A message from an addon ({@code LegacyImc}) to a legacy mod, delivered to its version's queue before the legacy IMC phase; works whether or
     * not cross-version sharing is enabled. {@code value} is a String, a modern CompoundTag or a modern ItemStack.
     *
     * @return true when a queue took it
     */
    public static boolean deliverFromAddon(String modId, String key, Object value, String sender) {
        if (modId == null || key == null || value == null) return false;
        CrossVersion.installAll();
        var record = LegacyMods.find(modId);
        if (record != null) {
            if (org.kylepitcock.legacyconnector.core.LegacyLifecycle.hasFailed(record)) return false;
            String family = LegacyMods.family(record.version);
            for (Entry e : SINKS) {
                if (!e.family.equals(family)) continue;
                e.sink.deliver(record.legacyId, key, value, sender);
                return true;
            }
            return false;
        }
        for (String id : Flags.FORGE1201_MODS.get("").split(",")) {
            if (id.isEmpty() || !id.equalsIgnoreCase(modId)) continue;
            Object v = value;
            net.minecraftforge.fml.InterModComms.sendTo(sender, id, key, () -> v);
            return true;
        }
        return false;
    }

    /** NeoForge's IMC phase: messages NeoForge mods queued for legacy mods reach them (see the class comment). */
    public static void deliverModern(net.minecraftforge.fml.event.lifecycle.InterModProcessEvent event) {
        if (!CrossVersion.enabled()) return;
        event.enqueueWork(CrossImc::deliverModernNow);
    }

    private static void deliverModernNow() {
        CrossVersion.installAll();
        for (var record : LegacyMods.all()) {
            String family = LegacyMods.family(record.version);
            Sink sink = null;
            for (Entry e : SINKS) if (e.family.equals(family)) sink = e.sink;
            if (sink == null) continue; // a 1.20.1 mod reads NeoForge's queue itself
            List<net.minecraftforge.fml.InterModComms.IMCMessage> messages = new java.util.ArrayList<>(net.minecraftforge.fml.InterModComms.getMessages(record.modernId).toList());
            if (!record.legacyId.equals(record.modernId)) messages.addAll(net.minecraftforge.fml.InterModComms.getMessages(record.legacyId).toList());
            if (messages.isEmpty()) continue;
            for (var m : messages) {
                Object value;
                try {
                    value = portable(m.messageSupplier().get());
                } catch (RuntimeException | LinkageError e) {
                    LOG.warn("Legacy Connector: message {} from {} to {} could not be read", m.method(), m.senderModId(), record.legacyId, e);
                    continue;
                }
                if (value != null) sink.deliver(record.legacyId, m.method(), value, m.senderModId());
            }
            if (org.kylepitcock.legacyconnector.core.LegacyLifecycle.hasFailed(record) && !org.kylepitcock.legacyconnector.core.LegacyLifecycle.isPartlyLoaded(record)) continue;
            try {
                LegacyMods.platform(record.version).lateInterMod(record);
                LOG.info("Legacy Connector: {} message(s) from NeoForge mods delivered to {}", messages.size(), record.legacyId);
            } catch (Throwable t) {
                LOG.warn("Legacy Connector: {} failed handling messages from NeoForge mods", record.legacyId, t);
            }
        }
    }

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("Legacy Connector");

    private static Object portable(Object value) {
        if (value == null || value instanceof String) return value;
        CrossVersion.Kind kind = CrossVersion.kindOf(value.getClass());
        if (kind != null) {
            Object modern = kind.toModern().apply(value);
            if (modern instanceof net.minecraft.nbt.CompoundTag || modern instanceof net.minecraft.world.item.ItemStack) return modern;
        }
        return value.toString();
    }
}
