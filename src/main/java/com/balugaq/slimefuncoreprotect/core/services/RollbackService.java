package com.balugaq.slimefuncoreprotect.core.services;

import com.balugaq.slimefuncoreprotect.api.enums.Action;
import com.balugaq.slimefuncoreprotect.api.logs.LogDao;
import com.balugaq.slimefuncoreprotect.api.logs.LogEntry;
import com.balugaq.slimefuncoreprotect.api.utils.Debug;
import com.balugaq.slimefuncoreprotect.api.utils.Lang;
import com.balugaq.slimefuncoreprotect.core.managers.CommandManager;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Applies the inverse of logged actions, newest entry first.
 *
 * <p>Only Slimefun block placements and breaks can be rolled back safely: the log stores the exact block location and
 * the Slimefun item id for them. All other actions (menu interactions, item drops / pickups, item interactions) are
 * skipped with a notice because the log does not contain enough information to restore them.
 *
 * <p>Must be called on the server main thread, because it modifies blocks.
 */
public final class RollbackService {
    private RollbackService() {}

    public static void rollback(@NotNull CommandSender sender, @NotNull List<LogEntry> entries) {
        int success = 0;
        int skipped = 0;
        int failed = 0;

        for (LogEntry entry : entries) {
            try {
                Result result = rollbackEntry(sender, entry);
                switch (result) {
                    case SUCCESS -> success++;
                    case SKIPPED -> skipped++;
                    case FAILED -> failed++;
                }
            } catch (Exception e) {
                failed++;
                Debug.log(e);
                sender.sendMessage(Lang.getMessage(
                        "commands.rollback.error",
                        "action", actionName(entry),
                        "player", String.valueOf(entry.getPlayer()),
                        "location", locationName(entry),
                        "message", String.valueOf(e.getMessage())));
            }
        }

        sender.sendMessage(Lang.getMessage(
                "commands.rollback.summary",
                "total", entries.size(),
                "success", success,
                "skipped", skipped,
                "failed", failed));
    }

    private static @NotNull Result rollbackEntry(@NotNull CommandSender sender, @NotNull LogEntry entry) {
        final String actionName = actionName(entry);
        final String player = String.valueOf(entry.getPlayer());
        final String location = locationName(entry);

        if (entry.isRolledBack()) {
            sender.sendMessage(Lang.getMessage(
                    "commands.rollback.already-rolled-back",
                    "action", actionName,
                    "player", player,
                    "location", location));
            return Result.SKIPPED;
        }

        final Action action = Action.of(entry.getAction());
        if (action != Action.BLOCK_PLACE && action != Action.BLOCK_BREAK) {
            sender.sendMessage(Lang.getMessage(
                    "commands.rollback.unsupported-action",
                    "action", actionName,
                    "player", player,
                    "location", location));
            return Result.SKIPPED;
        }

        final Location loc = entry.getLocation();
        if (loc == null || loc.getWorld() == null) {
            sender.sendMessage(Lang.getMessage(
                    "commands.rollback.unknown-location",
                    "action", actionName,
                    "player", player));
            return Result.FAILED;
        }

        final String slimefunId = entry.getSlimefunId();
        final SlimefunItem item = slimefunId == null ? null : SlimefunItem.getById(slimefunId);
        if (item == null) {
            sender.sendMessage(Lang.getMessage(
                    "commands.rollback.unknown-item",
                    "action", actionName,
                    "player", player,
                    "location", location,
                    "id", String.valueOf(slimefunId)));
            return Result.FAILED;
        }

        final String itemName = CommandManager.getName(item.getId());
        final Block block = loc.getBlock();

        if (action == Action.BLOCK_PLACE) {
            // Undo a placement: remove the Slimefun block that was placed.
            final SlimefunItem current = BlockStorage.check(block);
            if (current == null || !current.getId().equalsIgnoreCase(item.getId())) {
                sender.sendMessage(Lang.getMessage(
                        "commands.rollback.block-mismatch",
                        "action", actionName,
                        "player", player,
                        "location", location,
                        "item", itemName,
                        "id", item.getId()));
                return Result.FAILED;
            }

            BlockStorage.clearBlockInfo(block);
            block.setType(Material.AIR, false);
            markRolledBack(entry);
            sender.sendMessage(Lang.getMessage(
                    "commands.rollback.removed-block",
                    "item", itemName,
                    "id", item.getId(),
                    "location", location,
                    "player", player));
            return Result.SUCCESS;
        }

        // Undo a break: restore the Slimefun block that was broken.
        if (!block.getType().isAir() && !block.isLiquid()) {
            sender.sendMessage(Lang.getMessage(
                    "commands.rollback.location-occupied",
                    "action", actionName,
                    "player", player,
                    "location", location,
                    "item", itemName,
                    "id", item.getId()));
            return Result.FAILED;
        }

        final ItemStack itemStack = item.getItem();
        if (itemStack == null || itemStack.getType().isAir() || !itemStack.getType().isBlock()) {
            sender.sendMessage(Lang.getMessage(
                    "commands.rollback.not-placeable",
                    "action", actionName,
                    "player", player,
                    "location", location,
                    "item", itemName,
                    "id", item.getId()));
            return Result.FAILED;
        }

        block.setType(itemStack.getType(), false);
        BlockStorage.store(block, item.getId());
        markRolledBack(entry);
        sender.sendMessage(Lang.getMessage(
                "commands.rollback.restored-block",
                "item", itemName,
                "id", item.getId(),
                "location", location,
                "player", player));
        return Result.SUCCESS;
    }

    private static void markRolledBack(@NotNull LogEntry entry) {
        entry.markRolledBack();
        LogDao.updateLogStatus(entry);
    }

    private static @NotNull String actionName(@NotNull LogEntry entry) {
        final Action action = Action.of(entry.getAction());
        return action == null ? String.valueOf(entry.getAction()) : CommandManager.humanizeAction(action);
    }

    private static @NotNull String locationName(@NotNull LogEntry entry) {
        return LogEntry.getStringBlockLocation(entry.getLocation());
    }

    private enum Result {
        SUCCESS,
        SKIPPED,
        FAILED
    }
}
