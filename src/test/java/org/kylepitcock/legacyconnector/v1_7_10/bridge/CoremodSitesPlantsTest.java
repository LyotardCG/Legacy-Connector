package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesPlants.Plant;

/**
 * The plant growth places against the 1.7.10 random ticks as AppleCore's transformer patched them (read off the transformed classes): the hook list's
 * keys land on the right place, and for every answer, light level and random draw the 1.21.1 tick grows exactly when the patched 1.7.10 one did.
 */
class CoremodSitesPlantsTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final String TICK = ".func_149674_a(Lnet/minecraft/world/World;IIILjava/util/Random;)V#";
    private static final String BUSH = "after:invokespecial net/minecraft/block/BlockBush.func_149674_a(Lnet/minecraft/world/World;IIILjava/util/Random;)V";
    private static final String ASK = "(Lnet/minecraft/block/Block;Lnet/minecraft/world/World;IIILjava/util/Random;)Lcpw/mods/fml/common/eventhandler/Event$Result;";
    private static final String GREW = "(Lnet/minecraft/block/Block;Lnet/minecraft/world/World;IIII)V";

    /** The lines AppleCore 3.1.1 (1.7.10) gets in the loader's hook list: class, asking key, told key. */
    private static final String[][] APPLECORE = {
        {"BlockCrops", BUSH, "tail"}, {"BlockStem", BUSH, "tail"}, {"BlockSapling", BUSH, "tail"}, {"BlockCocoa", "after:iload 4", "tail"},
        {"BlockNetherWart", "after:iload 4", "after:aload 0"}, {"BlockReed", "after:if_icmpge", "tail"}, {"BlockCactus", "after:if_icmpge", "tail"},
        {"BlockMushroom", "after:aload 5", "tail"},
    };

    private static List<String> names(CoremodHookIndex index, String key) {
        Set<CoremodSites.Listed> earlier = Collections.newSetFromMap(new IdentityHashMap<>());
        return index.take(new String[] {key}, earlier).stream().map(CoremodSites.Listed::name).toList();
    }

    @Test
    void appleCoresHooksLandOnTheirPlants() {
        CoremodHookIndex index = new CoremodHookIndex();
        for (String[] l : APPLECORE) {
            String method = "net/minecraft/block/" + l[0] + TICK;
            boolean mushroom = l[0].equals("BlockMushroom");
            index.add(method + l[1] + "\tsqueek/applecore/asm/Hooks\tfireAllowPlantGrowthEvent\t" + ASK);
            index.add(method + l[2] + "\tsqueek/applecore/asm/Hooks\t" + (mushroom ? "fireOnGrowthWithoutMetadataChangeEvent" : "fireOnGrowthEvent") + "\t"
                    + (mushroom ? "(Lnet/minecraft/block/Block;Lnet/minecraft/world/World;III)V" : GREW));
        }
        for (Plant p : Plant.values()) {
            assertEquals(List.of("fireAllowPlantGrowthEvent"), names(index, p.askKey), p + " asks");
            assertEquals(List.of(p == Plant.MUSHROOM ? "fireOnGrowthWithoutMetadataChangeEvent" : "fireOnGrowthEvent"), names(index, p.grewKey), p + " tells");
        }
    }

    @Test
    void theLegacyResultIsReadByName() {
        assertEquals(CoremodSitesPlants.ALLOW, CoremodSitesPlants.code(legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Event.Result.ALLOW));
        assertEquals(CoremodSitesPlants.DENY, CoremodSitesPlants.code(legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Event.Result.DENY));
        assertEquals(CoremodSitesPlants.DEFAULT, CoremodSitesPlants.code(legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Event.Result.DEFAULT));
        assertEquals(CoremodSitesPlants.DEFAULT, CoremodSitesPlants.code(null));
    }

    /** Whether the patched 1.7.10 tick grows the plant: {@code lit} is its light check, {@code lucky} its random chance (plants that have them). */
    private static boolean grows1710(Plant p, int answer, boolean lit, boolean lucky) {
        boolean allow = answer == CoremodSitesPlants.ALLOW, dflt = answer == CoremodSitesPlants.DEFAULT;
        return switch (p) {
            // two wrapped checks: ALLOW jumps past each, anything but DEFAULT skips the tick
            case CROPS, STEM -> (allow || dflt && lit) && (allow || dflt && lucky);
            // one wrap around light and chance together
            case SAPLING -> allow || dflt && lit && lucky;
            case COCOA, NETHER_WART, MUSHROOM -> allow || dflt && lucky;
            // only "not DENY" is checked
            case REED, CACTUS -> answer != CoremodSitesPlants.DENY;
        };
    }

    /** The same through the 1.21.1 tick and the place's answers (NeoForge's own crop event left at its default). */
    private static boolean grows1211(Plant p, int answer, boolean lit, boolean lucky) {
        int light = CoremodSitesPlants.lightFor(answer, lit ? 12 : 4);
        return switch (p) {
            case CROPS, STEM -> light >= 9 && CoremodSitesPlants.mayGrowFor(answer, lucky) > 0;
            case SAPLING -> light >= 9 && CoremodSitesPlants.chanceFor(answer, lucky ? 0 : 3) == 0;
            case COCOA, NETHER_WART -> CoremodSitesPlants.mayGrowFor(answer, lucky) > 0;
            case MUSHROOM -> CoremodSitesPlants.chanceFor(answer, lucky ? 0 : 7) == 0;
            case REED, CACTUS -> CoremodSitesPlants.mayGrowFor(answer, true) > 0;
        };
    }

    @Test
    void theModernTickGrowsWhenThePatched1710TickDid() {
        for (Plant p : Plant.values()) {
            for (int answer : new int[] {CoremodSitesPlants.DENY, CoremodSitesPlants.DEFAULT, CoremodSitesPlants.ALLOW}) {
                for (boolean lit : new boolean[] {false, true}) {
                    for (boolean lucky : new boolean[] {false, true}) {
                        assertEquals(grows1710(p, answer, lit, lucky), grows1211(p, answer, lit, lucky), p + " answer " + answer + " lit " + lit + " lucky " + lucky);
                    }
                }
            }
        }
    }
}
