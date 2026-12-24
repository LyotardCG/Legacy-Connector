package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.google.common.collect.ImmutableSet;
import java.io.File;
import java.util.Set;
import net.neoforged.bus.api.Event;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.NeverPosted1182;

/**
 * Forge 36's {@code FMLFingerprintViolationEvent} (removed in Forge 37): posted when a signed mod jar's certificate did not match the fingerprint the
 * mod declared. Forge 36 had already stopped checking fingerprints, so the event was never posted; here too ({@link NeverPosted1182}).
 */
public class FingerprintViolation1165 extends Event implements NeverPosted1182 {
    private final boolean directory;
    private final File source;
    private final ImmutableSet<String> fingerprints;
    private final String expectedFingerprint;

    public FingerprintViolation1165(boolean directory, File source, ImmutableSet<String> fingerprints, String expectedFingerprint) {
        this.directory = directory;
        this.source = source;
        this.fingerprints = fingerprints;
        this.expectedFingerprint = expectedFingerprint;
    }

    public boolean isDirectory() {
        return directory;
    }

    public Set<String> getFingerprints() {
        return fingerprints;
    }

    public File getSource() {
        return source;
    }

    public String getExpectedFingerprint() {
        return expectedFingerprint;
    }
}
