package testmod1710;

import com.mojang.brigadier.CommandDispatcher;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.command.CommandBase;
import legacyconnector.v1_7_10.net.minecraft.command.ICommand;
import legacyconnector.v1_7_10.net.minecraft.command.ICommandSender;
import net.minecraft.commands.CommandSourceStack;

/** A command that says how it is used. */
public class HelpfulCommand1710 extends CommandBase {
    @Override public String getCommandName() { return "lamp"; }
    @Override public String getCommandUsage(ICommandSender sender) { return "/lamp <on|off>"; }
    @Override public List<String> getCommandAliases() { return List.of("light"); }
    @Override public boolean canCommandSenderUseCommand(ICommandSender sender) { return true; }
    @Override public void processCommand(ICommandSender sender, String[] args) { throw new legacyconnector.v1_7_10.net.minecraft.command.WrongUsageException(getCommandUsage(sender)); }

    /** Adds the command as the bridge does when the server builds its commands. */
    public static void addTo(CommandDispatcher<CommandSourceStack> dispatcher) throws ReflectiveOperationException {
        var add = Class.forName("org.kylebeep.legacyconnector.v1_7_10.bridge.CommandBridge1710").getDeclaredMethod("addTo", CommandDispatcher.class, ICommand.class);
        add.setAccessible(true);
        add.invoke(null, dispatcher, new HelpfulCommand1710());
    }
}
