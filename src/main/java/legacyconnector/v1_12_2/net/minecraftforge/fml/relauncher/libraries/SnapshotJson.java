package legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.libraries;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLLog;

/** The builds of a snapshot library that lie in a repository ({@code maven-metadata.json} beside them), the newest first. */
public class SnapshotJson implements Comparable<SnapshotJson> {
    /** Forge's own pattern, hours of a 12-hour clock included: file names carry it. */
    public static final DateFormat TIMESTAMP = new SimpleDateFormat("yyyyMMdd.hhmmss");
    public static final String META_JSON_FILE = "maven-metadata.json";
    private static final Gson GSON = new Gson();

    private String latest;
    private List<Entry> versions;

    /** The file's list; an empty one when there is no such file or it cannot be read. */
    public static SnapshotJson create(File target) {
        if (target.exists()) {
            try {
                SnapshotJson read = GSON.fromJson(Files.readString(target.toPath()), SnapshotJson.class);
                if (read != null) {
                    read.updateLatest();
                    return read;
                }
            } catch (JsonSyntaxException | IOException e) {
                FMLLog.log.info("Failed to read snapshot json file {}.", target, e);
            }
        }
        return new SnapshotJson();
    }

    public String getLatest() {
        return latest;
    }

    public void add(Entry data) {
        if (versions == null) versions = new ArrayList<>();
        versions.add(data);
        updateLatest();
    }

    /** Whether a build of that time was taken out (Forge answered false even then, and its caller stopped with an error). */
    public boolean remove(String timestamp) {
        if (versions == null || !versions.removeIf(e -> e.timestamp.equals(timestamp))) return false;
        updateLatest();
        return true;
    }

    public String updateLatest() {
        if (versions != null) versions.sort(Comparator.comparing(Entry::getTimestamp).reversed());
        latest = versions == null || versions.isEmpty() ? null : versions.get(0).timestamp;
        return latest;
    }

    public void write(File target) throws IOException {
        Files.writeString(target.toPath(), GSON.toJson(this));
    }

    @Override
    public int compareTo(SnapshotJson o) {
        if (o == null) return 1;
        if (o.latest == null) return latest == null ? 0 : 1;
        return latest == null ? -1 : o.latest.compareTo(latest);
    }

    public static class Entry {
        private String timestamp;
        private String md5;

        public Entry(String timestamp, String md5) {
            this.timestamp = timestamp;
            this.md5 = md5;
        }

        public String getTimestamp() {
            return timestamp;
        }

        public String getMd5() {
            return md5;
        }
    }
}
