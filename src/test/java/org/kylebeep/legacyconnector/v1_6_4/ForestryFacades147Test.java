package org.kylebeep.legacyconnector.v1_6_4;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_6_4.facade.forestry.api.genetics.IGenome;
import legacyconnector.v1_6_4.facade.forestry.api.genetics.IIndividual;
import legacyconnector.v1_7_10.forestry.api.apiculture.EnumBeeChromosome;
import legacyconnector.v1_7_10.forestry.api.apiculture.IBee;
import legacyconnector.v1_7_10.forestry.api.apiculture.IBeeGenome;
import legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.Test;

/** Forestry's API as 1.4.7 and 1.5.2 mods call it: a chromosome by its number, a bee by {@code isBee}. */
class ForestryFacades147Test {
    private final List<Object> asked = new ArrayList<>();

    @SuppressWarnings("unchecked")
    private <T> T recording(Class<T> type, Object genome) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (p, m, a) -> {
            if (m.getName().equals("getGenome")) return genome;
            asked.add(m.getName());
            if (a != null) asked.addAll(java.util.Arrays.asList(a));
            return m.getReturnType() == boolean.class ? Boolean.TRUE : null;
        });
    }

    @Test
    void aChromosomeByItsNumber() {
        IBeeGenome genome = recording(IBeeGenome.class, null);
        IGenome.getActiveAllele(genome, EnumBeeChromosome.SPEED.ordinal());
        IGenome.getInactiveAllele(genome, EnumBeeChromosome.SPECIES.ordinal());
        assertTrue(IIndividual.isPureBred(recording(IBee.class, genome), 0));
        assertEquals(List.of("getActiveAllele", EnumBeeChromosome.SPEED, "getInactiveAllele", EnumBeeChromosome.SPECIES, "isPureBred", EnumBeeChromosome.SPECIES), asked);
    }

    @Test
    void theOldQuestionsOfTheBeeRoot() {
        assertTrue(legacyconnector.v1_6_4.facade.forestry.api.apiculture.IBeeRoot.isBee(recording(IBeeRoot.class, null), (ItemStack) null));
        assertEquals("isMember", asked.get(0));
    }
}
