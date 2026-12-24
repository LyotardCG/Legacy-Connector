package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A legacy jar that carries a few classes of a bundled library's packages itself (a mod that shades part of netty's HTTP codec) keeps those packages: the
 * layer's copy leaves them out (one package in two modules stops the game at module resolution) and still serves the rest. A jar that only references
 * the packages needs the layer's copy whole.
 */
class BundledLibrariesOwnCopyTest {
    @TempDir Path dir;

    private Path jar(String name, String entry, String referenced) throws Exception {
        Path p = dir.resolve(name);
        try (OutputStream out = Files.newOutputStream(p); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry(entry));
            zip.write(("Êþ" + referenced).getBytes(StandardCharsets.ISO_8859_1));
            zip.closeEntry();
        }
        return p;
    }

    @Test
    void aJarThatCarriesTheHttpCodecPackagesProvidesThem() throws Exception {
        Set<String> carries = BundledLibraries.scanUsage(jar("shades.jar", "io/netty/handler/codec/http/HttpHeaders.class", "io/netty/handler/codec/http/HttpHeaders"));
        assertTrue(carries.contains(BundledLibraries.OWN + "nettyhttp:io/netty/handler/codec/http"), carries.toString());

        Set<String> uses = BundledLibraries.scanUsage(jar("uses.jar", "mod/Computer.class", "io/netty/handler/codec/http/HttpHeaders"));
        assertTrue(uses.contains("nettyhttp"), uses.toString());
        assertFalse(uses.stream().anyMatch(u -> u.startsWith(BundledLibraries.OWN)), uses.toString());
    }

    @Test
    void theBundledCopyLeavesOutOnlyTheCarriedPackages() throws Exception {
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (String n : new String[] {"io/netty/handler/codec/http/A.class", "io/netty/handler/codec/http/cors/B.class", "META-INF/MANIFEST.MF"}) {
                zip.putNextEntry(new ZipEntry(n));
                zip.write(n.equals("META-INF/MANIFEST.MF") ? "Manifest-Version: 1.0\n".getBytes(StandardCharsets.US_ASCII) : new byte[] {1});
                zip.closeEntry();
            }
        }
        Path out = dir.resolve("lib.jar");
        BundledLibraries.writeLibrary(bytes.toByteArray(), out, Set.of("io/netty/handler/codec/http"));
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(out.toFile())) {
            assertTrue(z.getEntry("io/netty/handler/codec/http/A.class") == null, "carried package left out");
            assertTrue(z.getEntry("io/netty/handler/codec/http/cors/B.class") != null, "the rest stays");
        }
    }

    @Test
    void theCarriedCopysVersionIsReadWhenTheJarKeptIt() throws Exception {
        Path kept = dir.resolve("kept.jar");
        try (OutputStream out = Files.newOutputStream(kept); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("META-INF/io.netty.versions.properties"));
            zip.write("netty-codec-http.version=4.1.82.Final\nnetty-common.version=4.1.82.Final\n".getBytes(StandardCharsets.US_ASCII));
            zip.closeEntry();
        }
        org.junit.jupiter.api.Assertions.assertEquals("version 4.1.82.Final", BundledLibraries.carriedVersion(kept, BundledLibraries.group("nettyhttp")));
        Path minimised = jar("min.jar", "io/netty/handler/codec/http/HttpHeaders.class", "x");
        assertTrue(BundledLibraries.carriedVersion(minimised, BundledLibraries.group("nettyhttp")).startsWith("(version unknown"));
    }
}
