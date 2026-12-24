package org.kylepitcock.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.*;
import legacyconnector.vb1_7_3.net.minecraft.entity.passive.AnimalEntity;
import legacyconnector.vb1_7_3.net.minecraft.world.World;
import org.junit.jupiter.api.Test;

class AnimalsB173Test {
    static class CustomSeat extends AnimalEntity {
        CustomSeat(World world){super(world);}
        @Override public void updatePassengerPosition(){super.updatePassengerPosition();}
        @Override public double getPassengerRidingHeight(){return super.getPassengerRidingHeight()+.5;}
    }
    static class CustomWorld extends AnimalEntity {
        CustomWorld(World world){super(world);}
        @Override public void setWorld(World world){super.setWorld(world);}
    }
    static class TeamSoldier extends AnimalEntity {
        int team;
        TeamSoldier(World world){super(world);}
        @Override public void write(legacyconnector.vb1_7_3.net.minecraft.nbt.NbtCompound tag){super.write(tag);tag.putShort("Team",(short)team);}
        @Override public void read(legacyconnector.vb1_7_3.net.minecraft.nbt.NbtCompound tag){super.read(tag);team=tag.getShort("Team");}
    }
    @Test void saveEnvelopeOverridesAreAdmittedAndRoundTripTheirOwnKeys(){
        assertNull(AnimalsB173.unsupportedBehaviour(TeamSoldier.class));
        var soldier=new TeamSoldier(null);soldier.team=3;soldier.setPosition(1,70,2);
        var tag=new legacyconnector.vb1_7_3.net.minecraft.nbt.NbtCompound();soldier.write(tag);
        var copy=new TeamSoldier(null);copy.read(tag);
        assertEquals(3,copy.team);assertEquals(1,copy.x,1e-9);
    }
    @Test void originalSeatOverridesAndSuperclassCallsAreAdmitted(){
        assertNull(AnimalsB173.unsupportedBehaviour(CustomSeat.class));
    }
    @Test void unrelatedUnimplementedOverridesStillFailAdmission(){
        assertNotNull(AnimalsB173.unsupportedBehaviour(CustomWorld.class));
    }
}
