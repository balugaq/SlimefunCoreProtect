package com.balugaq.slimefuncoreprotect.core.commands.subcommands;

import com.balugaq.slimefuncoreprotect.api.utils.Lang;
import com.balugaq.slimefuncoreprotect.core.commands.SubCommand;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class HelpCommand extends SubCommand {
    public HelpCommand(@NotNull JavaPlugin plugin) {
        super(plugin);
    }

    @Override
    public @NotNull String getName() {
        return "help";
    }

    @Override
    public boolean canCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (args.length == 0) {
            return false;
        }
        return getName().equalsIgnoreCase(args[0]);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        sender.sendMessage(Lang.getMessage("commands.help.header"));
        sender.sendMessage(Lang.getMessage("commands.help.help"));
        sender.sendMessage(Lang.getMessage("commands.help.reload"));
        sender.sendMessage(Lang.getMessage("commands.help.version"));
        sender.sendMessage(Lang.getMessage("commands.help.inspect"));
        sender.sendMessage(Lang.getMessage("commands.help.lookup"));
        sender.sendMessage(Lang.getMessage("commands.help.rollback"));
        sender.sendMessage(Lang.getMessage("commands.help.page"));
        sender.sendMessage(Lang.getMessage("commands.help.delete"));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        return null;
    }
}
