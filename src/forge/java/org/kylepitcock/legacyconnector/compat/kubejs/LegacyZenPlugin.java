package org.kylepitcock.legacyconnector.compat.kubejs;

import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.bindings.event.ServerEvents;
import dev.latvian.mods.kubejs.client.LangEventJS;
import dev.latvian.mods.kubejs.recipe.RecipeJS;
import dev.latvian.mods.kubejs.recipe.RecipesEventJS;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import dev.latvian.mods.kubejs.script.ScriptFile;
import dev.latvian.mods.kubejs.script.ScriptFileInfo;
import dev.latvian.mods.kubejs.script.ScriptManager;
import dev.latvian.mods.kubejs.script.ScriptPack;
import dev.latvian.mods.kubejs.script.ScriptPackInfo;
import dev.latvian.mods.kubejs.script.ScriptSource;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.kubejs.script.data.DataPackEventJS;
import dev.latvian.mods.kubejs.server.KubeJSReloadListener;
import dev.latvian.mods.kubejs.server.tag.TagEventJS;
import dev.latvian.mods.kubejs.util.ClassFilter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.kylepitcock.legacyconnector.core.scripts.LegacyScripts;
import org.kylepitcock.legacyconnector.core.scripts.ScriptEntityDrops;
import org.kylepitcock.legacyconnector.core.scripts.ScriptFunctions;
import org.kylepitcock.legacyconnector.core.scripts.ScriptItemProperties;
import org.kylepitcock.legacyconnector.core.scripts.ScriptTooltips;
import org.kylepitcock.legacyconnector.core.scripts.ScriptRecipeJson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Legacy ZenScript on KubeJS (registered in {@code kubejs.plugins.txt}, so only KubeJS ever loads this class). On each server script load
 * the MineTweaker 3 / CraftTweaker 4 files of {@code legacy-scripts/1.7.10} and {@code legacy-scripts/1.12.2} are translated
 * ({@code zen/ZenTranslator}) into {@code .legacyconnector/kubejs/<version>/} and loaded as server scripts with the {@code LegacyZen}
 * binding; after loading they run in CraftTweaker's order ({@link LegacyZen#runAll}). Their recipe changes go through KubeJS's recipe
 * event, ore dictionary edits through its item tag event, loot through its data pack event and furnace fuels through Forge's fuel event. Switch:
 * {@code scripts.kubejs} (on); off, or without KubeJS, the data path ({@code core/scripts/LegacyScripts}) reads the files as before.
 */
public final class LegacyZenPlugin extends KubeJSPlugin {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/ZenScript");
    static final String NS = "legacyconnector";

    /** The runtime of the current server script load. */
    private static volatile LegacyZen current;
    /** The runtime of the startup script load: its quiet pass reads the item properties (ScriptItemProperties). */
    private static volatile LegacyZen startup;
    private static volatile ZenChanges changes = new ZenChanges();

    private static boolean enabled() {
        return LegacyScripts.kubeJsRunsZenScript();
    }

    @Override
    public void registerClasses(ScriptType type, ClassFilter filter) {
        filter.allow("org.kylepitcock.legacyconnector.compat.kubejs");
    }

    /** Fuels of the last run on this side: burn ticks by item id or {@code #tag} (0: no fuel). */
    private static volatile Map<String, Integer> fuels = Map.of();

    @Override
    public void init() {
        MinecraftForge.EVENT_BUS.addListener(LegacyZenPlugin::onFuel);
    }

    /** KubeJS 6 asks for bindings between listing the scripts and running them: the translated files join the list here. */
    @Override
    public void registerBindings(BindingsEvent event) {
        if (!enabled()) return;
        ScriptManager manager = event.manager;
        if (event.getType() == ScriptType.STARTUP) {
            // the same files as startup scripts: they only register their bodies here; ScriptItemProperties runs them quietly once
            // loading is complete, for the item properties CraftTweaker set at startup
            event.add("LegacyZen", startup = new LegacyZen(new GameZenHost()));
            loadTranslated(manager, false);
        } else if (event.getType() == ScriptType.SERVER) {
            event.add("LegacyZen", current = new LegacyZen(new GameZenHost()));
            loadTranslated(manager, true);
            // the first event after the scripts ran, and the last one that still takes data files
            ServerEvents.HIGH_DATA.listenJava(ScriptType.SERVER, null, e -> {
                afterServerScripts(manager);
                applyLoot((DataPackEventJS) e, changes);
                return null;
            });
            ServerEvents.RECIPES.listenJava(ScriptType.SERVER, null, e -> {
                applyRecipes((RecipesEventJS) e, changes);
                return null;
            });
            ServerEvents.TAGS.listenJava(ScriptType.SERVER, Registries.ITEM, e -> {
                applyTags((TagEventJS) e, changes);
                return null;
            });
        }
    }

