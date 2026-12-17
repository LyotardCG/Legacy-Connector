package org.kylepitcock.legacyconnector.compat.thaumaturge;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategoryList;
import thaumcraft.api.research.ResearchItem;

/**
 * Thaumcraft 4's research tree as add-ons see it. TC4's own research never runs (Thaumaturge's book is the real one), but add-ons attach theirs
 * to TC4's categories and entries ({@code ResearchCategories.getResearch("WANDS")} then {@code .parents}): the six TC4 categories are registered
 * and a lookup of a TC4 research key (names in {@code thaumcraft4-research-keys.txt}) that nothing registered yields an empty placeholder entry.
 */
final class Tc4Research {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Thaumcraft4");
    private static final String[] CATEGORIES = {"BASICS", "THAUMATURGY", "ALCHEMY", "ARTIFICE", "GOLEMANCY", "ELDRITCH"};

    private Tc4Research() {}

    @SuppressWarnings("serial")
    private static final class Lazy extends Hashtable<String, ResearchItem> {
        private final String category;
        private final Set<String> known;

        Lazy(String category, Set<String> known) {
            this.category = category;
            this.known = known;
        }

        @Override
        public synchronized ResearchItem get(Object key) {
            ResearchItem item = super.get(key);
            if (item == null && key instanceof String k && known.contains(k)) {
                item = new ResearchItem(k, category);
                super.put(k, item);
            }
            return item;
        }
    }

    static void apply() {
        Set<String> known = new HashSet<>();
        try (InputStream in = Tc4Research.class.getResourceAsStream("/legacyconnector/thaumcraft4-research-keys.txt")) {
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String line; (line = r.readLine()) != null; ) if (!line.isBlank() && !line.startsWith("#")) known.add(line.trim());
            }
            int made = 0;
            for (String c : CATEGORIES) {
                if (ResearchCategories.getResearchList(c) == null) {
                    ResearchCategories.registerCategory(c, new ResourceLocation("thaumcraft", "textures/research/r_" + c.toLowerCase() + ".png"),
                            new ResourceLocation("thaumcraft", "textures/gui/gui_researchback.png"));
                    made++;
                }
                ResearchCategoryList list = ResearchCategories.getResearchList(c);
                Hashtable<String, ResearchItem> lazy = new Lazy(c, known);
                lazy.putAll(list.research);
                list.research = lazy;
            }
            LOG.info("Thaumcraft 4 research: {} categories registered, {} research keys of TC4 answer add-on lookups", made, known.size());
        } catch (Exception | LinkageError e) {
            LOG.warn("Thaumcraft 4 research: categories not prepared: {}", e.toString());
        }
    }
}
