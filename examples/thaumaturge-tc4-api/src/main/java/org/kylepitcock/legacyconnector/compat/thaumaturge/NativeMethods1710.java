package org.kylepitcock.legacyconnector.compat.thaumaturge;

import com.leclowndu93150.thaumaturge.api.aspect.AspectIndexAccess;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.wands.WandAccess;
import com.leclowndu93150.thaumaturge.api.wands.WandVis;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import java.util.LinkedHashMap;
import java.util.Map;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.content.research.ResearchManager;
import java.util.HashSet;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.kylepitcock.legacyconnector.compat.thaumcraft.Tc4ResearchKeys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.internal.IInternalMethodHandler;

/**
 * Thaumcraft 4's {@code IInternalMethodHandler} on Thaumaturge. Mapped: object aspects (the native item aspect index), warp, research
 * completion (add-on research Thaumaturge's book does not have counts as known), wand vis (the vis stored in Thaumaturge wands in the
 * player's inventory; TC4's six primal costs map one to one), the discovered-aspect list (every aspect counts as discovered: Thaumaturge
 * gates by research, not by aspect discovery). Not mapped, logged once when an addon calls them: the vis effect and the crafting-grid helper.
 */
final class NativeMethods1710 implements IInternalMethodHandler {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Thaumcraft4");
    private static final Set<String> REPORTED = new HashSet<>();

    private static void unmapped(String what) {
        synchronized (REPORTED) {
            if (REPORTED.add(what)) LOG.info("Thaumcraft 4 API call {} has no Thaumaturge equivalent and does nothing", what);
        }
    }

    /** The once-per-launch summary of what the bridge did and did not map. */
    static void report() {
        LOG.info("Thaumcraft 4 bridge: recipes and item aspects for Thaumaturge: {}; add-on research entries: {}; unmapped calls so far: {}",
                Tc4Recipes.describe(), addonResearch().size(), REPORTED.isEmpty() ? "none" : REPORTED);
    }

    /** Research keys add-ons registered through {@code ResearchItem.registerResearchItem}: Thaumaturge's book has no such entries. */
    static java.util.Set<String> addonResearch() {
        java.util.Set<String> keys = new java.util.HashSet<>();
        for (var category : thaumcraft.api.research.ResearchCategories.researchCategories.values()) keys.addAll(category.research.keySet());
        return keys;
    }

    static synchronized Aspect aspect(IAspect value) {
        Aspect existing = Aspect.getAspect(value.tag());
        if (existing != null) return existing;
        Aspect[] parents = value.components().stream().map(Holder::value).map(NativeMethods1710::aspect).toArray(Aspect[]::new);
        return new Aspect(value.tag(), value.color(), parents.length == 0 ? null : parents,
                new legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation(value.texture().toString()), value.blend());
    }

    private static ServerPlayer player(EntityPlayer player) {
        return player != null && player.mcc$player() instanceof ServerPlayer server ? server : null;
    }

    private static ServerPlayer player(String name) {
        var server = ServerLifecycleHooks.getCurrentServer();
        return server == null || name == null ? null : server.getPlayerList().getPlayerByName(name);
    }

    @Override
    public AspectList getObjectAspects(ItemStack stack) {
        AspectList result = new AspectList();
        if (stack == null) return result;
        // what add-ons registered themselves (registerObjectTag) is the first answer, as in Thaumcraft 4: an add-on that registers an item and then reads
        // it back (Thaumic Energistics derives AE2 items from their recipes' ingredients) must see its own registration
        if (stack.getItem() != null) {
            AspectList own = ThaumcraftApi.objectTags.get(java.util.Arrays.asList(stack.getItem(), stack.getItemDamage()));
            if (own == null) own = ThaumcraftApi.objectTags.get(java.util.Arrays.asList(stack.getItem(), 32767));
            if (own != null && own.size() > 0) return own.copy();
        }
        for (var entry : AspectIndexAccess.of(ItemStack.mcc$toModern(stack)).entries()) {
            result.add(aspect(entry.aspect().value()), entry.amount());
        }
        return result;
    }

    @Override
    public AspectList getBonusObjectTags(ItemStack stack, AspectList base) {
        return base;
    }

    @Override
    public AspectList generateTags(Item item, int meta) {
        return getObjectAspects(new ItemStack(item, 1, meta));
    }

    @Override
    public void addWarpToPlayer(EntityPlayer player, int amount, boolean temporary) {
        ServerPlayer server = player(player);
        if (server != null) WarpHelper.addWarp(server, amount, temporary ? WarpType.TEMPORARY : WarpType.NORMAL);
    }

