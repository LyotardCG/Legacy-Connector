package org.kylebeep.legacyconnector.loader.resource;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Where a 1.12.2 mod's structure templates belong today. 1.12.2 kept them among the client's files ({@code assets/<mod>/structures/<path>.nbt});
 * the modern game reads {@code data/<mod>/structure/<path>.nbt}. The translated jar holds them there as well, folders and all, so that
 * {@code /place template}, structure blocks and tools that list a mod's data find them. The old place stays: mods open their files by that path.
 */
public final class StructureFiles1122 {
    private static final Pattern OLD = Pattern.compile("assets/([^/]+)/structures/(.+\\.nbt)", Pattern.CASE_INSENSITIVE);
    private static final Pattern PATH = Pattern.compile("[a-z0-9_.-]+/structure/[a-z0-9/._-]+");

    private StructureFiles1122() {}

    /** The modern place of the file, or null when it is no structure template or its name is none the modern game can hold. */
    public static String modernPath(String name) {
        Matcher m = OLD.matcher(name);
        if (!m.matches()) return null;
        String path = (m.group(1) + "/structure/" + m.group(2)).toLowerCase(Locale.ROOT).replace(' ', '_');
        return PATH.matcher(path).matches() ? "data/" + path : null;
    }
}
