package legacyconnector.v1_20_1.net.minecraftforge.fml;

import java.util.function.BiPredicate;
import java.util.function.Supplier;

/**
 * Forge 1.20.1's server-list "display test" extension point (what the client shows when the mod is missing on the other side; a record in Forge 47).
 * A mod registers it on its container ({@code registerExtensionPoint(DisplayTest.class, ...)} or {@code registerDisplayTest}, which
 * {@code ForgeApi1201.registerDisplayTest} turns into that call), and it can be read back with {@code getCustomExtension}. NeoForge 1.21.1 negotiates
 * by payload registration instead and reads no display test, so the server list shows no per-mod compatibility from it.
 */
public class IExtensionPoint$DisplayTest implements net.neoforged.fml.IExtensionPoint {
    /** Forge's version string for a mod that is only needed on the server. */
    public static final String IGNORESERVERONLY = "SERVER_ONLY";
    /** Ignores any version information coming from the server (server-only mods). */
    public static final Supplier<IExtensionPoint$DisplayTest> IGNORE_SERVER_VERSION =
            () -> new IExtensionPoint$DisplayTest(IGNORESERVERONLY, (remoteVersion, isFromServer) -> true);
    /** Ignores all information and provides none. */
    public static final Supplier<IExtensionPoint$DisplayTest> IGNORE_ALL_VERSION =
            () -> new IExtensionPoint$DisplayTest("", (remoteVersion, isFromServer) -> true);

    public final Supplier<String> suppliedVersion;
    public final BiPredicate<String, Boolean> remoteVersionTest;

    public IExtensionPoint$DisplayTest(Supplier<String> suppliedVersion, BiPredicate<String, Boolean> remoteVersionTest) {
        this.suppliedVersion = suppliedVersion;
        this.remoteVersionTest = remoteVersionTest;
    }

    public IExtensionPoint$DisplayTest(String version, BiPredicate<String, Boolean> remoteVersionTest) {
        this(() -> version, remoteVersionTest);
    }

    public IExtensionPoint$DisplayTest(String ignoredServerOnly) {
        this(() -> ignoredServerOnly, (a, b) -> true);
    }

    /** The record accessors of Forge 47's {@code DisplayTest}. */
    public Supplier<String> suppliedVersion() {
        return suppliedVersion;
    }

    public BiPredicate<String, Boolean> remoteVersionTest() {
        return remoteVersionTest;
    }
}
