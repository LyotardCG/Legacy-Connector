package legacyconnector.v1_12_2.net.minecraft.tileentity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BaseCommandBlock;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** The last output of a command block of the game, as a 1.12.2 mod sees and changes it. */
class CommandBlockOutput1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final class Modern extends BaseCommandBlock {
        @Override
        public ServerLevel getLevel() {
            return null;
        }

        @Override
        public void onUpdated() {}

        @Override
        public Vec3 getPosition() {
            return Vec3.ZERO;
        }

        @Override
        public CommandSourceStack createCommandSourceStack() {
            return null;
        }

        @Override
        public boolean isValid() {
            return true;
        }
    }

    private static final class View extends CommandBlockBaseLogic {
        private final World world;

        View(BaseCommandBlock modern, World world) {
            super(modern);
            this.world = world;
        }

        @Override
        public void updateCommand() {}

        @Override
        public World getEntityWorld() {
            return world;
        }

        @Override
        public legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos getPosition() {
            return null;
        }

        @Override
        public legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer getServer() {
            return null;
        }
    }

    @Test
    void aBlockWhoseOutputIsTurnedOffKeepsItsLastOne() throws Exception {
        var modern = new Modern();
        modern.setLastOutput(Component.literal("before"));
        modern.setTrackOutput(false);
        var view = new View(modern, Allocated.of(legacyconnector.v1_12_2.net.minecraft.world.WorldServer.class));
        assertFalse(view.shouldTrackOutput());
        view.sendMessage(new TextComponentString("after"));
        assertEquals("before", modern.getLastOutput().getString());
        view.setTrackOutput(true);
        assertTrue(modern.isTrackOutput());
        view.sendMessage(new TextComponentString("after"));
        assertTrue(modern.getLastOutput().getString().endsWith("] after"));
    }

    @Test
    void aModsTagHoldsTheBlocksOwnOutput() {
        var modern = new Modern();
        modern.setLastOutput(Component.literal("said"));
        var tag = new View(modern, null).writeToNBT(new NBTTagCompound());
        var other = new Modern();
        new View(other, null).readDataFromNBT(tag);
        assertEquals("said", other.getLastOutput().getString());
        modern.setTrackOutput(false);
        tag = new View(modern, null).writeToNBT(new NBTTagCompound());
        assertFalse(tag.hasKey("LastOutput"));
        new View(other, null).readDataFromNBT(tag);
        assertFalse(other.isTrackOutput());
        assertEquals("", other.getLastOutput().getString());
    }

    /** enable-command-block=false holds for a mod's own command block too. */
    @Test
    void aServerWithoutCommandBlocksRunsNoneOfAMod() throws Exception {
        var settings = Allocated.of(net.minecraft.server.dedicated.DedicatedServerSettings.class);
        Allocated.set(settings, net.minecraft.server.dedicated.DedicatedServerSettings.class, "properties",
                Allocated.of(net.minecraft.server.dedicated.DedicatedServerProperties.class)); // every switch off
        var server = Allocated.of(net.minecraft.server.dedicated.DedicatedServer.class);
        Allocated.set(server, net.minecraft.server.dedicated.DedicatedServer.class, "settings", settings);
        assertFalse(server.isCommandBlockEnabled());
        var level = org.kylebeep.legacyconnector.BlocksLevel.of(java.util.Map.of()).withWorldData();
        Allocated.set(level, ServerLevel.class, "server", server);
        var world = Allocated.of(legacyconnector.v1_12_2.net.minecraft.world.WorldServer.class);
        Allocated.set(world, World.class, "level", level);
        var logic = new View(null, world);
        logic.setCommand("say hello");
        logic.setSuccessCount(3);
        assertTrue(logic.trigger(world));
        assertEquals(0, logic.getSuccessCount());
        assertEquals("", logic.getLastOutput().getUnformattedText(), "nothing was run");
    }
}
