package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.command.CommandBase;
import legacyconnector.v1_7_10.net.minecraft.command.ICommandSender;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.permission.SourceRights;

/** A command block or a function has the level of its source when a 1.7.10 command asks. */
class CommandSource1710Test {
    private static CommandSourceStack source(int level) {
        return new CommandSourceStack(CommandSource.NULL, new Vec3(-1.5, 64, 3.5), Vec2.ZERO, null, level, "@", Component.literal("@"), null, null);
    }

    private static CommandBase command(int level) {
        return new CommandBase() {
            @Override
            public String getCommandName() {
                return "test";
            }

            @Override
            public String getCommandUsage(ICommandSender sender) {
                return "/test";
            }

            @Override
            public int getRequiredPermissionLevel() {
                return level;
            }

            @Override
            public void processCommand(ICommandSender sender, String[] args) {}
        };
    }

    @Test
    void aCommandBlockUsesCommandsOfItsLevel() {
        ICommandSender block = CommandBridge1710.sender(source(2));
        assertTrue(command(0).canCommandSenderUseCommand(block));
        assertTrue(command(2).canCommandSenderUseCommand(block));
        assertFalse(command(3).canCommandSenderUseCommand(block));
        assertFalse(command(4).canCommandSenderUseCommand(block));
        assertTrue(command(3).canCommandSenderUseCommand(CommandBridge1710.sender(source(3))), "a function level the server raised");
    }

    @Test
    void itSaysWhereAndWhoItIs() {
        ICommandSender block = CommandBridge1710.sender(source(2));
        assertEquals("@", block.getCommandSenderName());
        assertEquals(-2, block.getPlayerCoordinates().posX);
        assertEquals(64, block.getPlayerCoordinates().posY);
        assertEquals(3, block.getPlayerCoordinates().posZ);
        assertFalse(SourceRights.lessThanPlayer(source(2)), "no player is named");
    }
}
