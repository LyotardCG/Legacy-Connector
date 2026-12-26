package legacyconnector.v1_12_2.net.minecraftforge.fml.common;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.versioning.ArtifactVersion;

/**
 * A mod cannot run without others; mods throw it themselves too. FML showed a screen that listed them ({@code createGui}); here the message
 * is the mod's load failure in the game's own error screen, so the screen hook is not offered.
 */
public class MissingModsException extends EnhancedRuntimeException {
    private static final long serialVersionUID = 1L;
    private final String id;
    private final String name;
    @Deprecated
    public final Set<ArtifactVersion> missingMods;
    private final transient List<MissingModInfo> missingModsInfos = new ArrayList<>();

    public MissingModsException(String id, String name) {
        this(new HashSet<>(), id, name);
    }

    @Deprecated
    public MissingModsException(Set<ArtifactVersion> missingMods, String id, String name) {
        this.id = id;
        this.name = name;
        this.missingMods = missingMods;
        for (ArtifactVersion missing : missingMods) missingModsInfos.add(new MissingModInfo(missing, null, true));
    }

    @Override
    public String getMessage() {
        return String.format("Mod %s (%s) requires %s", id, name, missingModsInfos.stream().map(MissingModInfo::getAcceptedVersion).collect(Collectors.toSet()));
    }

    /** @param currentVersion the version that is there, null when the mod is missing */
    public void addMissingMod(ArtifactVersion acceptedVersion, ArtifactVersion currentVersion, boolean required) {
        missingModsInfos.add(new MissingModInfo(acceptedVersion, currentVersion, required));
        missingMods.add(acceptedVersion);
    }

    public String getModName() {
        return name;
    }

    public List<MissingModInfo> getMissingModInfos() {
        return Collections.unmodifiableList(missingModsInfos);
    }

    @Override
    protected void printStackTrace(WrappedPrintStream stream) {
        stream.println("Missing Mods:");
        for (MissingModInfo info : missingModsInfos) {
            ArtifactVersion accepted = info.getAcceptedVersion(), current = info.getCurrentVersion();
            stream.println(String.format("\t%s : need %s: have %s", accepted.getVersionString(), accepted.getRangeString(), current == null ? "missing" : current.getVersionString()));
        }
        stream.println("");
    }

    public static class MissingModInfo {
        private final ArtifactVersion acceptedVersion;
        private final ArtifactVersion currentVersion;
        private final boolean required;

        private MissingModInfo(ArtifactVersion acceptedVersion, ArtifactVersion currentVersion, boolean required) {
            this.acceptedVersion = Objects.requireNonNull(acceptedVersion, "acceptedVersion");
            this.currentVersion = currentVersion;
            this.required = required;
        }

        public ArtifactVersion getCurrentVersion() {
            return currentVersion;
        }

        public ArtifactVersion getAcceptedVersion() {
            return acceptedVersion;
        }

        public boolean isRequired() {
            return required;
        }
    }
}
