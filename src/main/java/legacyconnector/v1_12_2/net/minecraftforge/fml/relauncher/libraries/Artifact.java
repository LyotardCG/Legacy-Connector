package legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.libraries;

import java.io.File;
import java.text.ParseException;
import java.util.Comparator;
import java.util.Date;
import java.util.Locale;
import org.apache.maven.artifact.versioning.ComparableVersion;

/** A library by its Maven name ({@code group:artifact:version[:classifier][@extension]}) and the file it has in a {@link Repository}. */
public class Artifact implements Comparable<Artifact> {
    private static final Comparator<Artifact> ORDER = Comparator.<Artifact, String>comparing(a -> a.group).thenComparing(a -> a.artifact)
            .thenComparing(a -> a.classifier, Comparator.nullsFirst(Comparator.naturalOrder())).thenComparing(Artifact::compareVersion);

    private final Repository repo;
    private final String group;
    private final String artifact;
    private final String classifier;
    private final String extension;
    private final String value;
    private final ComparableVersion version;
    private final String timestamp;
    private final Date date;

    public Artifact(Repository repo, String value, String timestamp) {
        this.repo = repo;
        this.value = value;
        int at = value.indexOf('@');
        extension = at > 0 ? value.substring(at + 1) : "jar";
        String[] parts = (at > 0 ? value.substring(0, at) : value).split(":");
        group = parts[0];
        artifact = parts[1];
        version = new ComparableVersion(parts[2]);
        classifier = parts.length > 3 ? parts[3] : null;
        this.timestamp = isSnapshot() ? timestamp : null;
        date = parse(this.timestamp);
    }

    /** The same library in another repository and of another build. */
    public Artifact(Artifact other, Repository repo, String timestamp) {
        this.repo = repo;
        group = other.group;
        artifact = other.artifact;
        classifier = other.classifier;
        extension = other.extension;
        value = other.value;
        version = other.version;
        this.timestamp = timestamp;
        date = parse(timestamp);
    }

    private static Date parse(String timestamp) {
        if (timestamp == null) return null;
        try {
            synchronized (SnapshotJson.TIMESTAMP) {
                return SnapshotJson.TIMESTAMP.parse(timestamp);
            }
        } catch (ParseException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public String toString() {
        return value;
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    public String getFilename() {
        String build = isSnapshot() && timestamp != null ? "-" + timestamp : "";
        return artifact + "-" + version + build + (classifier == null ? "" : "-" + classifier) + "." + extension;
    }

    public String getFolder() {
        return group.replace('.', File.separatorChar) + File.separatorChar + artifact + File.separatorChar + version;
    }

    public String getPath() {
        return getFolder() + File.separatorChar + getFilename();
    }

    private Repository repository() {
        return repo != null ? repo : LibraryManager.getDefaultRepo();
    }

    public File getFile() {
        return repository().getFile(getPath());
    }

    public File getSnapshotMeta() {
        requireSnapshot();
        return repository().getFile(getFolder() + File.separatorChar + SnapshotJson.META_JSON_FILE);
    }

    public boolean isSnapshot() {
        return version.toString().toLowerCase(Locale.ENGLISH).endsWith("-snapshot");
    }

    private void requireSnapshot() {
        if (!isSnapshot()) throw new IllegalStateException("Attempted to call date suffix on non-snapshot");
    }

    public String getTimestamp() {
        requireSnapshot();
        return timestamp;
    }

    public ComparableVersion getVersion() {
        return version;
    }

    public Repository getRepository() {
        return repo;
    }

    /** Whether both are the same library, whatever the version. */
    public boolean matchesID(Artifact o) {
        return o != null && group.equals(o.group) && artifact.equals(o.artifact) && java.util.Objects.equals(classifier, o.classifier);
    }

    /** By version; two snapshots of one version by the time they were built (one without a time is older). */
    public int compareVersion(Artifact o) {
        int byVersion = version.compareTo(o.version);
        if (byVersion != 0 || !isSnapshot()) return byVersion;
        return java.util.Objects.compare(date, o.date, Comparator.nullsFirst(Comparator.naturalOrder()));
    }

    @Override
    public int compareTo(Artifact o) {
        return o == null ? 1 : ORDER.compare(this, o);
    }
}
