package org.kylebeep.legacyconnector.compat.kotlin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cpw.mods.cl.ModuleClassLoader;
import java.lang.module.Configuration;
import java.lang.module.ModuleFinder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A library module that names one of its two packages, and a mod's layer below it, with the class loader the game uses. */
class KotlinPackagesTest {
    @TempDir Path temp;

    private Path module(String name, String info, String type, Path... needs) throws Exception {
        Path source = temp.resolve("source/" + name);
        Path classes = temp.resolve("classes/" + name);
        Files.createDirectories(classes);
        Files.createDirectories(source);
        Files.writeString(source.resolve("module-info.java"), info);
        List<String> args = new java.util.ArrayList<>(List.of("-d", classes.toString(), source.resolve("module-info.java").toString()));
        for (String full : type.split(",")) {
            Path file = source.resolve(full.replace('.', '/') + ".java");
            Files.createDirectories(file.getParent());
            int dot = full.lastIndexOf('.');
            Files.writeString(file, "package " + full.substring(0, dot) + "; public class " + full.substring(dot + 1) + " {}\n");
            args.add(file.toString());
        }
        if (needs.length > 0) args.addAll(0, List.of("-p", needs[0].toString()));
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, args.toArray(String[]::new)), name);
        return classes;
    }

    @Test
    void aHiddenPackageOfKotlinIsFoundFromTheLayerBelowAndAnotherLibrarysIsNot() throws Throwable {
        Path kotlin = module("kotlin.fixture", "module kotlin.fixture { exports kotlin.fixture.shown; }", "kotlin.fixture.shown.Open,kotlin.fixture.internal.Hidden");
        Path other = module("other.fixture", "module other.fixture { exports other.fixture.shown; }", "other.fixture.shown.Open,other.fixture.internal.Hidden");
        Path mod = module("mod.fixture", "module mod.fixture { requires kotlin.fixture; }", "mod.fixture.Mod", kotlin);
        ModuleLayer boot = ModuleLayer.boot();
        Configuration libraries = boot.configuration().resolve(ModuleFinder.of(kotlin, other), ModuleFinder.of(), Set.of("kotlin.fixture", "other.fixture"));
        ModuleLayer above = boot.defineModulesWithOneLoader(libraries, ClassLoader.getPlatformClassLoader());
        Configuration game = libraries.resolve(ModuleFinder.of(mod), ModuleFinder.of(), Set.of("mod.fixture"));
        ModuleClassLoader loader = new ModuleClassLoader("game", game, List.of(above));
        ModuleLayer layer = above.defineModules(game, name -> loader);
        Module library = above.findModule("kotlin.fixture").orElseThrow();

        assertSame(library, loader.loadClass("kotlin.fixture.shown.Open").getModule());
        assertThrows(ClassNotFoundException.class, () -> loader.loadClass("kotlin.fixture.internal.Hidden"));
        assertFalse(library.isExported("kotlin.fixture.internal"));

        assertEquals(1, KotlinPackages.show(layer, loader));

        assertSame(library, loader.loadClass("kotlin.fixture.internal.Hidden").getModule());
        assertTrue(library.isExported("kotlin.fixture.internal"));
        assertFalse(library.isOpen("kotlin.fixture.internal"), "exported, not opened");
        assertThrows(ClassNotFoundException.class, () -> loader.loadClass("other.fixture.internal.Hidden"));
        assertFalse(above.findModule("other.fixture").orElseThrow().isExported("other.fixture.internal"));
        assertEquals(0, KotlinPackages.show(layer, loader), "nothing left to show");
    }

    /** What SecureJarHandler makes of a described module ({@code newOpenModule}): "exported" for every package, but the loader finds the declared ones only. */
    @Test
    void anOpenModulesHiddenPackageIsFoundToo() throws Throwable {
        Path kotlin = module("kotlin.fixture", "open module kotlin.fixture { exports kotlin.fixture.shown; }", "kotlin.fixture.shown.Open,kotlin.fixture.internal.Hidden");
        Path mod = module("mod.fixture", "module mod.fixture { requires kotlin.fixture; }", "mod.fixture.Mod", kotlin);
        ModuleLayer boot = ModuleLayer.boot();
        Configuration libraries = boot.configuration().resolve(ModuleFinder.of(kotlin), ModuleFinder.of(), Set.of("kotlin.fixture"));
        ModuleLayer above = boot.defineModulesWithOneLoader(libraries, ClassLoader.getPlatformClassLoader());
        Configuration game = libraries.resolve(ModuleFinder.of(mod), ModuleFinder.of(), Set.of("mod.fixture"));
        ModuleClassLoader loader = new ModuleClassLoader("game", game, List.of(above));
        ModuleLayer layer = above.defineModules(game, name -> loader);
        Module library = above.findModule("kotlin.fixture").orElseThrow();

        assertTrue(library.isExported("kotlin.fixture.internal"));
        assertThrows(ClassNotFoundException.class, () -> loader.loadClass("kotlin.fixture.internal.Hidden"));

        assertEquals(1, KotlinPackages.show(layer, loader));

        assertSame(library, loader.loadClass("kotlin.fixture.internal.Hidden").getModule());
        assertEquals(0, KotlinPackages.show(layer, loader), "nothing left to show");
    }

    @Test
    void onlyKotlinsOwnModules() {
        assertTrue(KotlinPackages.kotlin("kotlin.reflect"));
        assertTrue(KotlinPackages.kotlin("kotlin.stdlib"));
        assertTrue(KotlinPackages.kotlin("kotlinx.coroutines.core"));
        assertFalse(KotlinPackages.kotlin("kotlinforforge"));
        assertFalse(KotlinPackages.kotlin("thedarkcolour.kotlinforforge"));
    }
}
