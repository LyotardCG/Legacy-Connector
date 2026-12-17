package org.kylepitcock.legacyconnector.compat.forestry.genetics;

import legacyconnector.v1_7_10.forestry.api.apiculture.BeeManager;
import legacyconnector.v1_7_10.forestry.api.apiculture.EnumBeeChromosome;
import legacyconnector.v1_7_10.forestry.api.apiculture.IAlleleBeeEffect;
import legacyconnector.v1_7_10.forestry.api.apiculture.IAlleleBeeSpecies;
import legacyconnector.v1_7_10.forestry.api.genetics.EnumTolerance;
import legacyconnector.v1_7_10.forestry.api.genetics.IAllele;
import legacyconnector.v1_7_10.forestry.api.genetics.IAlleleArea;
import legacyconnector.v1_7_10.forestry.api.genetics.IAlleleBoolean;
import legacyconnector.v1_7_10.forestry.api.genetics.IAlleleFloat;
import legacyconnector.v1_7_10.forestry.api.genetics.IAlleleFlowers;
import legacyconnector.v1_7_10.forestry.api.genetics.IAlleleInteger;
import legacyconnector.v1_7_10.forestry.api.genetics.IAlleleTolerance;
import legacyconnector.v1_7_10.forestry.api.genetics.IChromosome;
import legacyconnector.v1_7_10.forestry.api.genetics.IChromosomeType;
import legacyconnector.v1_7_10.forestry.api.genetics.IFlowerProvider;
import legacyconnector.v1_7_10.forestry.api.genetics.IGenome;
import legacyconnector.v1_7_10.forestry.api.genetics.ISpeciesRoot;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagList;
import org.kylepitcock.legacyconnector.compat.forestry.base.IBeeGenomeBase;
import org.kylepitcock.legacyconnector.compat.forestry.base.IChromosomeBase;

/** A bee genome of the legacy API: one chromosome per {@link EnumBeeChromosome}, saved like Forestry 4.x's BeeGenome. */
public final class Genome extends IBeeGenomeBase {
    /** One chromosome pair; the active allele follows Forestry 4.x's rule (primary unless only the secondary is dominant). */
    public static final class Chromosome extends IChromosomeBase {
        IAllele primary, secondary;

        public Chromosome(IAllele primary, IAllele secondary) {
            this.primary = primary;
            this.secondary = secondary == null ? primary : secondary;
        }

        @Override public IAllele getPrimaryAllele() { return primary; }
        @Override public IAllele getSecondaryAllele() { return secondary; }

        @Override
        public IAllele getActiveAllele() {
            if (primary == null) return secondary;
            if (secondary == null) return primary;
            return primary.isDominant() || !secondary.isDominant() ? primary : secondary;
        }

        @Override
        public IAllele getInactiveAllele() {
            return getActiveAllele() == primary ? secondary : primary;
        }

        @Override
        public void writeToNBT(NBTTagCompound nbt) {
            if (primary != null) nbt.setString("UID0", primary.getUID());
            if (secondary != null) nbt.setString("UID1", secondary.getUID());
        }

        @Override
        public void readFromNBT(NBTTagCompound nbt) {
            primary = LegacyAlleles.registry().getAllele(nbt.getString("UID0"));
            secondary = LegacyAlleles.registry().getAllele(nbt.getString("UID1"));
            if (secondary == null) secondary = primary;
        }
    }

    final IChromosome[] chromosomes;

    public Genome(IChromosome[] chromosomes) {
        this.chromosomes = new IChromosome[EnumBeeChromosome.VALUES.length];
        System.arraycopy(chromosomes, 0, this.chromosomes, 0, Math.min(chromosomes.length, this.chromosomes.length));
    }

