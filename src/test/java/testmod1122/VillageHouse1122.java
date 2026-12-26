package testmod1122;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureBoundingBox;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureComponent;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureVillagePieces;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.template.TemplateManager;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry;

/** A mod's village house, 12 blocks wide: its look is drawn when it is made, its chest is made once, wherever the first chunk of it is, and a ruin is left after one. */
public class VillageHouse1122 extends StructureVillagePieces.Village {
    /** What the houses did: "look 3 chest", "look 3". */
    public static final List<String> DONE = new ArrayList<>();

    private int look = -1;
    private boolean chest;
    private int ground = -1;

    public VillageHouse1122() {
    }

    VillageHouse1122(StructureVillagePieces.Start start, int type, Random random, StructureBoundingBox box, EnumFacing facing) {
        super(start, type);
        setCoordBaseMode(facing);
        this.boundingBox = box;
        this.look = random.nextInt(1000);
    }

    @Override
    public boolean addComponentParts(World world, Random random, StructureBoundingBox chunk) {
        if (ground < 0) {
            ground = getAverageGroundLevel(world, chunk);
            boundingBox.offset(0, ground - boundingBox.minY, 0);
        }
        DONE.add("look " + look + " at " + getYWithOffset(0) + (chest ? "" : " chest"));
        chest = true;
        return !(this instanceof Ruin);
    }

    @Override
    public void writeStructureToNBT(NBTTagCompound tag) {
        super.writeStructureToNBT(tag);
        tag.setInteger("Look", look);
        tag.setInteger("Ground", ground);
        tag.setBoolean("Chest", chest);
    }

    @Override
    public void readStructureFromNBT(NBTTagCompound tag, TemplateManager manager) {
        super.readStructureFromNBT(tag, manager);
        look = tag.getInteger("Look");
        ground = tag.getInteger("Ground");
        chest = tag.getBoolean("Chest");
    }

    /** Stands for one chunk: addComponentParts answers false. */
    public static class Ruin extends VillageHouse1122 {
        public Ruin() {
        }

        Ruin(StructureVillagePieces.Start start, int type, Random random, StructureBoundingBox box, EnumFacing facing) {
            super(start, type, random, box, facing);
        }
    }

    public static class Handler implements VillagerRegistry.IVillageCreationHandler {
        private final boolean ruin;

        public Handler(boolean ruin) {
            this.ruin = ruin;
        }

        @Override
        public StructureVillagePieces.PieceWeight getVillagePieceWeight(Random random, int size) {
            return new StructureVillagePieces.PieceWeight(getComponentClass(), 10, 1);
        }

        @Override
        public Class<? extends StructureVillagePieces.Village> getComponentClass() {
            return ruin ? Ruin.class : VillageHouse1122.class;
        }

        @Override
        public StructureVillagePieces.Village buildComponent(StructureVillagePieces.PieceWeight weight, StructureVillagePieces.Start start, List<StructureComponent> pieces, Random random,
                int x, int y, int z, EnumFacing facing, int type) {
            StructureBoundingBox box = new StructureBoundingBox(x, y, z, x + 11, y + 5, z + 5);
            return ruin ? new Ruin(start, type, random, box, facing) : new VillageHouse1122(start, type, random, box, facing);
        }
    }
}
