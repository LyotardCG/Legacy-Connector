package legacyconnector.v1_12_2.net.minecraft.client.util;

import com.google.common.collect.Lists;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.List;

/** 1.12.2's error of a JSON resource: the message with the file and the keys that led to the bad place. */
public class JsonException extends IOException {
    private final List<Entry> entries = Lists.newArrayList();
    private final String message;

    public JsonException(String messageIn) {
        this.entries.add(new Entry());
        this.message = messageIn;
    }

    public JsonException(String messageIn, Throwable cause) {
        super(cause);
        this.entries.add(new Entry());
        this.message = messageIn;
    }

    public void prependJsonKey(String key) {
        entries.get(0).addJsonKey(key);
    }

    public void setFilenameAndFlush(String filenameIn) {
        entries.get(0).filename = filenameIn;
        entries.add(0, new Entry());
    }

    @Override
    public String getMessage() {
        return "Invalid " + entries.get(entries.size() - 1) + ": " + message;
    }

    public static JsonException forException(Exception exception) {
        if (exception instanceof JsonException json) return json;
        String s = exception.getMessage();
        if (exception instanceof FileNotFoundException) s = "File not found";
        return new JsonException(s, exception);
    }

    public static class Entry {
        private String filename;
        private final List<String> jsonKeys = Lists.newArrayList();

        private Entry() {
        }

        private void addJsonKey(String key) {
            jsonKeys.add(0, key);
        }

        public String getJsonKeys() {
            return String.join("->", jsonKeys);
        }

        @Override
        public String toString() {
            if (filename != null) return jsonKeys.isEmpty() ? filename : filename + " " + getJsonKeys();
            return jsonKeys.isEmpty() ? "(Unknown file)" : "(Unknown file) " + getJsonKeys();
        }
    }
}