    /** Reads a genome saved by Forestry 4.x (or by {@link #writeToNBT}); alleles it does not know fall back to the default template's. */
    public static Genome read(NBTTagCompound nbt) {
        IChromosome[] out = new IChromosome[EnumBeeChromosome.VALUES.length];
        NBTTagList list = nbt.getTagList("Chromosomes", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound c = list.getCompoundTagAt(i);
            int slot = c.getByte("Slot");
            if (slot < 0 || slot >= out.length) continue;
            Chromosome ch = new Chromosome(null, null);
            ch.readFromNBT(c);
            out[slot] = ch;
        }
        IAllele[] fallback = BeeManager.beeRoot == null ? null : BeeManager.beeRoot.getDefaultTemplate();
        for (int i = 0; i < out.length; i++) {
            if (out[i] != null && out[i].getPrimaryAllele() != null) continue;
            IAllele a = fallback != null && i < fallback.length ? fallback[i] : null;
            out[i] = a == null ? null : new Chromosome(a, a);
        }
        return new Genome(out);
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < chromosomes.length; i++) {
            if (chromosomes[i] == null) continue;
            NBTTagCompound c = new NBTTagCompound();
            c.setByte("Slot", (byte) i);
            chromosomes[i].writeToNBT(c);
            list.appendTag(c);
        }
        nbt.setTag("Chromosomes", list);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        Genome g = read(nbt);
        System.arraycopy(g.chromosomes, 0, chromosomes, 0, chromosomes.length);
    }

    private IAllele active(EnumBeeChromosome c) {
        IChromosome ch = chromosomes[c.ordinal()];
        return ch == null ? null : ch.getActiveAllele();
    }

    @Override public IChromosome[] getChromosomes() { return chromosomes.clone(); }

    @Override
    public IAllele getActiveAllele(IChromosomeType type) {
        IChromosome ch = type == null || type.ordinal() >= chromosomes.length ? null : chromosomes[type.ordinal()];
        return ch == null ? null : ch.getActiveAllele();
    }

    @Override
    public IAllele getInactiveAllele(IChromosomeType type) {
        IChromosome ch = type == null || type.ordinal() >= chromosomes.length ? null : chromosomes[type.ordinal()];
        return ch == null ? null : ch.getInactiveAllele();
    }

    @Override public IAlleleBeeSpecies getPrimary() { return (IAlleleBeeSpecies) active(EnumBeeChromosome.SPECIES); }

    @Override
    public IAlleleBeeSpecies getSecondary() {
        IChromosome ch = chromosomes[EnumBeeChromosome.SPECIES.ordinal()];
        return ch == null ? null : (IAlleleBeeSpecies) ch.getInactiveAllele();
    }

    @Override public float getSpeed() { return active(EnumBeeChromosome.SPEED) instanceof IAlleleFloat f ? f.getValue() : 1.0f; }
    @Override public int getLifespan() { return active(EnumBeeChromosome.LIFESPAN) instanceof IAlleleInteger i ? i.getValue() : 20; }
    @Override public int getFertility() { return active(EnumBeeChromosome.FERTILITY) instanceof IAlleleInteger i ? i.getValue() : 2; }
    @Override public int getFlowering() { return active(EnumBeeChromosome.FLOWERING) instanceof IAlleleInteger i ? i.getValue() : 5; }
    @Override public boolean getNocturnal() { return active(EnumBeeChromosome.NOCTURNAL) instanceof IAlleleBoolean b && b.getValue(); }
    @Override public boolean getTolerantFlyer() { return active(EnumBeeChromosome.TOLERANT_FLYER) instanceof IAlleleBoolean b && b.getValue(); }
    @Override public boolean getCaveDwelling() { return active(EnumBeeChromosome.CAVE_DWELLING) instanceof IAlleleBoolean b && b.getValue(); }
    @Override public IFlowerProvider getFlowerProvider() { return active(EnumBeeChromosome.FLOWER_PROVIDER) instanceof IAlleleFlowers f ? f.getProvider() : null; }
    @Override public IAlleleBeeEffect getEffect() { return active(EnumBeeChromosome.EFFECT) instanceof IAlleleBeeEffect e ? e : null; }

    @Override
    public int[] getTerritory() {
        return active(EnumBeeChromosome.TERRITORY) instanceof IAlleleArea a ? a.getValue().clone() : new int[] {9, 6, 9};
    }

    @Override
    public EnumTolerance getToleranceTemp() {
        return active(EnumBeeChromosome.TEMPERATURE_TOLERANCE) instanceof IAlleleTolerance t ? t.getValue() : EnumTolerance.NONE;
    }

    @Override
    public EnumTolerance getToleranceHumid() {
        return active(EnumBeeChromosome.HUMIDITY_TOLERANCE) instanceof IAlleleTolerance t ? t.getValue() : EnumTolerance.NONE;
    }

    @Override
    public boolean isGeneticEqual(IGenome other) {
        if (other == null) return false;
        IChromosome[] o = other.getChromosomes();
        if (o.length != chromosomes.length) return false;
        for (int i = 0; i < o.length; i++) {
            IChromosome a = chromosomes[i], b = o[i];
            if (a == null || b == null) {
                if (a != b) return false;
                continue;
            }
            if (!same(a.getPrimaryAllele(), b.getPrimaryAllele()) || !same(a.getSecondaryAllele(), b.getSecondaryAllele())) return false;
        }
        return true;
    }

    private static boolean same(IAllele a, IAllele b) {
        return a == null ? b == null : b != null && a.getUID().equals(b.getUID());
    }

    @Override public ISpeciesRoot getSpeciesRoot() { return BeeManager.beeRoot; }

    public Genome copy() {
        IChromosome[] c = new IChromosome[chromosomes.length];
        for (int i = 0; i < c.length; i++) {
            if (chromosomes[i] != null) c[i] = new Chromosome(chromosomes[i].getPrimaryAllele(), chromosomes[i].getSecondaryAllele());
        }
        return new Genome(c);
    }
}
