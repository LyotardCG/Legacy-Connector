package org.kylebeep.legacyconnector.compat.nei;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.capabilities.Capabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Dev audit of legacy machines (screenshot test scenario {@code machines}): for every recipe category the recipe viewers show
 * (NEI handlers) whose machine is a legacy block, the machine is placed as a player places it, given the inputs of a recipe it accepts
 * through its item and fluid capabilities and power through its energy capability, run for a while (server tick rate raised), and
 * checked for that recipe's output. A machine that made nothing starts over with what its own slots ask for besides the recipe (a capacitor, a
 * grinding ball, fuel) and with other recipes ({@link MachineRecipes}). Then its GUI is opened and photographed. One {@code MACHINE TEST} line per machine, a summary at
 * the end. Machines are tested in batches placed side by side. Shaft power and per-element energy (lumens) are given through the
 * machines' own receiver methods; mana, essentia and multiblocks are reported, not supplied.
 */
public final class MachineAudit {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/MachineAudit");
    /** Client ticks a batch of machines runs for (the server runs {@link #TICK_RATE}/20 times as many). */
    private static final int RUN_TICKS = org.kylebeep.legacyconnector.compat.CompatFlags.MACHINE_AUDIT_TICKS.getInt(240);
    private static final int TICK_RATE = org.kylebeep.legacyconnector.compat.CompatFlags.MACHINE_AUDIT_TICK_RATE.getInt(200);
    /** Server ticks sprinted (/tick sprint) after each round of the run phase, so slow processes (heating, pressure, composting) finish. */
    private static final int SPRINT = org.kylebeep.legacyconnector.compat.CompatFlags.MACHINE_AUDIT_SPRINT.getInt(1000);
    /** Machines placed, fed and run side by side at once (spaced so their outputs cannot mix). */
    private static final int BATCH = org.kylebeep.legacyconnector.compat.CompatFlags.MACHINE_AUDIT_BATCH.getInt(16);
    private static final int COLUMNS = 8, SPACING = 5;

    /** Starts per machine: the first recipe alone, then with the machine's own needs, then other recipes. */
    private static final int TRIES = 4;

    /** {@code recipes}: what the category lists; {@code supplies}: recipes of the machine's categories that only list inputs (fuels, grinding balls). */
    private record Job(String handler, String title, ItemStack machine, List<NeiBridge.Recipe> recipes, List<NeiBridge.Recipe> supplies) {}

    /** One machine under test. Fields are written on the server thread and read on the client thread. */
    private static final class Machine {
        final Job job;
        final int number;
        final BlockPos pos;
        volatile String feedResult;
        volatile boolean energyCap, itemCap, produced, placed;
        volatile String produceNote;
        /** The recipe of this try, what was made besides its listed output, and whether the category only names a supply of the machine. */
        volatile NeiBridge.Recipe recipe;
        volatile String other;
        volatile boolean supplyOnly;
        int attempt;
        Map<Item, Integer> before = new HashMap<>();
        Map<net.minecraft.world.level.material.Fluid, Integer> fluidsBefore = new HashMap<>();
        long energyBefore;
        /** Power fixture attempts so far (a source built next to a machine that reads power from a neighbour). */
        int fixture;
        /** Heater and pipes built next to it. */
        RotaryCraftSupplyFixture.State supply = new RotaryCraftSupplyFixture.State();
        /** Where each input went by the recipe's layout, and how often the inputs were put in again after the machine used them up. */
        net.minecraft.server.level.ServerPlayer feeder;
        int refeeds;

        Machine(Job job, int number, BlockPos pos) {
            this.job = job;
            this.number = number;
            this.pos = pos;
            this.recipe = job.recipes().get(0);
        }

        /** Another try can tell something: the machine stands, takes items or fluids and has not made its output. */
        boolean again(ServerLevel level) {
            return !produced && placed && attempt < TRIES - 1 && (itemCap || !MachineRecipes.fluidHandlers(level, pos).isEmpty());
        }

        void restart() {
            attempt++;
            before = new HashMap<>();
            fluidsBefore = new HashMap<>();
            fixture = 0;
            supply = new RotaryCraftSupplyFixture.State();
            refeeds = 0;
            feedResult = null;
            produceNote = null;
        }

        /** Adds a note; a note on the same subject (its text up to the first comma or digit) replaces the earlier one. */
        void note(String note) {
            if (produceNote == null) {
                produceNote = note;
                return;
            }
            String key = subject(note);
            StringBuilder out = new StringBuilder();
            boolean replaced = false;
            for (String part : produceNote.split("; ")) {
                if (!replaced && subject(part).equals(key)) {
                    part = note;
                    replaced = true;
                }
                out.append(out.length() == 0 ? "" : "; ").append(part);
            }
            if (!replaced) out.append("; ").append(note);
            produceNote = out.toString();
        }

        private static String subject(String note) {
            int end = note.length();
            for (int i = 0; i < note.length(); i++) {
                char c = note.charAt(i);
                if (c == ',' || c == ':' || Character.isDigit(c)) {
                    end = i;
                    break;
                }
            }
            return note.substring(0, end);
        }
    }

    private static List<Job> jobs;
    private static List<Machine> batch;
    /** The machines of the batch that are being run: all at first, then those that start over. */
    private static volatile List<Machine> running;
    private static int next, phase, wait, runs, current;
    private static int pass, fail, manuals, others, supplied;
    private static BlockPos origin;

    private MachineAudit() {}

