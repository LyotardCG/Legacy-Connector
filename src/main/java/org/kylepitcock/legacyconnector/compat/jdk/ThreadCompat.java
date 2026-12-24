package org.kylepitcock.legacyconnector.compat.jdk;

/**
 * Legacy Minecraft named its game thread "Client thread" (1.7 to 1.12) and mods told the sides apart by that name
 * ({@code Thread.currentThread().getName().equals("Client thread")}); 1.21 names it "Render thread". A hosted legacy mod reads the old name.
 * The server thread keeps its name ("Server thread").
 */
public final class ThreadCompat {
    private ThreadCompat() {}

    public static String getName(Thread thread) {
        String name = thread.getName();
        return "Render thread".equals(name) ? "Client thread" : name;
    }
}
