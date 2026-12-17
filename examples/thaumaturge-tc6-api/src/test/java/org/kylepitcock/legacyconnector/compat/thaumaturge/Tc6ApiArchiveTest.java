package org.kylepitcock.legacyconnector.compat.thaumaturge;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.regex.Pattern;
import java.util.List;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Tc6ApiArchiveTest {
    private static final List<String> REQUIRED_ADDON_TYPES = List.of(
            // Public TC6 API types required while Forge reflects over Thaumcraft Fix and other addons.
            "thaumcraft/api/aspects/AspectList.class",
            "thaumcraft/api/aspects/AspectRegistryEvent.class",
            "thaumcraft/api/research/ResearchEntry.class",
            "thaumcraft/api/research/ResearchEvent$Research.class",
            // Generic replacement for TC6's static object-aspect query helper.
            "thaumcraft/common/lib/crafting/ThaumcraftCraftingManager.class",
            // TC6 implementation types linked by add-ons even though the native Thaumcraft mod is replaced.
            "thaumcraft/common/lib/crafting/DustTriggerMultiblock.class",
            "thaumcraft/common/world/biomes/BiomeHandler.class",
            // Exact runtime types referenced by Thaumcraft Fix's entity and client hooks.
            "thaumcraft/common/entities/monster/boss/EntityEldritchGolem.class",
            "thaumcraft/common/entities/monster/EntitySpellBat.class",
            // Thaumic Augmentation subclasses or instantiates these original TC6 mobs.
            "thaumcraft/common/entities/monster/EntityInhabitedZombie.class",
            "thaumcraft/common/entities/monster/boss/EntityTaintacleGiant.class",
            "thaumcraft/common/entities/monster/tainted/EntityTaintSeed.class",
            "thaumcraft/common/entities/monster/tainted/EntityTaintSeedPrime.class",
            "thaumcraft/common/golems/client/PartModelClaws.class",
            "thaumcraft/common/items/ItemTCBase.class",
            "thaumcraft/common/entities/monster/EntityEldritchCrab.class",
            "thaumcraft/common/entities/monster/EntityFireBat.class",
            "thaumcraft/common/entities/monster/EntityWisp.class",
            "thaumcraft/common/items/casters/ItemFocus.class",
            "thaumcraft/common/lib/crafting/ContainerFake.class",
            "thaumcraft/common/world/aura/AuraHandler.class",
            "thaumcraft/common/world/aura/AuraThread.class",
            "thaumcraft/common/world/aura/AuraWorld.class",
            "thaumcraft/client/lib/events/RenderEventHandler.class",
            "thaumcraft/client/lib/events/HudHandler.class",
            "thaumcraft/client/lib/events/HudHandler$KnowledgeGainTracker.class",
            "thaumcraft/client/lib/events/WandRenderingHandler.class",
            "thaumcraft/client/lib/events/ShaderHandler.class",
            "thaumcraft/client/lib/obj/AdvancedModelLoader.class",
            "thaumcraft/common/lib/network/fx/PacketFXFocusPartImpact.class",
            "thaumcraft/common/lib/network/fx/PacketFXFocusPartImpact$1.class",
            "thaumcraft/common/golems/client/PartModelBreakers.class",
            "thaumcraft/common/blocks/BlockTC.class",
            "thaumcraft/common/items/IThaumcraftItems.class"
    );

    /** The provider's own classes under Thaumcraft 6 names (replacements that answer through Thaumaturge). */
    private static final List<String> OWN = List.of(
            "thaumcraft/common/items/casters/CasterManager.class",
            "thaumcraft/common/lib/SoundsTC.class",
            "thaumcraft/common/lib/crafting/ThaumcraftCraftingManager.class",
            "thaumcraft/common/lib/network/fx/PacketFXShield.class",
            "thaumcraft/common/lib/network/misc/PacketAuraToClient.class",
            "thaumcraft/common/world/biomes/BiomeHandler.class");

    private static List<Pattern> patterns(JarFile jar) throws IOException {
        var entry = jar.getEntry("META-INF/legacyconnector/legacy-classes.txt");
        assertNotNull(entry, "the provider lists the Thaumcraft 6 classes it takes from the user's jar");
        List<Pattern> out = new ArrayList<>();
        for (String line : new String(jar.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
            int hash = line.indexOf('#');
            String t = (hash >= 0 ? line.substring(0, hash) : line).strip();
            if (t.isEmpty()) continue;
            StringBuilder re = new StringBuilder();
            for (int i = 0; i < t.length(); i++) {
                char c = t.charAt(i);
                if (c == '*' && i + 1 < t.length() && t.charAt(i + 1) == '*') {
                    boolean slash = i + 2 < t.length() && t.charAt(i + 2) == '/';
                    re.append(slash ? "(?:.*/)?" : ".*");
                    i += slash ? 2 : 1;
                } else if (c == '*') {
                    re.append("[^/]*");
                } else {
                    re.append(Pattern.quote(String.valueOf(c)));
                }
            }
            out.add(Pattern.compile(re.toString()));
        }
        return out;
    }

    private static boolean listed(List<Pattern> patterns, String name) {
        return patterns.stream().anyMatch(p -> p.matcher(name).matches());
    }

    @Test
    void holdsNoThaumcraftClassesOfItsOwn() throws IOException {
        try (var jar = new JarFile(System.getProperty("tc6ApiJar"))) {
            var foreign = jar.stream().map(e -> e.getName())
                    .filter(n -> n.startsWith("thaumcraft/") && n.endsWith(".class") && !OWN.contains(n.replaceAll("\\$.*\\.class$", ".class")))
                    .toList();
            assertTrue(foreign.isEmpty(), "Thaumcraft 6 classes come from the user's jar at launch, not from this jar: " + foreign);
            assertNull(jar.getEntry("assets/thaumcraft/lang/LICENSE"));
        }
    }

    @Test
    void everyTypeAddonsNeedIsOwnOrListedAndInTheUsersJar() throws IOException {
        try (var jar = new JarFile(System.getProperty("tc6ApiJar")); var tc6 = new JarFile(System.getProperty("translatedTc6Jar"))) {
            List<Pattern> patterns = patterns(jar);
            for (String entry : REQUIRED_ADDON_TYPES) {
                if (jar.getEntry(entry) != null) continue;
                assertTrue(listed(patterns, entry), "neither in the provider nor in its list: " + entry);
                assertNotNull(tc6.getEntry(entry), "listed but not in the translated Thaumcraft 6 jar: " + entry);
            }
        }
    }

    @Test
    void doesNotTakeTheReplacedThaumcraftGameEntrypoint() throws IOException {
        try (var jar = new JarFile(System.getProperty("tc6ApiJar"))) {
            List<Pattern> patterns = patterns(jar);
            assertFalse(listed(patterns, "thaumcraft/Thaumcraft.class"));
            assertFalse(listed(patterns, "thaumcraft/common/config/ConfigEntities.class"));
            assertFalse(listed(patterns, "thaumcraft/common/lib/network/PacketHandler.class"),
                    "Do not install TC6's full packet channel registrations beside Thaumaturge");
        }
    }
}