    private static void loadTranslated(ScriptManager manager, boolean log) {
        Path game = FMLPaths.GAMEDIR.get();
        Path out = game.resolve(".legacyconnector").resolve("kubejs");
        List<String> versions = new ArrayList<>(List.of("1.7.10"));
        if (!LegacyScripts.originalCraftTweaker4Runs()) versions.add("1.12.2");
        try {
            var report = ZenScriptFiles.translate(game.resolve("legacy-scripts"), out, versions);
            if (report.files() == 0) return;
            if (log) LOG.info("Legacy ZenScript: {} file(s), {} translated now ({} diagnostic(s)), loaded as KubeJS server scripts from {}",
                    report.files(), report.translated(), report.diagnostics(), game.relativize(out));
            ScriptPack pack = new ScriptPack(manager, new ScriptPackInfo(NS, ""));
            for (Path file : report.outputs()) {
                ScriptFileInfo info = new ScriptFileInfo(pack.info, out.relativize(file).toString().replace('\\', '/'));
                ScriptSource source = (ScriptSource.FromPath) i -> out.resolve(i.file);
                info.preload(source);
                pack.info.scripts.add(info);
                pack.scripts.add(new ScriptFile(pack, info, source));
            }
            manager.packs.put(NS, pack);
        } catch (Throwable e) {
            LOG.error("Legacy ZenScript could not be translated for KubeJS", e);
        }
    }

    /** The startup scripts' quiet run (both sides), or null without legacy scripts. */
    private static volatile java.util.function.Supplier<ZenChanges> startupRun;

    /**
     * {@code game.setLocalization}: entries of KubeJS's generated client language files, which sit above the mods' own resources. CraftTweaker
     * wrote the loaded language table; a language change reloads the resources, so an entry for "the language in use" follows it.
     */
    @Override
    public void generateLang(LangEventJS event) {
        var run = startupRun;
        if (run == null) return;
        try {
            var entries = run.get().languages;
            if (!entries.isEmpty()) ZenLangClient.add(event, entries);
        } catch (RuntimeException | LinkageError e) {
            LOG.error("Legacy ZenScript language entries could not be generated", e);
        }
    }

