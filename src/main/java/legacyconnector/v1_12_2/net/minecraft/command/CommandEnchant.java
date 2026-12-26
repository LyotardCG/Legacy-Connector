package legacyconnector.v1_12_2.net.minecraft.command;

import legacyconnector.v1_12_2.net.minecraft.command.server.ServerCommandDelegate;

/** {@code /enchant <player> <enchantment> [level]}: run as the modern command (the enchantment given by its 1.12 number or name). Coremods that
 * take the command over (their hook gets this command, the target, the enchantment, the sender and the arguments) are called from the modern
 * command ({@code CoremodSitesR8C1122.ENCHANT}), so they also run when the command is typed. */
public class CommandEnchant extends ServerCommandDelegate {
    public CommandEnchant() {
        super("enchant", 2);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }

    @Override
    public void execute(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length < 2) throw new WrongUsageException("commands.enchant.usage");
        legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment enchantment;
        try {
            enchantment = legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment.getEnchantmentByID(parseInt(args[1], 0));
        } catch (NumberInvalidException e) {
            enchantment = legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment.getEnchantmentByLocation(args[1]);
        }
        if (enchantment == null || enchantment.getRegistryName() == null) throw new NumberInvalidException("commands.enchant.notFound", args[1]);
        if (args.length > 2) parseInt(args[2]);
        super.execute(server, sender, args);
    }

    @Override
    public java.util.List<String> getTabCompletions(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server, ICommandSender sender, String[] args,
            legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos targetPos) {
        if (args.length == 2) return getListOfStringsMatchingLastWord(args, legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment.REGISTRY.getKeys());
        return super.getTabCompletions(server, sender, args, targetPos);
    }
}
