package org.kylebeep.legacyconnector.compat.enderio;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.kylebeep.legacyconnector.core.crossversion.CrossImc;
import org.kylebeep.legacyconnector.core.crossversion.VersionBridges;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CrossVersion1122;
import org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge;
import org.kylebeep.legacyconnector.v1_7_10.bridge.ItemBridge;
import org.kylebeep.legacyconnector.v1_7_10.bridge.VersionBridges1710;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/**
 * Compat label, keyed by mod id {@code EnderIO}; remove this class, {@link EnderIOFills1710} and {@code legacyconnector/compat/enderio}
 * (with its {@code include} row in {@code cross-fills.tsv}) to drop it. A declared version bridge ({@link VersionBridges}): a hosted
 * EnderIO 1.12.2 answers 1.7.10 add-ons when the pack has no 1.7.10 EnderIO (Simply Jetpacks: Dark Soularium in the alloy smelter, the flight
 * control unit in the soul binder). The generic part (EnderIO counts as loaded for 1.7.10 mods, its old names are 1.7.10 items bound to the
 * 1.12.2 ones, the ore dictionary across versions) is core; this class holds only what is EnderIO's own:
 * <ul>
 * <li>the 1.7.10 item and block names and metas and the 1.12.2 items they became (1.7.10 {@code itemMaterial:5}, the pulsating crystal, is
 *     1.12.2 {@code enderio:item_material:14});</li>
 * <li>1.7.10's IMC recipe formats, which 1.12.2 EnderIO no longer reads: {@code recipe:alloysmelter}, {@code recipe:sagmill},
 *     {@code recipe:vat}, {@code recipe:enchanter} and {@code recipe:slicensplice} (XML) and {@code recipe:soulbinder} (NBT) are rewritten as
 *     1.12.2 recipe XML and sent to it as {@code recipe:xml}, which its own recipe loader reads (its machines and JEI then show them like its
 *     own). An enchanter recipe is named as EnderIO names its own ({@code Enchanter: <enchantment>}), so it replaces the recipe for that
 *     enchantment, as 1.7.10's merge did.</li>
 * <li>the powered spawner's blacklist and cost multipliers, which 1.12.2 keeps in its entity data registry (filled from its spawner recipe
 *     file inside its IMC handler): set there once that handler has run, keeping the other settings of each entity; the soul vial blacklist
 *     goes as 1.12.2's own message ({@code soulVial:blacklist:add} with the entity's registry name).</li>
 * </ul>
 * Other keys go through as they are (1.12.2 still reads {@code teleport:blacklist:add}, {@code redstone:connectable:add}, the painter lists and
 * {@code fluidFuel:add} / {@code fluidCoolant:add} with the same values). Not carried over (logged): a recipe group's {@code enabled="false"} (it
 * removed EnderIO's own recipes in 1.7.10), a slice'n'splice recipe with an empty slot (1.12.2's needs all six), and an enchantment 1.12.2 has
 * none of (a 1.7.10 mod's enchantment that no 1.12.2 enchantment shares the name of).
 */