    @Override
    public void addStickyWarpToPlayer(EntityPlayer player, int amount) {
        ServerPlayer server = player(player);
        if (server != null) WarpHelper.addWarp(server, amount, WarpType.PERMANENT);
    }

    @Override
    public boolean isResearchComplete(String username, String key) {
        ServerPlayer server = player(username);
        if (server == null) return false;
        var registry = server.registryAccess().registryOrThrow(IResearchEntry.REGISTRY_KEY);
        Set<String> ids = new HashSet<>();
        for (ResourceLocation id : registry.keySet()) ids.add(id.toString());
        String resolved = Tc4ResearchKeys.resolve(ids, key);
        // Add-on research has no counterpart in Thaumaturge's book: its prerequisites count as known so the add-on's content opens
        if (resolved == null) return key != null && addonResearch().contains(key);
        try {
            // Thaumaturge 1.1 documents complete/unlock/advanceStage; a completion query is looked up by name so a build without it degrades
            var query = ResearchManager.class.getMethod("isComplete", ServerPlayer.class, ResourceLocation.class);
            return (Boolean) query.invoke(null, server, ResourceLocation.parse(resolved));
        } catch (ReflectiveOperationException e) {
            unmapped("isResearchComplete (no completion query in this Thaumaturge)");
            return false;
        }
    }

    @Override
    public boolean hasDiscoveredAspect(String username, Aspect aspect) {
        return true;
    }

    @Override
    public AspectList getDiscoveredAspects(String username) {
        AspectList all = new AspectList();
        for (Aspect a : Aspect.aspects.values()) all.add(a, 1);
        return all;
    }

    @Override
    public void generateVisEffect(int dim, int x, int y, int z, int x2, int y2, int z2, int color) {
        unmapped("generateVisEffect");
    }

    @Override
    public ItemStack getStackInRowAndColumn(Object instance, int row, int column) {
        unmapped("getStackInRowAndColumn");
        return null;
    }

    private static ResourceKey<IAspect> primal(Aspect aspect) {
        Map<String, Integer> mapped = new LinkedHashMap<>();
        org.kylepitcock.legacyconnector.compat.thaumcraft.Tc4Aspects.add(mapped, aspect.getTag(), 1);
        return mapped.size() == 1 ? ResourceKey.create(IAspect.REGISTRY_KEY, ResourceLocation.parse(mapped.keySet().iterator().next())) : null;
    }

    /** The cost per native aspect key in centi-vis (TC4 amounts for wands are already centi-vis), or null when a cost has no native aspect. */
    private static Map<ResourceKey<IAspect>, Integer> cost(AspectList cost) {
        Map<ResourceKey<IAspect>, Integer> out = new LinkedHashMap<>();
        if (cost == null) return out;
        for (Aspect a : cost.getAspects()) {
            ResourceKey<IAspect> key = primal(a);
            if (key == null) return null;
            out.merge(key, cost.getAmount(a), Integer::sum);
        }
        return out;
    }

    /** Takes {@code cost} from one wand stack (a modern stack); false and unchanged when it holds too little. */
    private static boolean drain(net.minecraft.world.item.ItemStack wand, Map<ResourceKey<IAspect>, Integer> cost, boolean doit) {
        WandVis vis = WandAccess.getAllVis(wand);
        if (vis == null || vis.isEmpty()) return false;
        for (var e : cost.entrySet()) if (vis.amount(e.getKey()) < e.getValue()) return false;
        if (doit) {
            net.minecraft.world.item.ItemStack result = wand;
            for (var e : cost.entrySet()) result = WandAccess.withVis(result, e.getKey(), vis.amount(e.getKey()) - e.getValue());
            wand.applyComponents(result.getComponentsPatch());
        }
        return true;
    }

    @Override
    public boolean consumeVisFromWand(ItemStack wand, EntityPlayer player, AspectList cost, boolean doit, boolean crafting) {
        var native_ = cost(cost);
        if (native_ == null || wand == null) return false;
        return drain(ItemStack.mcc$toModern(wand), native_, doit);
    }

    @Override
    public boolean consumeVisFromWandCrafting(ItemStack wand, EntityPlayer player, AspectList cost, boolean doit) {
        return consumeVisFromWand(wand, player, cost, doit, true);
    }

    @Override
    public boolean consumeVisFromInventory(EntityPlayer player, AspectList cost) {
        var native_ = cost(cost);
        if (native_ == null || !(player != null && player.mcc$player() instanceof ServerPlayer server)) return false;
        Inventory inv = server.getInventory();
        // the whole cost from the first wand that holds it (TC4 took it from one wand too)
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (drain(inv.getItem(i), native_, true)) return true;
        }
        return false;
    }
}
