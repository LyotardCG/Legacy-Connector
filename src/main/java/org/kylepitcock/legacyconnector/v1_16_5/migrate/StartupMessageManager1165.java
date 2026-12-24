package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.neoforged.fml.loading.progress.Message;
import net.neoforged.fml.loading.progress.StartupNotificationManager;
import org.apache.commons.lang3.tuple.Pair;

/**
 * Forge 36's {@code net.minecraftforge.fml.loading.progress.StartupMessageManager}: the loading screen's log of startup messages, which NeoForge keeps
 * in {@link StartupNotificationManager} (a loading screen mod draws them itself). Its {@code Message} is NeoForge's {@link Message} (same
 * {@code getText}/{@code getTypeColour}); {@link #getMessages} answers them as Forge 36 did: pairs of age (ticks since added) and message.
 */
public final class StartupMessageManager1165 {
    private StartupMessageManager1165() {}

    /** {@code StartupMessageManager.getMessages()}: the messages, newest first, each with its age. */
    public static List<Pair<Integer, Message>> getMessages() {
        List<Pair<Integer, Message>> out = new ArrayList<>();
        for (StartupNotificationManager.AgeMessage m : StartupNotificationManager.getMessages()) out.add(Pair.of(m.age(), m.message()));
        return out;
    }

    /** {@code StartupMessageManager.addModMessage(text)}. */
    public static void addModMessage(String message) {
        StartupNotificationManager.addModMessage(message);
    }

    /** {@code StartupMessageManager.modLoaderConsumer()}. */
    public static Optional<Consumer<String>> modLoaderConsumer() {
        return StartupNotificationManager.modLoaderConsumer();
    }

    /** {@code StartupMessageManager.locatorConsumer()}. */
    public static Optional<Consumer<String>> locatorConsumer() {
        return StartupNotificationManager.locatorConsumer();
    }

    /** {@code StartupMessageManager.mcLoaderConsumer()}. */
    public static Optional<Consumer<String>> mcLoaderConsumer() {
        return StartupNotificationManager.mcLoaderConsumer();
    }
}