public final class EnderIO1710On1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/EnderIO1710On1122");
    private static final String LEGACY_ID = "EnderIO";
    private static final String HOST_ID = "enderio";

    /**
     * Names with nothing behind them in 1.12.2, left out: {@code blockHyperCube}, {@code blockEnderRail}, {@code itemFusedQuartzFrame},
     * {@code itemGasConduit}, and the technical blocks {@code blockEnderIo} and {@code blockConduitFacade}.
     *
     * <p>1.7.10 item name to the 1.12.2 targets of each 1.7.10 meta ("path:meta|path:meta", namespace enderio).
     */
    private static final Map<String, String[]> ITEMS = new LinkedHashMap<>();
    /** 1.7.10 block name to the 1.12.2 targets of each 1.7.10 meta, as for {@link #ITEMS} (the 1.12.2 block's item). */
    private static final Map<String, String[]> BLOCKS = new LinkedHashMap<>();

    private static void item(String legacy, String... byMeta) {
        ITEMS.put(legacy, byMeta);
    }

    private static void block(String legacy, String... byMeta) {
        BLOCKS.put(legacy, byMeta);
    }

    static {
        // the alloys keep their order (1.7.10 phasedGold and phasedIron are 1.12.2's vibrant alloy and pulsating iron)
        item("itemAlloy", "item_alloy_ingot:0", "item_alloy_ingot:1", "item_alloy_ingot:2", "item_alloy_ingot:3", "item_alloy_ingot:4",
                "item_alloy_ingot:5", "item_alloy_ingot:6", "item_alloy_ingot:7");
        block("blockIngotStorage", "block_alloy:0", "block_alloy:1", "block_alloy:2", "block_alloy:3", "block_alloy:4", "block_alloy:5",
                "block_alloy:6", "block_alloy:7");
        // 1.7.10 Material: silicon, conduit binder, binder composite, pulsating and vibrant nuggets, pulsating and vibrant crystals, dark grinding
        // ball, ender, attractor and weather crystals (1.12.2: item_material by its Material ordinal, nuggets and balls by alloy)
        item("itemMaterial", "item_material:5", "item_material:4", "item_material:22", "item_alloy_nugget:5", "item_alloy_nugget:2",
                "item_material:14", "item_material:15", "item_alloy_ball:6", "item_material:16", "item_material:17", "item_material:18");
        // machine chassis, basic gear (1.12.2's stone compound gear has its recipe)
        item("itemMachinePart", "item_material:1", "item_material:10");
        item("itemBasicCapacitor", "item_basic_capacitor:0", "item_basic_capacitor:1", "item_basic_capacitor:2");
        // zombie electrode, zombie controller, frankenzombie, ender resonator, sentient ender, skeletal contractor
        item("itemFrankenSkull", "item_material:40", "item_material:41", "item_material:42", "item_material:43", "item_material:44",
                "item_material:45");
        item("itemGliderWing", "item_material:6", "item_material:7");
        item("itemPowerConduit", "item_power_conduit:0", "item_power_conduit:1|item_power_conduit_enhanced:0",
                "item_power_conduit:2|item_power_conduit_ender:0");
        // 1.7.10's plain and switch conduits are gone: every redstone conduit is the insulated one
        item("itemRedstoneConduit", "item_redstone_conduit:0|item_redstone_conduit_insulated:0", "item_redstone_conduit:0|item_redstone_conduit_insulated:0",
                "item_redstone_conduit:0|item_redstone_conduit_insulated:0");
        item("itemLiquidConduit", "item_liquid_conduit:0", "item_liquid_conduit:1|item_liquid_conduit_advanced:0",
                "item_liquid_conduit:2|item_liquid_conduit_ender:0");
        item("itemItemConduit", "item_item_conduit:0");
        item("itemMEConduit", "item_me_conduit:0", "item_me_conduit:1|item_me_conduit_dense:0");
        item("itemOCConduit", "item_oc_conduit:0");
        item("itemConduitFacade", "item_conduit_facade:0", "item_conduit_facade:1");
        item("itemConduitProbe", "item_conduit_probe:0");
        item("itemYetaWrench", "item_yeta_wrench:0");
        item("itemSoulVessel", "item_soul_vial:0");
        item("itemTravelStaff", "item_travel_staff:0");
        item("itemMagnet", "item_magnet:0");
        // coal, iron, gold, copper, tin, ender pearl and obsidian powder with enderium base in between, flour
        item("itemPowderIngot", "item_material:23", "item_material:24", "item_material:25", "item_material:26", "item_material:27",
                "item_material:28", "item_material:39", "item_material:29", "item_material:21");
        item("itemBasicFilterUpgrade", "item_basic_item_filter:0", "item_advanced_item_filter:0");
        item("itemExistingItemFilter", "item_existing_item_filter:0");
        item("itemModItemFilter", "item_mod_item_filter:0");
        item("itemPowerItemFilter", "item_power_item_filter:0");
        item("itemExtractSpeedUpgrade", "item_extract_speed_upgrade:0", "item_extract_speed_downgrade:0");
        // its one subtype, the remote awareness upgrade, is a material in 1.12.2
        item("itemFunctionUpgrade", "item_material:64");
        item("itemBrokenSpawner", "item_broken_spawner:0");
        item("itemCoordSelector", "item_coord_selector:0");
        item("itemEnderFood", "item_ender_food:0");
        item("itemEnderface", "item_enderface:0");
        item("itemXpTransfer", "item_xp_transfer:0");
        // 1.7.10 registered these under their unlocalized names
        item("item.darkSteel_helmet", "item_dark_steel_helmet:0");
        item("item.darkSteel_chestplate", "item_dark_steel_chestplate:0");
        item("item.darkSteel_leggings", "item_dark_steel_leggings:0");
        item("item.darkSteel_boots", "item_dark_steel_boots:0");
        item("item.darkSteel_sword", "item_dark_steel_sword:0");
        item("item.darkSteel_pickaxe", "item_dark_steel_pickaxe:0");
        item("item.darkSteel_axe", "item_dark_steel_axe:0");
        item("item.darkSteel_shears", "item_dark_steel_shears:0");
        // the fluids kept their names; 1.12.2 has filled buckets of its own kind for them, and blocks without items
        for (String fluid : new String[] {"nutrient_distillation", "hootch", "rocket_fuel", "fire_water", "liquid_sunshine", "cloud_seed",
                "cloud_seed_concentrated"}) {
            String legacy = Character.toUpperCase(fluid.charAt(0)) + fluid.substring(1);
            item("bucket" + legacy, "=enderio:" + fluid + "_bucket");
            block("block" + legacy, "=enderio:block_fluid_" + fluid);
        }
        // a fluid without a block of its own: its bucket goes under the layer's namespace (FluidBridge1122)
        item("bucketXpjuice", "=legacyconnector:xpjuice_bucket|=legacyconnector:f1122_legacyconnector_xpjuice_bucket");
        block("blockCapBank", "block_cap_bank:0", "block_cap_bank:1", "block_cap_bank:2", "block_cap_bank:3");
        // the old single-block bank of 1.7.10 is the activated bank's tier
        block("blockCapacitorBank", "block_cap_bank:2");
        block("blockDarkIronBars", "block_dark_iron_bars:0");
        block("blockReinforcedObsidian", "block_reinforced_obsidian:0");
        block("blockAlloySmelter", "block_alloy_smelter:0");
        block("blockSagMill", "block_sag_mill:0");
        block("blockSoulBinder", "block_soul_binder:0");
        block("blockVat", "block_vat:0");
        block("blockPainter", "block_painter:0");
        block("blockEnchanter", "block_enchanter:0");
        block("blockSliceAndSplice", "block_slice_and_splice:0");
        block("blockTank", "block_tank:0", "block_tank:1");
        block("blockReservoir", "block_reservoir:0");
        block("blockTravelAnchor", "block_travel_anchor:0");
        block("blockCombustionGenerator", "block_combustion_generator:0");
        block("blockStirlingGenerator", "block_simple_stirling_generator:0|block_stirling_generator:0");
        block("blockZombieGenerator", "block_zombie_generator:0");
        block("blockSolarPanel", "block_solar_panel:0", "block_solar_panel:1", "block_solar_panel:2");
        block("blockDarkSteelAnvil", "block_dark_steel_anvil:0", "block_dark_steel_anvil:1", "block_dark_steel_anvil:2");
        // plain and silent; 1.12.2 has one block for every painted pressure plate
        block("blockDarkSteelPressurePlate", "block_painted_pressure_plate:8", "block_painted_pressure_plate:9");
        block("blockDarkSteelLadder", "block_dark_steel_ladder:0");
        block("blockExperienceObelisk", "block_experience_obelisk:0");
        block("blockWeatherObelisk", "block_weather_obelisk:0");
        block("blockInhibitorObelisk", "block_inhibitor_obelisk:0");
        block("blockAttractor", "block_attractor_obelisk:0");
        block("blockPoweredSpawner", "block_powered_spawner:0");
        block("blockVacuumChest", "block_vacuum_chest:0");
        block("blockKillerJoe", "block_killer_joe:0");
        block("blockTransceiver", "block_transceiver:0");
        block("blockBuffer", "block_buffer:0", "block_buffer:1", "block_buffer:2", "block_buffer:3");
        block("blockFarmStation", "block_farm_station:0");
        block("blockWirelessCharger", "block_wireless_charger:0");
        block("blockTelePad", "block_tele_pad:0");
        block("blockCrafter", "block_crafter:0");
        // powered, plain and wireless, each with its inverted one
        block("blockElectricLight", "block_electric_light:0", "block_electric_light:1", "block_electric_light:2", "block_electric_light:3",
                "block_electric_light:4", "block_electric_light:5");
        block("blockLightNode", "=enderio:block_light_node");
        block("blockConduitBundle", "=enderio:block_conduit_bundle");
        block("blockInventoryPanel", "block_inventory_panel:0");
        block("blockSpawnGuard", "block_aversion_obelisk:0");
        block("blockPaintedFence", "block_painted_fence:0");
        block("blockPaintedFenceGate", "block_painted_fence_gate:0");
        block("blockPaintedWall", "block_painted_wall:0");
        block("blockPaintedStair", "block_painted_stair:0");
        block("blockPaintedSlab", "block_painted_slab:0");
        block("blockPaintedDoubleSlab", "=enderio:block_painted_double_slab");
        block("blockPaintedGlowstone", "block_painted_glowstone:0");
        block("blockPaintedCarpet", "block_painted_carpet:0");
        block("blockPowerMonitor", "block_power_monitor:0");
        // plain, reanimated and tormented
        block("blockEndermanSkull", "block_enderman_skull:0", "block_enderman_skull:1", "block_enderman_skull:2");
        block("blockFusedQuartz", "block_fused_quartz:0", "block_fused_glass:0", "block_enlightened_fused_quartz:0", "block_enlightened_fused_glass:0",
                "block_dark_fused_quartz:0", "block_dark_fused_glass:0");
    }

    /** The names are those of the last 1.7.10 release, whose name and version the 1.7.10 mod list shows. */
    static final VersionBridges.Bridge BRIDGE =
            new VersionBridges.Bridge("1.7.10", LEGACY_ID, "Ender IO", "1.7.10-2.3.0.429_beta", "1.12.2", HOST_ID, ITEMS, BLOCKS);

    private static final AtomicInteger SERIAL = new AtomicInteger();

    private EnderIO1710On1122() {}

    /** At start-up: the bridge is declared, and 1.7.10 mods' messages to EnderIO go through {@link #translate}. */
    public static void register() {
        VersionBridges.Bridge bridge = BRIDGE;
        VersionBridges.declare(bridge);
        CrossImc.registerTranslator("1.7.10", "1.12.2", HOST_ID, (key, value, sender) -> VersionBridges.active(bridge) && translate(key, value, sender));
    }

    // ---- names ----

    /** A 1.7.10 stack as the 1.12.2 name EnderIO's recipe XML reads ({@code item:namespace:path:meta}), or null. */
    private static String name(legacyconnector.v1_7_10.net.minecraft.item.ItemStack legacy) {
        if (legacy == null || legacy.getItem() == null) return null;
        String bridged = VersionBridges1710.hostedName(legacy.getItem(), legacy.getItemDamage());
        if (bridged != null) return "item:" + bridged;
        if (VersionBridges1710.isBridged(legacy.getItem())) return null;
        String name = CrossVersion1122.itemName(legacy.mcc$modern());
        return name == null ? null : "item:" + name;
    }

    /** One {@code <itemStack modID itemName itemMeta | oreDictionary>} of 1.7.10's recipe XML as a 1.12.2 name, or null. */
    private static String name(Element stack) {
        String ore = stack.getAttribute("oreDictionary");
        if (!ore.isEmpty()) return "oredict:" + ore;
        String mod = stack.getAttribute("modID"), item = stack.getAttribute("itemName");
        if (mod.isEmpty() || item.isEmpty()) return null;
        int meta = intAttr(stack, "itemMeta", 0);
        if (mod.equalsIgnoreCase(LEGACY_ID)) {
            String bridged = VersionBridges1710.hostedName(LEGACY_ID, item, meta);
            return bridged == null ? null : "item:" + bridged;
        }
        var found = ItemBridge.byName(mod + ":" + item);
        if (found == null) {
            var block = BlockBridge.byName(mod + ":" + item);
            if (block != null) found = legacyconnector.v1_7_10.net.minecraft.item.Item.getItemFromBlock(block);
        }
        return found == null ? null : name(new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(found, 1, meta));
    }

    // ---- IMC ----

    private static boolean translate(String key, Object value, String sender) {
        switch (key) {
            case "recipe:alloysmelter", "recipe:sagmill", "recipe:vat" -> {
                if (!(value instanceof String xml)) return false;
                String out = fromXml(key, xml, sender);
                if (out != null) send(out, sender);
                return true;
            }
            case "recipe:soulbinder" -> {
                if (!(value instanceof legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound nbt)) return false;
                String out = fromSoulBinder(nbt, sender);
                if (out != null) send(out, sender);
                return true;
            }
            case "recipe:enchanter" -> {
                if (!(value instanceof String xml)) return false;
                // the enchantments are looked up in 1.12.2's registry, complete when EnderIO's IMC is delivered; a sender's messages go as one
                // batch, a later recipe for an enchantment replacing an earlier one as 1.7.10's merge did (1.12.2 refuses a sender's
                // duplicate names)
                boolean first;
                synchronized (ENCHANTER) {
                    first = ENCHANTER.isEmpty();
                    ENCHANTER.computeIfAbsent(sender, k -> new ArrayList<>()).add(xml);
                }
                if (first) CrossImc.beforeImc("1.12.2", HOST_ID, EnderIO1710On1122::sendEnchanter);
                return true;
            }
            case "recipe:slicensplice" -> {
                if (!(value instanceof String xml)) return false;
                String out = fromXml(key, xml, sender);
                if (out != null) send(out, sender);
                return true;
            }
            case "soulVial:blacklist:add" -> {
                if (!(value instanceof String entity)) return false;
                CrossImc.beforeImc("1.12.2", HOST_ID, () -> CrossImc.deliver("1.12.2", HOST_ID, key,
                        new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation(entityId(entity)), sender));
                return true;
            }
            case "poweredSpawner:blacklist:add" -> {
                if (!(value instanceof String entity)) return false;
                // 1.12.2 fills its entity data from its spawner file in its IMC handler: an entry added after that is kept
                CrossImc.afterImc("1.12.2", HOST_ID, () -> spawnerData(sender, entity, "addToBlacklistSpawning", null));
                return true;
            }
            case "poweredSpawner:costMultiplier" -> {
                if (!(value instanceof legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound nbt)) return false;
                if (!nbt.hasKey("entityName") || !nbt.hasKey("costMultiplier")) return true; // 1.7.10 ignored it too
                String entity = nbt.getString("entityName");
                double cost = nbt.getDouble("costMultiplier");
                if (cost <= 0) return true; // 1.7.10 ignored it too
                CrossImc.afterImc("1.12.2", HOST_ID, () -> spawnerData(sender, entity, "addEntityCost", cost));
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /** 1.7.10 enchanter messages waiting for EnderIO 1.12.2's IMC, by sender. */
    private static final Map<String, List<String>> ENCHANTER = new LinkedHashMap<>();

    private static void sendEnchanter() {
        Map<String, List<String>> all;
        synchronized (ENCHANTER) {
            all = new LinkedHashMap<>(ENCHANTER);
            ENCHANTER.clear();
        }
        for (var e : all.entrySet()) {
            Map<String, String> recipes = new LinkedHashMap<>();
            for (String xml : e.getValue()) recipes.putAll(fromEnchanter(xml, e.getKey()));
            if (!recipes.isEmpty()) send(String.join("", recipes.values()), e.getKey());
        }
    }

    /**
     * Sends recipe XML to EnderIO 1.12.2. The sender is labelled as the 1.7.10 mod: 1.12.2 EnderIO groups IMC recipes by sender and refuses
     * two recipes of one name inside a group, and the same mod in its 1.12.2 release (EnderCore) sends its own recipe for the same enchantment;
     * across groups a later one replaces the other.
     */
    private static void send(String recipes, String sender) {
        String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<enderio:recipes xmlns:enderio=\"http://enderio.com/recipes\">\n" + recipes
                + "</enderio:recipes>\n";
        if (!CrossImc.deliver("1.12.2", HOST_ID, "recipe:xml", xml, sender + " (1.7.10)")) LOG.warn("EnderIO 1.12.2 did not take the recipes from {}", sender);
        else LOG.debug("EnderIO 1.7.10 recipes from {} as 1.12.2 recipe XML:\n{}", sender, xml);
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** A 1.12.2 recipe element around {@code body}; not required, so an item 1.12.2 EnderIO cannot find skips it instead of stopping the game. */
    private static String recipe(String sender, String name, String body) {
        return "  <recipe name=\"" + esc("IMC " + sender + ": " + name + " #" + SERIAL.incrementAndGet()) + "\" required=\"false\">\n" + body + "  </recipe>\n";
    }

    private static int intAttr(Element e, String name, int fallback) {
        try {
            return e.hasAttribute(name) ? Integer.parseInt(e.getAttribute(name).trim()) : fallback;
        } catch (NumberFormatException x) {
            return fallback;
        }
    }

    private static float floatAttr(Element e, String name, float fallback) {
        try {
            return e.hasAttribute(name) ? Float.parseFloat(e.getAttribute(name).trim()) : fallback;
        } catch (NumberFormatException x) {
            return fallback;
        }
    }

    private static List<Element> children(Element parent, String tag) {
        List<Element> out = new ArrayList<>();
        if (parent == null) return out;
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element el && el.getTagName().equalsIgnoreCase(tag)) out.add(el);
        }
        return out;
    }

    private static Element child(Element parent, String tag) {
        List<Element> all = children(parent, tag);
        return all.isEmpty() ? null : all.get(0);
    }

    /** 1.7.10's alloy smelter, SAG mill or vat recipe XML ({@code <recipeGroup><recipe energyCost><input>...<output>...}) as 1.12.2 recipes. */
    private static Element parse(String key, String xml, String sender) {
        try {
            var factory = javax.xml.parsers.DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            return factory.newDocumentBuilder().parse(new java.io.ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))).getDocumentElement();
        } catch (Exception e) {
            LOG.warn("EnderIO 1.7.10 {} XML from {} could not be read: {}", key, sender, e.toString());
            return null;
        }
    }

    static String fromXml(String key, String xml, String sender) {
        Element root = parse(key, xml, sender);
        if (root == null) return null;
        List<Element> groups = root.getTagName().equalsIgnoreCase("recipeGroup") ? List.of(root) : children(root, "recipeGroup");
        StringBuilder out = new StringBuilder();
        int added = 0, disabled = 0;
        List<String> skipped = new ArrayList<>();
        for (Element group : groups) {
            if ("false".equalsIgnoreCase(group.getAttribute("enabled"))) {
                disabled += children(group, "recipe").size();
                continue;
            }
            for (Element recipe : children(group, "recipe")) {
                String body = switch (key) {
                    case "recipe:alloysmelter" -> alloying(recipe);
                    case "recipe:sagmill" -> sagmilling(recipe);
                    case "recipe:slicensplice" -> slicing(recipe);
                    default -> fermenting(recipe);
                };
                if (body == null) {
                    skipped.add(recipe.getAttribute("name"));
                    continue;
                }
                out.append(recipe(sender, group.getAttribute("name") + ": " + recipe.getAttribute("name"), body));
                added++;
            }
        }
        LOG.info("EnderIO 1.7.10 {} from {}: {} recipes sent to EnderIO 1.12.2 as recipe XML{}{}", key, sender, added,
                skipped.isEmpty() ? "" : "; not sent (an item that does not exist): " + skipped, disabled == 0 ? "" : "; " + disabled + " in disabled groups");
        return added == 0 ? null : out.toString();
    }

    private static String alloying(Element recipe) {
        Element in = child(recipe, "input"), out = child(recipe, "output");
        if (in == null || out == null) return null;
        List<Element> outs = children(out, "itemStack");
        if (outs.isEmpty()) return null;
        String output = name(outs.get(0));
        if (output == null) return null;
        StringBuilder b = new StringBuilder("    <alloying energy=\"" + intAttr(recipe, "energyCost", 5000) + "\" exp=\"" + floatAttr(outs.get(0), "exp", 0f) + "\">\n");
        int inputs = 0;
        for (Element s : children(in, "itemStack")) {
            String name = name(s);
            if (name == null) return null;
            b.append("      <input name=\"").append(esc(name)).append("\" amount=\"").append(intAttr(s, "number", 1)).append("\"/>\n");
            inputs++;
        }
        if (inputs == 0) return null;
        b.append("      <output name=\"").append(esc(output)).append("\" amount=\"").append(intAttr(outs.get(0), "number", 1)).append("\"/>\n");
        return b.append("    </alloying>\n").toString();
    }

    private static String sagmilling(Element recipe) {
        Element in = child(recipe, "input"), out = child(recipe, "output");
        if (in == null || out == null) return null;
        List<Element> ins = children(in, "itemStack");
        if (ins.isEmpty()) return null;
        String input = name(ins.get(0));
        if (input == null) return null;
        String bonus = recipe.getAttribute("bonusType").isEmpty() ? "multiply_output" : recipe.getAttribute("bonusType").toLowerCase(Locale.ROOT);
        StringBuilder b = new StringBuilder("    <sagmilling energy=\"" + intAttr(recipe, "energyCost", 2400) + "\" bonus=\"" + esc(bonus) + "\">\n");
        b.append("      <input name=\"").append(esc(input)).append("\"/>\n");
        int outputs = 0;
        for (Element s : children(out, "itemStack")) {
            String name = name(s);
            if (name == null) continue; // 1.7.10 left out an output whose item did not exist
            b.append("      <output name=\"").append(esc(name)).append("\" amount=\"").append(intAttr(s, "number", 1)).append("\" chance=\"")
                    .append(floatAttr(s, "chance", 1f)).append("\"/>\n");
            outputs++;
        }
        return outputs == 0 ? null : b.append("    </sagmilling>\n").toString();
    }

    /**
     * 1.7.10's slice'n'splice recipe: up to six items by slot (0-5) and one output. 1.12.2's takes exactly six inputs in slot order, so a
     * recipe with an empty slot is not sent.
     */
    private static String slicing(Element recipe) {
        Element in = child(recipe, "input"), out = child(recipe, "output");
        if (in == null || out == null) return null;
        List<Element> outs = children(out, "itemStack");
        if (outs.isEmpty()) return null;
        String output = name(outs.get(0));
        if (output == null) return null;
        String[] slots = new String[6];
        int next = 0;
        for (Element s : children(in, "itemStack")) {
            int slot = s.hasAttribute("slot") ? intAttr(s, "slot", -1) : next;
            next = slot + 1;
            if (slot < 0 || slot >= slots.length) return null;
            slots[slot] = name(s);
            if (slots[slot] == null) return null;
        }
        StringBuilder b = new StringBuilder("    <slicing energy=\"" + intAttr(recipe, "energyCost", 5000) + "\">\n");
        for (String slot : slots) {
            if (slot == null) return null;
            b.append("      <input name=\"").append(esc(slot)).append("\"/>\n");
        }
        b.append("      <output name=\"").append(esc(output)).append("\" amount=\"").append(intAttr(outs.get(0), "number", 1)).append("\"/>\n");
        return b.append("    </slicing>\n").toString();
    }

    /**
     * 1.7.10's enchanter recipes ({@code <enchaterRecipes>} of {@code <enchantment name costPerLevel><itemStack .../></enchantment>}, or one
     * {@code <enchantment>}) as 1.12.2 {@code <enchanting>} recipes: the input and its count per level stay; the cost is 1.12.2's
     * ({@code costMultiplier="1"}, which EnderIO gave every one of its own recipes when it moved from 1.7.10's cost per level to 1.12.2's cost
     * from the enchantment's own enchantability).
     */
    static Map<String, String> fromEnchanter(String xml, String sender) {
        Map<String, String> out = new LinkedHashMap<>();
        Element root = parse("recipe:enchanter", xml, sender);
        if (root == null) return out;
        List<Element> all = root.getTagName().equalsIgnoreCase("enchantment") ? List.of(root) : children(root, "enchantment");
        List<String> skipped = new ArrayList<>();
        for (Element e : all) {
            String legacy = e.getAttribute("name");
            String id = enchantmentId(legacy);
            List<Element> stacks = children(e, "itemStack");
            String input = stacks.isEmpty() ? null : name(stacks.get(0));
            if (id == null || input == null || intAttr(e, "costPerLevel", -1) < 0) {
                skipped.add(legacy + (id == null ? " (no such enchantment in 1.12.2)" : " (an item that does not exist)"));
                continue;
            }
            String body = "    <enchanting>\n      <input name=\"" + esc(input) + "\" amount=\"" + Math.max(1, intAttr(stacks.get(0), "number", 1))
                    + "\"/>\n      <enchantment name=\"" + esc(id) + "\" costMultiplier=\"1\"/>\n    </enchanting>\n";
            out.put(id, "  <recipe name=\"" + esc("Enchanter: " + id) + "\" required=\"false\">\n" + body + "  </recipe>\n");
        }
        LOG.info("EnderIO 1.7.10 recipe:enchanter from {}: {} recipes sent to EnderIO 1.12.2 as recipe XML{}", sender, all.size() - skipped.size(),
                skipped.isEmpty() ? "" : "; not sent: " + skipped);
        return out;
    }

    /**
     * The 1.12.2 registry name of the enchantment a 1.7.10 mod names by its translation key ({@code enchantment.protect.all}): vanilla's keep
     * their numeric ids, another enchantment is the 1.12.2 one with the same key (1.12.2 EnderCore's {@code enchantment.autosmelt}).
     */
    private static String enchantmentId(String legacyName) {
        if (legacyName == null || legacyName.isBlank()) return null;
        for (var e : legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment.enchantmentsList) {
            if (e == null || !legacyName.equals(e.getName())) continue;
            if (e.getClass().getName().startsWith("legacyconnector.v1_7_10.net.minecraft.enchantment.")) {
                var modern = legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment.getEnchantmentByID(e.effectId);
                var key = modern == null ? null : org.kylebeep.legacyconnector.v1_12_2.bridge.Registries1122.ENCHANTMENTS.getKey(modern);
                if (key != null) return key.toString();
            }
            break;
        }
        var registry = org.kylebeep.legacyconnector.v1_12_2.bridge.Registries1122.ENCHANTMENTS;
        for (var key : registry.getKeys()) {
            var e = registry.getValue(key);
            if (e != null && legacyName.equals(e.getName())) return key.toString();
        }
        return null;
    }

    /** A 1.7.10 entity name ({@code Bat}, or a mod's) as the registry name 1.12.2 EnderIO keys its lists by. */
    static String entityId(String legacyName) {
        String id = legacyconnector.v1_12_2.net.minecraft.util.datafix.fixes.EntityId.OLD_TO_NEW_ID_MAP.get(legacyName);
        if (id != null) return id;
        var modern = org.kylebeep.legacyconnector.v1_7_10.bridge.SpawnClasses.modernIdOf(legacyName);
        // as the sender wrote it (a name no entity was registered under matches none, as in 1.7.10), in 1.12.2's form (namespace minecraft)
        return modern != null ? modern.toString() : new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation(legacyName.toLowerCase(Locale.ROOT)).toString();
    }

    /**
     * 1.12.2 EnderIO's entity data for one entity: {@code addToBlacklistSpawning} adds a blacklist entry beside the others (1.12.2 ORs them);
     * {@code addEntityCost} sets the cost on the entry its spawner file made for that entity (keyed by the name, its other settings kept), as
     * 1.7.10's cost map replaced the value.
     */
    private static void spawnerData(String sender, String legacyName, String method, Double cost) {
        String id = entityId(legacyName);
        try {
            ClassLoader loader = null;
            for (var record : org.kylebeep.legacyconnector.core.LegacyMods.all()) {
                if (record.legacyId.equalsIgnoreCase(HOST_ID) && record.instance != null
                        && "1.12.2".equals(org.kylebeep.legacyconnector.core.LegacyMods.family(record.version))) loader = record.instance.getClass().getClassLoader();
            }
            if (loader == null) return;
            Class<?> registry = Class.forName("crazypants.enderio.base.recipe.spawner.EntityDataRegistry", true, loader);
            Object instance = registry.getMethod("getInstance").invoke(null);
            java.util.function.Predicate<Object> match = rl -> rl != null && id.equals(rl.toString());
            if (cost == null) registry.getMethod(method, Object.class, java.util.function.Predicate.class).invoke(instance, null, match);
            else registry.getMethod(method, Object.class, java.util.function.Predicate.class, double.class).invoke(instance, java.util.Optional.of(id), match, cost);
            LOG.info("EnderIO 1.7.10 powered spawner {} from {}: {}{} set in EnderIO 1.12.2", cost == null ? "blacklist" : "cost", sender, id,
                    cost == null ? "" : " x" + cost);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.warn("EnderIO 1.7.10 powered spawner entry {} from {} could not be set in EnderIO 1.12.2: {}", id, sender, e.toString());
        }
    }

    /** 1.7.10's vat recipe: items by slot (0 and 1) with multipliers, an input fluid with its multiplier, an output fluid. */
    private static String fermenting(Element recipe) {
        Element in = child(recipe, "input"), out = child(recipe, "output");
        if (in == null || out == null) return null;
        Element fluidIn = child(in, "fluidStack"), fluidOut = child(out, "fluidStack");
        if (fluidIn == null || fluidOut == null) return null;
        Map<Integer, StringBuilder> groups = new LinkedHashMap<>();
        for (Element s : children(in, "itemStack")) {
            String name = name(s);
            if (name == null) continue; // 1.7.10 left out an input whose item did not exist
            groups.computeIfAbsent(intAttr(s, "slot", 0), k -> new StringBuilder())
                    .append("        <input name=\"").append(esc(name)).append("\" multiplier=\"").append(floatAttr(s, "multiplier", 1f)).append("\"/>\n");
        }
        if (groups.isEmpty()) return null;
        StringBuilder b = new StringBuilder("    <fermenting energy=\"" + intAttr(recipe, "energyCost", 10000) + "\">\n");
        for (int slot : new java.util.TreeSet<>(groups.keySet())) b.append("      <inputgroup>\n").append(groups.get(slot)).append("      </inputgroup>\n");
        b.append("      <inputfluid name=\"").append(esc(fluidIn.getAttribute("name").toLowerCase(Locale.ROOT))).append("\" multiplier=\"")
                .append(floatAttr(fluidIn, "multiplier", 1f)).append("\"/>\n");
        b.append("      <outputfluid name=\"").append(esc(fluidOut.getAttribute("name").toLowerCase(Locale.ROOT))).append("\"/>\n");
        return b.append("    </fermenting>\n").toString();
    }

    /** 1.7.10's soul binder recipe NBT ({@code recipeUID}, {@code inputStack}, {@code outputStack}, energy, levels, {@code entityTypes}). */
    private static String fromSoulBinder(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound root, String sender) {
        String uid = root.getString("recipeUID");
        String input = name(legacyconnector.v1_7_10.net.minecraft.item.ItemStack.loadItemStackFromNBT(root.getCompoundTag("inputStack")));
        var outStack = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.loadItemStackFromNBT(root.getCompoundTag("outputStack"));
        String output = name(outStack);
        int energy = root.getInteger("requiredEnergyRF"), levels = root.getInteger("requiredXP");
        String types = root.getString("entityTypes");
        if (uid.isBlank() || input == null || output == null || energy <= 0 || levels <= 0 || types.isBlank()) {
            LOG.warn("EnderIO 1.7.10 soul binder recipe {} from {} is incomplete (an item that does not exist?): not sent", uid, sender);
            return null;
        }
        StringBuilder b = new StringBuilder("    <soulbinding energy=\"" + energy + "\" levels=\"" + levels + "\">\n");
        b.append("      <input name=\"").append(esc(input)).append("\"/>\n");
        for (String type : types.split("\\|")) {
            if (type.isBlank()) continue;
            // 1.7.10 entity names ("Bat") are 1.12.2 registry names ("minecraft:bat")
            String id = legacyconnector.v1_12_2.net.minecraft.util.datafix.fixes.EntityId.OLD_TO_NEW_ID_MAP.get(type.trim());
            b.append("      <soul name=\"").append(esc(id != null ? id : type.trim().toLowerCase(Locale.ROOT))).append("\"/>\n");
        }
        b.append("      <output name=\"").append(esc(output)).append("\" amount=\"")
                .append(Math.max(1, legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$get$stackSize(outStack))).append("\"/>\n");
        LOG.info("EnderIO 1.7.10 soul binder recipe {} from {} sent to EnderIO 1.12.2 as recipe XML", uid, sender);
        return recipe(sender, uid, b.append("    </soulbinding>\n").toString());
    }
}