    /** After the startup scripts were loaded. */
    @Override
    public void initStartup() {
        LegacyZen zen = startup;
        if (zen == null || zen.registered() == 0) return;
        ScriptManager manager = ScriptType.STARTUP.manager.get();
        // one quiet run per game, asked by whichever comes first: the item properties (ScriptItemProperties) or the client's generated
        // language entries (a resource reload)
        java.util.function.Supplier<ZenChanges> run = com.google.common.base.Suppliers.memoize(() -> {
            ZenChanges quiet = zen.runQuiet(manager.context);
            applyLegacyProperties(quiet);
            fuels = Map.copyOf(quiet.fuels); // a client of another server keeps these: 1.20.1 sends no fuels
            // a client's own run of the scripts: its functions draw the script tooltips and test script ingredients on this side
            if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient())
                ScriptFunctions.client(quiet.functions.isEmpty() ? null : new ZenFunctions(zen, quiet.functions, () -> manager.context));
            return quiet;
        });
        startupRun = run;
        ScriptItemProperties.source(() -> properties(zen, run.get()));
    }

    private static void afterServerScripts(ScriptManager manager) {
        LegacyZen zen = current;
        ZenChanges result = zen.registered() == 0 ? new ZenChanges() : zen.runAll(manager.context);
        changes = result;
        fuels = Map.copyOf(result.fuels);
        if (zen.registered() > 0) {
            LOG.info("Legacy ZenScript run: {}", result.summary());
            if (!result.unresolved.isEmpty()) LOG.info("Legacy ZenScript members not available: {}", result.unresolved);
            if (!result.losses.isEmpty()) LOG.info("Legacy ZenScript parts a modern recipe cannot hold: {}", result.losses);
            result.skipped.forEach((file, why) -> LOG.info("Legacy ZenScript {} skipped: {}", file, why));
            if (!result.properties.isEmpty())
                LOG.info("Legacy ZenScript: {} item propert(ies) set, applied at startup ({} applied this launch)",
                        result.properties.size(), ScriptItemProperties.applied().size());
        }
        ScriptTooltips.set(result.tooltipEntries());
        ScriptEntityDrops.set(result.dropChanges());
        applyLegacyProperties(result);
        ScriptFunctions.server(result.functions.isEmpty() ? null : new ZenFunctions(zen, result.functions, () -> manager.context));
        if (!result.functions.isEmpty()) LOG.info("Legacy ZenScript: {} script function(s) kept for crafting, tooltips and drops", result.functions.size());
    }

    private static void applyRecipes(RecipesEventJS event, ZenChanges c) {
        ScriptRecipeJson.Removals removals = c.removals;
        int removed = 0;
        if (!removals.isEmpty()) {
            java.util.function.Function<ResourceLocation, List<String>> tagItems = itemTags();
            for (RecipeJS recipe : event.originalRecipes.values()) {
                if (recipe.removed || recipe.id == null) continue;
                var json = recipe.json != null ? recipe.json : recipe.originalJson;
                if (ScriptRecipeJson.removes(removals, recipe.id, json, tagItems, LegacyZenPlugin::sameResult)) {
                    recipe.remove();
                    removed++;
                }
            }
        }
        int added = 0;
        for (ZenChanges.Recipe r : c.recipes.values()) {
            try {
                event.custom(r.json().deepCopy()).id(new ResourceLocation(NS, "scripts/" + r.path()));
                added++;
            } catch (RuntimeException e) {
                LOG.warn("legacy-scripts/{}: recipe {} not added: {}", r.file(), r.path(), e.toString());
            }
        }
        if (added + removed > 0) LOG.info("Legacy ZenScript recipes: {} added, {} removed", added, removed);
    }

    /** Exact removals compare stacks, not JSON (the count aside); a result that does not read is compared as JSON. */
    private static boolean sameResult(JsonObject script, JsonObject recipe) {
        try {
            return ItemStack.isSameItemSameTags(net.minecraftforge.common.crafting.CraftingHelper.getItemStack(script, true),
                    net.minecraftforge.common.crafting.CraftingHelper.getItemStack(recipe, true));
        } catch (RuntimeException e) {
            return ScriptRecipeJson.SAME_COMPONENTS.test(script, recipe);
        }
    }

    /** This reload's item tags, in each tag's order, for the removal filters' first items. */
    private static java.util.function.Function<ResourceLocation, List<String>> itemTags() {
        if (!(KubeJSReloadListener.recipeContext instanceof ICondition.IContext context)) return tag -> List.of();
        var tags = context.getAllTags(Registries.ITEM);
        return tag -> {
            List<String> out = new ArrayList<>();
            for (var h : tags.getOrDefault(tag, List.of())) h.unwrapKey().ifPresent(k -> out.add(k.location().toString()));
            return out;
        };
    }

    private static void applyTags(TagEventJS event, ZenChanges c) {
        for (Map.Entry<String, Set<String>> e : c.tagAdds.entrySet()) {
            event.add(new ResourceLocation(e.getKey()), e.getValue().toArray());
        }
        for (Map.Entry<String, Set<String>> e : c.tagRemoves.entrySet()) {
            event.remove(new ResourceLocation(e.getKey()), e.getValue().toArray());
        }
    }

    /** The item properties of a startup pass, with modern ids. */
    /** Block and fluid properties of legacy-hosted blocks and fluids, set on the legacy objects (each run sets them again). */
    static void applyLegacyProperties(ZenChanges c) {
        int set = 0;
        for (ZenChanges.LegacyProperty p : c.legacyProperties) {
            Object v = Z.norm(p.value());
            if (!(v instanceof Number n)) continue;
            boolean done = p.kind().equals("block")
                    ? org.kylepitcock.legacyconnector.core.scripts.ScriptLegacyProperties.setHardness(p.version(), p.name(), n.floatValue())
                    : org.kylepitcock.legacyconnector.core.scripts.ScriptLegacyProperties.setFluid(p.version(), p.name(), p.property(), Math.round(n.floatValue()));
            if (done) set++;
        }
        if (set > 0) LOG.info("Legacy ZenScript: {} block and fluid propert(ies) set on legacy-hosted blocks and fluids", set);
    }

    static List<ScriptItemProperties.Property> properties(LegacyZen zen, ZenChanges c) {
        List<ScriptItemProperties.Property> out = new ArrayList<>();
        for (ZenChanges.Property p : c.properties) {
            String id = zen.host().modernItemId(p.version(), p.name(), p.meta());
            if (id == null) continue;
            Object v = Z.norm(p.value());
            out.add(new ScriptItemProperties.Property(id, p.version(), p.name(), p.property(), v instanceof Number ? v : v == null ? null : Z.str(v)));
        }
        return out;
    }

    private static void applyLoot(DataPackEventJS event, ZenChanges c) {
        Map<String, JsonObject> modifiers = c.lootModifiers();
        if (modifiers.isEmpty()) return;
        JsonArray entries = new JsonArray();
        modifiers.forEach((path, json) -> {
            event.addJson(new ResourceLocation(NS, "loot_modifiers/" + path), json);
            entries.add(NS + ":" + path);
        });
        JsonObject global = new JsonObject();
        global.addProperty("replace", false);
        global.add("entries", entries);
        event.addJson(new ResourceLocation("forge", "loot_modifiers/global_loot_modifiers"), global);
    }

    /** Furnace fuels scripts set; the item's own entry goes before its tags. */
    private static void onFuel(FurnaceFuelBurnTimeEvent event) {
        Map<String, Integer> set = fuels;
        if (set.isEmpty()) return;
        var holder = event.getItemStack().getItemHolder();
        Integer ticks = holder.unwrapKey().map(k -> set.get(k.location().toString())).orElse(null);
        if (ticks == null) ticks = holder.tags().map(t -> set.get("#" + t.location())).filter(java.util.Objects::nonNull).findFirst().orElse(null);
        if (ticks != null) event.setBurnTime(Math.max(0, ticks));
    }
}
