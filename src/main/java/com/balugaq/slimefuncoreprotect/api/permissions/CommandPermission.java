package com.balugaq.slimefuncoreprotect.api.permissions;

import lombok.Getter;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The permission requirements of a single subcommand.
 */
@Getter
public class CommandPermission {
    public static final CommandPermission DEFAULT = new CommandPermission("", BasePermission.OP, List.of());

    private final @NotNull String command;
    private final @NotNull BasePermission basePermission;
    private final @NotNull List<String> extraPermissions;

    public CommandPermission(
            @NotNull String command,
            @NotNull BasePermission basePermission,
            @NotNull List<String> extraPermissions) {
        this.command = command;
        this.basePermission = basePermission;
        this.extraPermissions = List.copyOf(extraPermissions);
    }

    public boolean isAllowed(@NotNull CommandSender sender) {
        if (basePermission == BasePermission.OP && !sender.isOp()) {
            return false;
        }

        for (String node : extraPermissions) {
            if (!sender.hasPermission(node)) {
                return false;
            }
        }

        return true;
    }
}