    /** One client tick of the audit; true when every machine is done. */
    public static boolean tick(Minecraft mc, BiConsumer<Minecraft, String> shot) {
        if (jobs == null) {
            jobs = collect();
            LOG.info("MACHINE TEST: {} machine(s) to check, {} at a time", jobs.size(), BATCH);
            if (System.getenv("MACHINE_AUDIT_LIST") != null) jobs = new ArrayList<>(); // categories only
            mc.player.connection.sendCommand("tick rate " + TICK_RATE);
            mc.player.connection.sendCommand("gamerule doTileDrops false");
            mc.player.connection.sendCommand("gamerule doFireTick false"); // fire a fixture places stays put
            origin = mc.player.blockPosition();
            next = 0;
        }
        if (wait > 0) {
            wait--;
            return false;
        }
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null) return true;
        ServerLevel level = server.getLevel(mc.level.dimension());
        if (batch == null) {
            if (next >= jobs.size()) {
                mc.player.connection.sendCommand("tick rate 20");
                LOG.info("MACHINE TEST summary: {} machine(s), {} produced their recipe's output, {} are worked by a player (no automation slots), {} did not, "
                                + "{} made something their recipe does not list, {} categories only name a supply",
                        jobs.size(), pass, manuals, fail, others, supplied);
                return true;
            }
            batch = new ArrayList<>();
            for (int i = 0; i < BATCH && next + i < jobs.size(); i++) {
                BlockPos at = origin.offset(3 + (i % COLUMNS) * SPACING, 0, (i / COLUMNS) * SPACING);
                batch.add(new Machine(jobs.get(next + i), next + i, at));
            }
            running = batch;
            phase = 0;
            runs = 0;
            current = 0;
        }
        try {
            switch (phase) {
                case 0 -> { // clear the spots and place every machine as the player places it (the item used on the floor)
                    List<Machine> ms = running;
                    var uuid = mc.player.getUUID();
                    server.execute(() -> {
                        var sp = server.getPlayerList().getPlayer(uuid);
                        for (Machine m : ms) {
                            clear(level, m.pos);
                            for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(m.pos).inflate(2))) e.discard();
                            level.setBlock(m.pos.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
                        }
                        if (sp == null) return;
                        for (Machine m : ms) {
                            try {
                                ItemStack stack = m.job.machine().copy();
                                sp.setItemInHand(InteractionHand.MAIN_HAND, stack);
                                var hit = new BlockHitResult(Vec3.atCenterOf(m.pos.below()).add(0, 0.5, 0), Direction.UP, m.pos.below(), false);
                                sp.gameMode.useItemOn(sp, level, stack, InteractionHand.MAIN_HAND, hit);
                            } catch (RuntimeException | LinkageError e) {
                                LOG.warn("MACHINE TEST: {} could not be placed", m.job.machine(), e);
                            }
                        }
                        sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    });
                    phase = 1;
                    wait = 10;
                }
                case 1 -> { // feed inputs and power
                    List<Machine> ms = running;
                    var feeder = mc.player.getUUID();
                    server.execute(() -> {
                        var sp = server.getPlayerList().getPlayer(feeder);
                        for (Machine m : ms) {
                            try {
                                feed(level, m, sp);
                            } catch (RuntimeException | LinkageError e) {
                                LOG.warn("MACHINE TEST: {} could not be fed", m.job.machine(), e);
                            }
                        }
                    });
                    phase = 2;
                    wait = 4;
                }
                case 2 -> { // run them all, keep them powered, look for the outputs
                    List<Machine> ms = running;
                    server.execute(() -> {
                        for (Machine m : ms) {
                            if (m.produced) continue;
                            try {
                                check(level, m); // before the inputs and the power of the next round
                                if (!m.produced) power(level, m);
                            } catch (RuntimeException | LinkageError e) {
                                LOG.debug("MACHINE TEST: {} check failed", m.job.machine(), e);
                            }
                        }
                    });
                    wait = 10;
                    if (SPRINT > 0 && runs > 0) mc.player.connection.sendCommand("tick sprint " + SPRINT);
                    if (ms.stream().allMatch(m -> m.produced) || ++runs * 10 >= RUN_TICKS) {
                        phase = 7;
                        wait = 2;
                    }
                }
                case 7 -> { // those that made nothing start over with more of what they ask for, and with another recipe
                    List<Machine> ms = running;
                    running = null;
                    server.execute(() -> {
                        List<Machine> again = new ArrayList<>();
                        for (Machine m : ms) {
                            if (m.produced) continue;
                            LOG.info("MACHINE TEST: try {} of {} [{}]: {}, fed {}{}: {}; {}", m.attempt + 1, BuiltInRegistries.ITEM.getKey(m.job.machine().getItem()), m.job.title(),
                                    MachineRecipes.text(m.recipe), m.feedResult, m.produceNote == null ? "" : " (" + m.produceNote + ")",
                                    m.other == null ? "nothing made" : m.other, stateOf(level, m.pos));
                            if (m.again(level)) {
                                m.restart();
                                again.add(m);
                            }
                        }
                        running = again;
                    });
                    phase = 8;
                }
                case 8 -> {
                    if (running == null) return false; // the server has not looked yet
                    runs = 0;
                    current = 0;
                    phase = running.isEmpty() ? 3 : 0;
                    wait = 2;
                }
                case 3 -> { // the verdict, then stand in front of the machine
                    Machine m = batch.get(current);
                    String id = String.valueOf(BuiltInRegistries.ITEM.getKey(m.job.machine().getItem()));
                    String out = m.recipe.outputs().isEmpty() || m.recipe.outputs().get(0).stacks().isEmpty() ? "?"
                            : m.recipe.outputs().get(0).stacks().get(0).toString();
                    // no automation slots: a table or altar a player works (a crafting grid, a ritual), not a machine to feed
                    boolean manual = !m.produced && m.placed && !m.itemCap;
                    String verdict = m.produced ? "PASS" : manual ? "MANUAL" : m.other != null ? "OTHER" : m.supplyOnly ? "SUPPLY" : "FAIL";
                    switch (verdict) {
                        case "PASS" -> pass++;
                        case "MANUAL" -> manuals++;
                        case "OTHER" -> others++;
                        case "SUPPLY" -> supplied++;
                        default -> fail++;
                    }
                    LOG.info("MACHINE TEST: {} {} [{}] placed {} items-cap {} energy-cap {} fed {} output {}{} try {}", verdict, id,
                            m.job.title(), m.placed, m.itemCap, m.energyCap, m.feedResult, out, m.produceNote == null ? "" : " (" + m.produceNote + (m.other == null || m.produced ? "" : "; " + m.other) + ")", m.attempt + 1);
                    mc.player.connection.sendCommand("tp @s " + (m.pos.getX() - 1.5) + " " + m.pos.getY() + " " + (m.pos.getZ() + 0.5) + " -90 25");
                    hold(mc, ItemStack.EMPTY);
                    phase = 4;
                    wait = 4;
                }
                case 4 -> { // open its GUI with an empty hand
                    Machine m = batch.get(current);
                    var hit = new BlockHitResult(Vec3.atCenterOf(m.pos), Direction.WEST, m.pos, false);
                    mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
                    phase = 5;
                    wait = 12;
                }
                case 5 -> {
                    Machine m = batch.get(current);
                    String id = String.valueOf(BuiltInRegistries.ITEM.getKey(m.job.machine().getItem()));
                    String name = "machine_" + (m.produced ? "pass_" : m.placed && !m.itemCap ? "manual_" : "fail_") + id.replace(':', '_').replace('/', '_') + "_" + m.number;
                    if (mc.screen != null) {
                        shot.accept(mc, name);
                        mc.setScreen(null);
                    } else {
                        shot.accept(mc, name + "_world"); // no GUI: the machine in the world
                    }
                    if (++current < batch.size()) {
                        phase = 3;
                        wait = 1;
                    } else {
                        phase = 6;
                        wait = 2;
                    }
                }
                case 6 -> { // take the batch away
                    List<Machine> ms = batch;
                    server.execute(() -> {
                        for (Machine m : ms) {
                            clear(level, m.pos);
                            for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(m.pos).inflate(3))) e.discard();
                        }
                    });
                    mc.player.connection.sendCommand("tp @s " + (origin.getX() + 0.5) + " " + origin.getY() + " " + (origin.getZ() + 0.5));
                    next += batch.size();
                    batch = null;
                    wait = 4;
                }
                default -> phase = 0;
            }
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("MACHINE TEST: batch at {} audit step {} failed", next, phase, e);
            if (phase >= 3 && batch != null && current < batch.size() - 1) {
                current++;
                phase = 3;
            } else {
                if (batch != null) {
                    fail += Math.max(0, batch.size() - (phase >= 3 ? current : 0));
                    next += batch.size();
                }
                batch = null;
            }
        }
        return false;
    }

    /** Air in the machine's spot and around it (where a power fixture may stand). */
    private static void clear(ServerLevel level, BlockPos at) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 2; dy++) level.setBlock(at.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    private static void hold(Minecraft mc, ItemStack stack) {
        int slot = mc.player.getInventory().selected;
        mc.player.getInventory().setItem(slot, stack);
        mc.gameMode.handleCreativeModeItemAdd(stack, 36 + slot);
    }

    /** Every recipe category whose machine is a legacy block, with its first recipe that has inputs and outputs. */
    private static List<Job> collect() {
        List<Job> out = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        // the scenario "every" audits the mods it shows, and every machine of a category instead of the first
        boolean every = "every".equals(org.kylebeep.legacyconnector.core.flags.Flags.SHOT_SCENARIO.get(""));
        String only = org.kylebeep.legacyconnector.compat.CompatFlags.MACHINE_AUDIT_MODS.get(System.getenv().getOrDefault("MACHINE_AUDIT_MODS",
                every ? org.kylebeep.legacyconnector.core.flags.Flags.SHOT_MODS.get("") : ""));
        // a rerun of some machines only: their item ids, comma separated
        java.util.Set<String> onlyMachines = new java.util.HashSet<>();
        for (String s : org.kylebeep.legacyconnector.compat.CompatFlags.MACHINE_AUDIT_ONLY.get(System.getenv().getOrDefault("MACHINE_AUDIT_ONLY", "")).split(",")) {
            if (!s.isBlank()) onlyMachines.add(s.trim());
        }
        for (var handler : NeiBridge.templateHandlers()) {
            try {
                List<NeiBridge.Recipe> recipes = NeiBridge.recipes(handler);
                String cls = handler.getClass().getName();
                var shown = NeiBridge.present(handler, recipes);
                if (recipes.isEmpty()) recipes = byLookup(handler, shown.catalysts());
                if (recipes.isEmpty()) {
                    LOG.info("MACHINE TEST: category {} skipped: lists no recipes (nor answers a lookup of its mod's items)", cls);
                    continue;
                }
                LOG.info("MACHINE TEST: category {} [{}] {} recipe(s), machines {}", cls, shown.title(), recipes.size(),
                        shown.catalysts().stream().map(c -> String.valueOf(BuiltInRegistries.ITEM.getKey(c.getItem()))).toList());
                List<ItemStack> machines = new ArrayList<>();
                for (ItemStack c : shown.catalysts()) {
                    if (c.getItem() instanceof BlockItem bi && bi.getBlock() instanceof LegacyBlockAdapter) {
                        machines.add(c.copyWithCount(1));
                        if (!every) break;
                    }
                }
                if (machines.isEmpty()) {
                    // Machines placed by a legacy item that is not a block item (one placer item per machine type).
                    for (ItemStack c : shown.catalysts()) {
                        if (c.getItem() instanceof org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyItemAdapter
                                && !(c.getItem() instanceof BlockItem)) {
                            machines.add(c.copyWithCount(1));
                            if (!every) break;
                        }
                    }
                }
                if (machines.isEmpty()) {
                    LOG.info("MACHINE TEST: category {} [{}] skipped: no legacy machine block among its machines", cls, shown.title());
                    continue;
                }
                for (ItemStack machine : machines) addJob(out, seen, only, onlyMachines, NeiBridge.handlerId(handler), shown.title(), machine, recipes);
            } catch (RuntimeException | LinkageError e) {
                LOG.warn("MACHINE TEST: handler {} could not be listed: {}", handler.getClass().getName(), e.toString());
            }
        }
        if (every && net.neoforged.fml.ModList.get().isLoaded("jei")) {
            // machines JEI shows and no NEI handler does (1.12.2 mods register with JEI itself)
            for (var shown : org.kylebeep.legacyconnector.compat.jei.JeiMachines.categories(c -> c.getItem() instanceof BlockItem bi
                    && !(bi.getBlock() instanceof LegacyBlockAdapter) && java.util.Arrays.asList(only.split(",")).contains(BuiltInRegistries.ITEM.getKey(c.getItem()).getNamespace()))) {
                LOG.info("MACHINE TEST: category {} [{}] machines {}", shown.uid(), shown.title(),
                        shown.machines().stream().map(c -> String.valueOf(BuiltInRegistries.ITEM.getKey(c.getItem()))).toList());
                for (ItemStack machine : shown.machines()) addJob(out, seen, only, onlyMachines, shown.uid(), shown.title(), machine.copyWithCount(1), shown.recipes());
            }
        }
        // a category that only lists inputs names what the machine uses up beside its recipes: its other categories get those as supplies
        for (Job job : out) {
            for (Job o : out) {
                if (o != job && ItemStack.isSameItem(o.machine(), job.machine()) && MachineRecipes.inputsOnly(o.recipes())) job.supplies().addAll(o.recipes());
            }
        }
        return out;
    }

    private static void addJob(List<Job> out, java.util.Set<String> seen, String only, java.util.Set<String> onlyMachines, String handler, String title,
            ItemStack machine, List<NeiBridge.Recipe> all) {
        var id = BuiltInRegistries.ITEM.getKey(machine.getItem());
        if (!only.isEmpty() && !java.util.Arrays.asList(only.split(",")).contains(id.getNamespace())) return;
        if (!onlyMachines.isEmpty() && !onlyMachines.contains(id.toString())) return;
        List<NeiBridge.Recipe> recipes = MachineRecipes.usable(all);
        if (recipes.isEmpty()) {
            LOG.info("MACHINE TEST: category {} [{}] skipped: no recipe with inputs or outputs", handler, title);
            return;
        }
        if (seen.add(handler + "|" + id)) out.add(new Job(handler, title, machine, recipes, new ArrayList<>()));
    }

    /**
     * A handler that lists nothing on its own and only answers NEI's item lookups (as JEI asks it at run time): the recipes it
     * gives for the items of its machines' mod, looked up as "what makes this item".
     */
    private static List<NeiBridge.Recipe> byLookup(Object handler, List<ItemStack> catalysts) {
        if (!(handler instanceof legacyconnector.v1_7_10.codechicken.nei.recipe.TemplateRecipeHandler h) || catalysts.isEmpty()) return List.of();
        java.util.Set<String> namespaces = new java.util.HashSet<>();
        for (ItemStack c : catalysts) namespaces.add(BuiltInRegistries.ITEM.getKey(c.getItem()).getNamespace());
        int asked = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (!namespaces.contains(BuiltInRegistries.ITEM.getKey(item).getNamespace())) continue;
            if (++asked > 600) break;
            List<NeiBridge.Recipe> found = NeiBridge.lookup(h, new ItemStack(item), false);
            if (!found.isEmpty()) return found;
        }
        return List.of();
    }

    static List<IItemHandler> items(ServerLevel level, BlockPos at) {
        Map<IItemHandler, Boolean> seen = new IdentityHashMap<>();
        List<IItemHandler> out = new ArrayList<>();
        for (Direction d : sides()) {
            IItemHandler h = level.getCapability(Capabilities.ItemHandler.BLOCK, at, d);
            if (h != null && seen.put(h, Boolean.TRUE) == null) out.add(h);
        }
        return out;
    }

    static Direction[] sides() {
        Direction[] all = Direction.values();
        Direction[] out = new Direction[all.length + 1];
        System.arraycopy(all, 0, out, 1, all.length);
        return out; // null (no side) first
    }

    private static void feed(ServerLevel level, Machine m, net.minecraft.server.level.ServerPlayer sp) {
        BlockPos at = m.pos;
        m.placed = !level.getBlockState(at).isAir();
        List<IItemHandler> handlers = items(level, at);
        m.itemCap = !handlers.isEmpty();
        // the first two tries run the same recipe, without and with the machine's own needs; the later ones another
        NeiBridge.Recipe recipe = m.recipe = MachineRecipes.choose(level, at, m.job.recipes(), Math.max(0, m.attempt - 1), TRIES - 1);
        m.supplyOnly = MachineRecipes.inputsOnly(m.job.recipes()) && jobs.stream().anyMatch(j -> j != m.job
                && ItemStack.isSameItem(j.machine(), m.job.machine()) && !MachineRecipes.inputsOnly(j.recipes()));
        // the recipe's layout: each input into the machine slot at its place in the viewer (a blast furnace's grid, a compactor's four
        // slots), as NEI's overlay places it; inputs without a matching slot are stacked in as before
        Map<NeiBridge.Slot, ItemStack> placed = layout(level, at, sp, recipe.inputs());
        m.feeder = sp;
        int wanted = 0, accepted = 0;
        for (var slot : recipe.inputs()) {
            if (!slot.stacks().isEmpty()) {
                wanted++;
                ItemStack stack = slot.stacks().get(0).copy();
                if (stack.isEmpty()) continue;
                ItemStack left = placed.containsKey(slot) ? placed.get(slot).copy() : stack.copy(); // what the layout could not place
                for (IItemHandler h : handlers) {
                    left = ItemHandlerHelper.insertItemStacked(h, left, false);
                    if (left.isEmpty()) break;
                }
                if (left.getCount() < stack.getCount() || left.isEmpty()) accepted++;
            } else if (!slot.fluids().isEmpty()) {
                wanted++;
                FluidStack fluid = slot.fluids().get(0).copy();
                fluid.setAmount(Math.max(fluid.getAmount(), 1000) * 4);
                for (Direction d : sides()) {
                    IFluidHandler f = level.getCapability(Capabilities.FluidHandler.BLOCK, at, d);
                    if (f != null && f.fill(fluid, IFluidHandler.FluidAction.EXECUTE) > 0) {
                        accepted++;
                        break;
                    }
                }
            }
        }
        // what the recipe shows besides its inputs (fuel, a catalyst the machine keeps)
        for (var slot : recipe.others()) {
            if (slot.stacks().isEmpty()) continue;
            ItemStack left = slot.stacks().get(0).copy();
            for (IItemHandler h : handlers) {
                left = ItemHandlerHelper.insertItemStacked(h, left, false);
                if (left.isEmpty()) break;
            }
        }
        // fuel for a burning machine: coal into a fuel slot, an empty slot that takes coal but refuses cobblestone (output and plain
        // input slots take anything through the unsided handler). A machine with an energy buffer burns nothing.
        boolean buffered = !burnsFuel(level, at);
        for (Direction d : sides()) buffered |= level.getCapability(Capabilities.EnergyStorage.BLOCK, at, d) != null;
        fuel:
        for (IItemHandler h : buffered || (!placed.isEmpty() && placed.size() == recipe.inputs().stream().filter(i -> !i.stacks().isEmpty()).count())
                ? List.<IItemHandler>of() : handlers) {
            for (int i = 0; i < h.getSlots(); i++) {
                if (!h.getStackInSlot(i).isEmpty()) continue;
                ItemStack coal = new ItemStack(net.minecraft.world.item.Items.COAL, 16);
                ItemStack stone = new ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 1);
                if (h.insertItem(i, coal, true).getCount() < coal.getCount() && !h.insertItem(i, stone, true).isEmpty()) {
                    h.insertItem(i, coal, false);
                    break fuel;
                }
            }
        }
        if (m.attempt > 0) {
            String needs = MachineRecipes.supply(level, at, sp, m.job.machine(), m.job.supplies(), recipe);
            if (needs != null) m.note(needs);
        }
        m.before = contents(handlers); // what went in is no output
        power(level, m);
        m.fluidsBefore = MachineRecipes.fluids(level, at);
        m.energyBefore = MachineRecipes.madeEnergy(level, at);
        m.feedResult = accepted + "/" + wanted;
        if (!placed.isEmpty()) m.note("layout: " + placed.size() + " of " + recipe.inputs().stream().filter(i -> !i.stacks().isEmpty()).count() + " inputs in their slots");
    }

    /**
     * Whether the machine burns fuel items: a modern furnace-like block entity, or a legacy tile with a burn or fuel time field. Coal is
     * only guessed into such a machine; elsewhere it took a recipe slot (a blast furnace's grid, a compactor's second slot).
     */
    private static boolean burnsFuel(ServerLevel level, BlockPos at) {
        var be = level.getBlockEntity(at);
        if (be instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockEntity) return hasFuelField(tile(level, at));
        if (be instanceof net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity) return true;
        if (!(be instanceof org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockEntity lbe) || lbe.legacy() == null) return be != null;
        return hasFuelField(lbe.legacy()) || lbe.legacy().getClass().getName().startsWith("legacyconnector."); // a vanilla furnace's shim
    }

    /** The legacy tile entity at a place, of either legacy family; null when there is none. */
    private static Object tile(ServerLevel level, BlockPos at) {
        var be = level.getBlockEntity(at);
        if (be instanceof org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockEntity lbe) return lbe.legacy();
        return be instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockEntity lbe ? lbe.legacy() : null;
    }

    private static boolean hasFuelField(Object te) {
        for (Class<?> c = te == null ? null : te.getClass(); c != null && !c.getName().startsWith("legacyconnector."); c = c.getSuperclass()) {
            try {
                for (var f : c.getDeclaredFields()) {
                    String n = f.getName().toLowerCase(java.util.Locale.ROOT);
                    if ((f.getType() == int.class || f.getType() == short.class) && (n.contains("burn") || n.contains("fuel"))) return true;
                }
            } catch (LinkageError | RuntimeException ignored) {
                // unreadable class
            }
        }
        return false;
    }

    /**
     * Inputs again once the machine has used up every one of them (a hopper keeps a machine fed): outputs that come by chance (dry ice
     * beside liquid nitrogen) get more tries. At most 8 times.
     */
    private static void refeed(ServerLevel level, Machine m) {
        if (m.refeeds >= 8 || m.feedResult == null) return;
        List<IItemHandler> handlers = items(level, m.pos);
        if (handlers.isEmpty()) return;
        Map<Item, Integer> now = contents(handlers);
        List<NeiBridge.Slot> inputs = m.recipe.inputs().stream().filter(i -> !i.stacks().isEmpty() && !i.stacks().get(0).isEmpty()).toList();
        if (inputs.isEmpty()) return;
        for (var in : inputs) {
            if (now.getOrDefault(in.stacks().get(0).getItem(), 0) > 0) return; // still working on them
        }
        m.refeeds++;
        Map<NeiBridge.Slot, ItemStack> placed = layout(level, m.pos, m.feeder, m.recipe.inputs());
        for (var in : inputs) {
            ItemStack left = placed.containsKey(in) ? placed.get(in).copy() : in.stacks().get(0).copy();
            for (IItemHandler h : handlers) {
                if (left.isEmpty()) break;
                left = ItemHandlerHelper.insertItemStacked(h, left, false);
            }
        }
    }

    /**
     * The machine slot each item input goes to: the player opens the machine (empty hand, server side) and the menu's own slots (the
     * machine's inventory, not the player's) are matched to the viewer's input positions by the one offset that lines up the most of them.
     */
    private static Map<NeiBridge.Slot, ItemStack> layout(ServerLevel level, BlockPos at, net.minecraft.server.level.ServerPlayer sp,
            List<NeiBridge.Slot> inputs) {
        Map<NeiBridge.Slot, ItemStack> out = new IdentityHashMap<>();
        if (sp == null) return out;
        List<NeiBridge.Slot> items = inputs.stream().filter(i -> !i.stacks().isEmpty()).toList();
        if (items.size() < 2) return out; // one input: any slot that takes it is right
        try {
            sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            var before = sp.containerMenu;
            sp.gameMode.useItemOn(sp, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.WEST, at, false));
            var menu = sp.containerMenu;
            if (menu == before || menu == sp.inventoryMenu) return out;
            List<net.minecraft.world.inventory.Slot> own = new ArrayList<>();
            for (var s : menu.slots) {
                if (s.container != sp.getInventory()) own.add(s);
            }
            Map<Long, Integer> votes = new HashMap<>();
            for (var in : items) {
                for (var s : own) votes.merge(((long) (s.x - in.x()) << 32) ^ ((s.y - in.y()) & 0xFFFFFFFFL), 1, Integer::sum);
            }
            long best = 0;
            int most = 0;
            for (var e : votes.entrySet()) {
                if (e.getValue() > most) {
                    most = e.getValue();
                    best = e.getKey();
                }
            }
            if (most >= 2) {
                int dx = (int) (best >> 32), dy = (int) best;
                for (var in : items) {
                    for (var s : own) {
                        if (s.x - in.x() == dx && s.y - in.y() == dy) {
                            // into the slot while the menu is open: some menus hold their slots' items themselves until they sync
                            ItemStack left = s.safeInsert(in.stacks().get(0).copy());
                            if (left.getCount() < in.stacks().get(0).getCount()) out.put(in, left);
                            break;
                        }
                    }
                }
            }
            menu.broadcastChanges();
            sp.closeContainer();
        } catch (RuntimeException | LinkageError e) {
            LOG.debug("MACHINE TEST: no layout for {}", at, e);
        }
        return out;
    }

    /** Power of every kind a machine may take, given the way the mod's own sources give it. */
    private static void power(ServerLevel level, Machine m) {
        BlockPos at = m.pos;
        refeed(level, m);
        // water for machines that use it (an insolator, a cooler): not part of the recipe the viewers show
        for (Direction d : sides()) {
            IFluidHandler f = level.getCapability(Capabilities.FluidHandler.BLOCK, at, d);
            if (f != null) {
                f.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 4000), IFluidHandler.FluidAction.EXECUTE);
                break;
            }
        }
        if (level.getBlockEntity(at) instanceof org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockEntity lbe && lbe.legacy() != null) {
            Object te = lbe.legacy();
            shaftPower(te, m);
            neighbourShaftPower(level, te, m);
            try {
                String fluids = RotaryCraftSupplyFixture.fluids(level, at, te, m.supply); // pipes first: ice and fire take the free sides left
                if (fluids != null) m.note(fluids);
                if (!RotaryCraftPowerFixture.readsVertically(te)) {
                    String heat = RotaryCraftSupplyFixture.heat(level, at, te, m.supply);
                    if (heat != null) m.note(heat);
                }
            } catch (RuntimeException | LinkageError e) {
                LOG.debug("MACHINE TEST: supply fixture failed for {}", te.getClass().getName(), e);
            }
            elementEnergy(te, m);
        }
        for (Direction d : sides()) {
            IEnergyStorage e = level.getCapability(Capabilities.EnergyStorage.BLOCK, at, d);
            if (e != null && e.canReceive()) {
                m.energyCap = true;
                for (int i = 0; i < 4 && e.receiveEnergy(Integer.MAX_VALUE, false) > 0; i++) {
                    // fill the buffer
                }
            }
        }
    }

    /**
     * Shaft power (the ShaftPowerReceiver API: setOmega/setTorque/setPower), which no energy capability carries. Speed and torque
     * are above the machine's own minimums (its public MINSPEED/MINTORQUE/MINPOWER) with margin, as a shaft from a strong engine gives.
     */
    private static void shaftPower(Object te, Machine m) {
        try {
            Class<?> c = te.getClass();
            var omega = c.getMethod("setOmega", int.class);
            var torque = c.getMethod("setTorque", int.class);
            var power = c.getMethod("setPower", long.class);
            long minSpeed = number(te, "MINSPEED"), minTorque = number(te, "MINTORQUE"), minPower = number(te, "MINPOWER");
            int w = (int) Math.min(Integer.MAX_VALUE / 4, Math.max(4096, minSpeed * 2));
            int t = (int) Math.min(Integer.MAX_VALUE / 4, Math.max(4096, minTorque * 2));
            long p = Math.max((long) w * t, minPower * 2);
            omega.invoke(te, w);
            torque.invoke(te, t);
            power.invoke(te, p);
            m.energyCap = true;
            m.note("shaft power " + w + " rad/s, " + t + " Nm");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // not a shaft power receiver
        }
    }

    /** A machine that reads shaft power from the block on its input side: its mod's own creative source built there. */
    private static void neighbourShaftPower(ServerLevel level, Object te, Machine m) {
        try {
            if (!RotaryCraftPowerFixture.applies(te)) {
                if (m.fixture++ == 0 && te.getClass().getName().contains(".RotaryCraft.")) LOG.info("MACHINE TEST: {} takes no power fixture", te.getClass().getName());
                return;
            }
            if (RotaryCraftPowerFixture.speed(te) > 0) {
                m.energyCap = true;
                m.note("shaft power from a creative coil, " + RotaryCraftPowerFixture.speed(te) + " rad/s");
                return;
            }
            if (m.fixture >= 8) {
                if (m.fixture++ == 8) LOG.info("MACHINE TEST: coil state for {}: {}", te.getClass().getName(), RotaryCraftPowerFixture.describe(te));
                return;
            }
            int w = (int) Math.min(Integer.MAX_VALUE / 4, Math.max(4096, number(te, "MINSPEED") * 2));
            int t = (int) Math.min(Integer.MAX_VALUE / 4, Math.max(4096, number(te, "MINTORQUE") * 2));
            // a machine that builds pressure from its torque (the compactor: +128 log2(torque) per update against a decay of 1/200 of the
            // excess) needs 2^19 Nm to settle near 588 kPa, above its required pressure and below its bursting 600 kPa, as players gear it
            if (number(te, "REQPRESS") > 0) t = Math.max(t, 1 << 19);
            RotaryCraftPowerFixture.supply(level, m.pos, te, m.fixture++, w, t);
        } catch (RuntimeException | LinkageError e) {
            LOG.info("MACHINE TEST: power fixture failed for {}: {}", te.getClass().getName(), e.toString());
            m.fixture = 8;
        }
    }

    /** A failed machine's own state: its instance fields of simple types (numbers, flags, enums, strings, tanks, item stacks). */
    private static String stateOf(ServerLevel level, BlockPos pos) {
        Object te = tile(level, pos);
        if (te == null) return "-";
        StringBuilder sb = new StringBuilder(te.getClass().getSimpleName());
        for (Class<?> c = te.getClass(); c != null && !c.getName().startsWith("legacyconnector."); c = c.getSuperclass()) {
            java.lang.reflect.Field[] fields;
            try {
                fields = c.getDeclaredFields();
            } catch (LinkageError | RuntimeException e) {
                continue;
            }
            for (var f : fields) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                Class<?> t = f.getType();
                boolean simple = t.isPrimitive() || t.isEnum() || t == String.class || Number.class.isAssignableFrom(t) || t == Boolean.class
                        || t.getSimpleName().contains("Tank") || t.getSimpleName().equals("ItemStack") || (t.isArray() && t.getComponentType().getSimpleName().equals("ItemStack"));
                if (!simple) continue;
                try {
                    f.setAccessible(true);
                    Object v = f.get(te);
                    String text = v != null && v.getClass().isArray() ? java.util.Arrays.deepToString((Object[]) v) : String.valueOf(v);
                    if (v != null && t.getSimpleName().contains("Tank")) {
                        try {
                            text = v.getClass().getMethod("getLevel").invoke(v) + "mB " + v.getClass().getMethod("getActualFluid").invoke(v);
                        } catch (ReflectiveOperationException | RuntimeException ignored) {
                            // another tank type
                        }
                    }
                    sb.append(' ').append(f.getName()).append('=').append(text.length() > 120 ? text.substring(0, 120) + "..." : text);
                } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
                    // unreadable
                }
            }
        }
        return sb.toString();
    }

    private static long number(Object te, String field) {
        try {
            Object v = te.getClass().getField(field).get(te);
            return v instanceof Number n ? n.longValue() : 0;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0;
        }
    }

    /**
     * Per-element energy (a store with one amount per constant of an enum, such as lumens of each color): every element filled to
     * the tile's own {@code getMaxStorage(element)}, through its {@code setEnergy}/{@code setEnergyClient(element, amount)} or the
     * {@code setTag(element, amount)} of its {@code energy} store.
     */
    private static void elementEnergy(Object te, Machine m) {
        java.lang.reflect.Method max = null;
        for (Class<?> c = te.getClass(); c != null && c != Object.class && max == null; c = c.getSuperclass()) {
            java.lang.reflect.Method[] declared;
            try {
                declared = c.getDeclaredMethods();
            } catch (LinkageError | RuntimeException e) {
                continue; // a class whose signatures name an absent API (an optional integration)
            }
            for (var meth : declared) {
                if (meth.getName().equals("getMaxStorage") && meth.getParameterCount() == 1 && meth.getParameterTypes()[0].isEnum()
                        && meth.getReturnType() == int.class) {
                    max = meth;
                    break;
                }
            }
        }
        if (max == null) return;
        Class<?> element = max.getParameterTypes()[0];
        try {
            max.setAccessible(true);
            java.lang.reflect.Method set = declared(te.getClass(), "setEnergy", element, int.class);
            if (set == null) set = declared(te.getClass(), "setEnergyClient", element, int.class);
            Object store = null;
            java.lang.reflect.Method setTag = null;
            if (set == null) {
                store = field(te, "energy");
                if (store != null) setTag = declared(store.getClass(), "setTag", element, int.class);
                if (setTag == null) return;
            }
            int filled = 0;
            for (Object e : element.getEnumConstants()) {
                int cap = (Integer) max.invoke(te, e);
                if (cap <= 0) continue;
                if (set != null) set.invoke(te, e, cap);
                else setTag.invoke(store, e, cap);
                filled++;
            }
            if (filled > 0) {
                m.energyCap = true;
                m.note(element.getSimpleName() + " energy, " + filled + " kinds");
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // a store this cannot fill
        }
    }

    private static java.lang.reflect.Method declared(Class<?> type, String name, Class<?>... params) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                var meth = c.getDeclaredMethod(name, params);
                meth.setAccessible(true);
                return meth;
            } catch (NoSuchMethodException | RuntimeException ignored) {
                // look further up
            }
        }
        return null;
    }

    private static Object field(Object te, String name) {
        for (Class<?> c = te.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                var f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(te);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // look further up
            }
        }
        return null;
    }

    private static Map<Item, Integer> contents(List<IItemHandler> handlers) {
        Map<Item, Integer> out = new HashMap<>();
        for (IItemHandler h : handlers) {
            for (int i = 0; i < h.getSlots(); i++) {
                ItemStack s = h.getStackInSlot(i);
                if (!s.isEmpty()) out.merge(s.getItem(), s.getCount(), Integer::sum);
            }
        }
        return out;
    }

    private static void check(ServerLevel level, Machine m) {
        if (m.produced) return;
        BlockPos at = m.pos;
        NeiBridge.Recipe recipe = m.recipe;
        Map<Item, Integer> now = contents(items(level, at));
        boolean noOutputs = recipe.outputs().stream().allMatch(s -> s.stacks().isEmpty() && s.fluids().isEmpty());
        if (noOutputs) {
            // an output the viewer does not list (drawn by the handler): the machine works when it uses up its input
            for (var slot : recipe.inputs()) {
                for (ItemStack s : slot.stacks()) {
                    Integer had = m.before.get(s.getItem());
                    if (had != null && now.getOrDefault(s.getItem(), 0) < had) {
                        m.produced = true;
                        m.note("used its input (output not listed)");
                        return;
                    }
                }
            }
            Map<net.minecraft.world.level.material.Fluid, Integer> left = MachineRecipes.fluids(level, at);
            for (var slot : recipe.inputs()) {
                for (FluidStack f : slot.fluids()) {
                    Integer had = m.fluidsBefore.get(f.getFluid());
                    if (had != null && left.getOrDefault(f.getFluid(), 0) < had) {
                        m.produced = true;
                        m.note("used its fluid (output not listed)");
                        return;
                    }
                }
            }
            if (MachineRecipes.madeEnergy(level, at) > m.energyBefore) {
                m.produced = true;
                m.note("made energy");
            }
            return;
        }
        for (var slot : recipe.outputs()) {
            for (ItemStack s : slot.stacks()) {
                // an item the recipe also takes (a container handed back) proves nothing while the recipe lists another output
                if (recipe.outputs().size() > 1 && recipe.inputs().stream().anyMatch(i -> i.stacks().stream().anyMatch(g -> g.is(s.getItem())))) continue;
                if (now.getOrDefault(s.getItem(), 0) > m.before.getOrDefault(s.getItem(), 0)) {
                    m.produced = true;
                    return;
                }
            }
            for (FluidStack f : slot.fluids()) {
                if (MachineRecipes.fluids(level, at).getOrDefault(f.getFluid(), 0) > m.fluidsBefore.getOrDefault(f.getFluid(), 0)) {
                    m.produced = true;
                    m.note("fluid output");
                    return;
                }
            }
        }
        // something it was not given appeared in it (a recipe whose result varies, e.g. a decomposer's elements): it ran, told apart from a listed output
        for (var e : now.entrySet()) {
            if (e.getValue() > m.before.getOrDefault(e.getKey(), 0) && !m.before.containsKey(e.getKey())) {
                m.other = "made " + BuiltInRegistries.ITEM.getKey(e.getKey()) + " from " + MachineRecipes.text(recipe);
                break;
            }
        }
        // the output dropped or pushed out of the machine (into the world, next to it: machines stand SPACING apart)
        for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(1.5))) {
            for (var slot : recipe.outputs()) {
                for (ItemStack s : slot.stacks()) {
                    if (e.getItem().is(s.getItem())) {
                        m.produced = true;
                        m.note("ejected into the world");
                        return;
                    }
                }
            }
        }
    }
}
