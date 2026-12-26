package legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.libraries;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A folder of libraries laid out as Maven does. */
public class Repository {
    static final Map<String, Repository> cache = new LinkedHashMap<>();
    private final String name;
    private final File root;

    protected Repository(File root) throws IOException {
        this(root, root.getCanonicalPath());
    }

    protected Repository(File root, String name) {
        if (name == null) throw new IllegalArgumentException("Invalid Repository Name, for " + root);
        this.root = root;
        this.name = name;
    }

    public static Repository create(File root) throws IOException {
        return create(root, root.getCanonicalPath());
    }

    /** The repository known by that name, made for the folder when there is none yet. */
    public static Repository create(File root, String name) {
        return cache.computeIfAbsent(name, n -> new Repository(root, n));
    }

    /** Puts a new repository under the name and answers the one that was there. */
    public static Repository replace(File root, String name) {
        return cache.put(name, new Repository(root, name));
    }

    public static Repository get(String name) {
        return cache.get(name);
    }

    /** The library in the first known repository that has it, or the newest build of a snapshot; null when none has it. */
    public static Artifact resolveAll(Artifact artifact) {
        LibraryManager.getDefaultRepo(); // known from the start in 1.12.2
        Artifact best = null;
        for (Repository repo : cache.values()) {
            Artifact found = repo.resolve(artifact);
            if (found == null) continue;
            if (!artifact.isSnapshot()) return found;
            if (best == null || best.compareTo(found) < 0) best = found;
        }
        return best;
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Repository other && other.name.equals(name);
    }

    /** The library when its file is here (for a snapshot: its newest build that is); else null. */
    public Artifact resolve(Artifact artifact) {
        if (!artifact.isSnapshot()) return getFile(artifact.getPath()).exists() ? artifact : null;
        SnapshotJson builds = SnapshotJson.create(getFile(artifact.getFolder() + File.separatorChar + SnapshotJson.META_JSON_FILE));
        for (String build = builds.getLatest(); build != null; build = builds.getLatest()) {
            Artifact found = new Artifact(artifact, this, build);
            if (getFile(found.getPath()).exists()) return found;
            builds.remove(build);
        }
        return null;
    }

    public File getFile(String path) {
        return new File(root, path);
    }

    /** Lets a repository take files out of the list of mods it holds itself. */
    public void filterLegacy(List<File> list) {
    }
}
