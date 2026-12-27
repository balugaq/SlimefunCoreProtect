package com.balugaq.slimefuncoreprotect.core.commands.subcommands;

import com.balugaq.slimefuncoreprotect.api.QueryUser;
import com.balugaq.slimefuncoreprotect.api.enums.Action;
import com.balugaq.slimefuncoreprotect.api.logs.LogDao;
import com.balugaq.slimefuncoreprotect.api.logs.LogEntry;
import com.balugaq.slimefuncoreprotect.api.utils.Debug;
import com.balugaq.slimefuncoreprotect.api.utils.Lang;
import com.balugaq.slimefuncoreprotect.core.commands.SubCommand;
import com.balugaq.slimefuncoreprotect.core.services.RollbackService;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code /sco rollback <arguments>} - accepts exactly the same arguments as {@code /sco lookup}, but instead of
 * displaying the matched logs it reverts the logged actions (see {@link RollbackService}).
 */
public class RollbackCommand extends SubCommand {
    private static final Map<CommandSender, QueryUser> queryUsers = new HashMap<>();

    public RollbackCommand(@NotNull JavaPlugin plugin) {
        super(plugin);
    }

    @Override
    public @NotNull String getName() {
        return "rollback";
    }

    @Override
    public boolean canCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (args.length == 0) {
            return false;
        }
        return getName().equalsIgnoreCase(args[0]);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        Debug.debug("Rollback command executed.");

        final Action action = LookupCommand.getAction(args);
        final Map<String, String> commandArgs;
        final String[] filterArgs;
        try {
            commandArgs = LookupCommand.getCommandArgs(args);
        } catch (IllegalArgumentException e) {
            sender.sendMessage(Lang.getMessage("commands.rollback.invalid-argument", "argument", e.getMessage()));
            return false;
        }

        if (!queryUsers.containsKey(sender)) {
            QueryUser queryUser = QueryUser.create(sender);
            if (queryUser == null) {
                sender.sendMessage(Lang.getMessage("commands.player-only"));
                return false;
            }
            queryUsers.put(sender, queryUser);
        }

        final List<LogEntry> entries = LogDao.getLogs(queryUsers.get(sender), commandArgs);
        if (entries.isEmpty()) {
            sender.sendMessage(Lang.getMessage("commands.lookup.no-logs-found"));
            return true;
        }

        // Same default as /sco lookup: with no conditions, only consider logs within 10 blocks of the player.
        filterArgs = args.length == 1 ? new String[]{"radius:10"} : args;

        final List<LogEntry> removes = new ArrayList<>();
        try {
            if (!LookupCommand.handleOtherLookupArgs(filterArgs, action, sender, entries, removes)) {
                return false;
            }
        } catch (IllegalArgumentException e) {
            sender.sendMessage(Lang.getMessage("commands.rollback.invalid-argument", "argument", e.getMessage()));
            return false;
        }

        entries.removeAll(removes);
        if (entries.isEmpty()) {
            sender.sendMessage(Lang.getMessage("commands.lookup.no-logs-found"));
            return true;
        }

        // This method runs asynchronously, but block changes have to happen on the main thread.
        final List<LogEntry> targets = new ArrayList<>(entries);
        Bukkit.getScheduler().runTask(getPlugin(), () -> RollbackService.rollback(sender, targets));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        return LookupCommand.completeArguments(sender, args);
    }
}
