package com.balugaq.slimefuncoreprotect.core.managers;

import com.balugaq.slimefuncoreprotect.api.permissions.BasePermission;
import com.balugaq.slimefuncoreprotect.api.permissions.CommandPermission;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Loads {@code permissions.yml} and checks the per-subcommand permissions.
 *
 * <p>Every subcommand can configure:
 *
 * <ul>
 *   <li>{@code basePermission}: {@code op} (default) or {@code none}
 *   <li>{@code extraPermission}: a list of permission nodes, all of which must be granted
 * </ul>
 *
 * <p>Missing commands / keys are automatically filled in from the bundled resource, and any unknown or broken value
 * falls back to the historical behaviour ({@code op}).
 */
public class PermissionManager {
    public static final String FILE_NAME = "permissions.yml";

    private final @NotNull JavaPlugin plugin;
    private final @NotNull File file;
    private final @NotNull Map<String, CommandPermission> permissions = new ConcurrentHashMap<>();
    private @Nullable FileConfiguration config;

    public PermissionManager(@NotNull JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), FILE_NAME);
        reload();
    }

    /**
     * Reloads {@code permissions.yml} from disk, adding any missing default entries.
     */
    public synchronized void reload() {
        final FileConfiguration existing = loadOrCreateFile();
        mergeDefaults(existing);
        this.config = existing;
        parsePermissions(existing);
    }

    /**
     * Checks whether the given sender is allowed to execute the given subcommand.
     *
     * @param sender  the sender
     * @param command the subcommand name, e.g. {@code inspect}
     * @return {@code true} if the sender has all required permissions
     */
    public boolean hasPermission(@NotNull CommandSender sender, @NotNull String command) {
        CommandPermission permission = permissions.get(command.toLowerCase(Locale.ROOT));
        if (permission == null && config != null) {
            // Fall back to reading the configuration directly, e.g. when the file was changed without a reload.
            ConfigurationSection section = config.getConfigurationSection("commands." + command);
            if (section != null) {
                permission = parsePermission(command, section);
            }
        }
        if (permission == null) {
            permission = CommandPermission.DEFAULT;
        }

        return permission.isAllowed(sender);
    }

    /**
     * @return an unmodifiable view of the loaded command permissions, keyed by lowercase subcommand name
     */
    public @NotNull Map<String, CommandPermission> getPermissions() {
        return Collections.unmodifiableMap(permissions);
    }

    public @NotNull File getFile() {
        return file;
    }

    private @NotNull FileConfiguration loadOrCreateFile() {
        if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
            plugin.getLogger().warning("Could not create data folder for " + FILE_NAME);
        }

        if (!file.exists()) {
            try {
                plugin.saveResource(FILE_NAME, false);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().log(Level.SEVERE, "The default permission file {0} does not exist in jar file!", FILE_NAME);
            }
        }

        return YamlConfiguration.loadConfiguration(file);
    }

    private void mergeDefaults(@NotNull FileConfiguration existing) {
        final InputStream inputStream = plugin.getResource(FILE_NAME);
        if (inputStream == null) {
            return;
        }

        final FileConfiguration defaults;
        try (InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
            defaults = YamlConfiguration.loadConfiguration(reader);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to read bundled " + FILE_NAME, e);
            return;
        }

        boolean changed = false;
        for (String key : defaults.getKeys(true)) {
            if (defaults.isConfigurationSection(key)) {
                continue;
            }
            if (!existing.contains(key)) {
                existing.set(key, defaults.get(key));
                changed = true;
            }
        }

        if (changed) {
            try {
                existing.save(file);
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Failed to save " + FILE_NAME, e);
            }
        }
    }

    private void parsePermissions(@NotNull FileConfiguration configuration) {
        permissions.clear();
        final ConfigurationSection commands = configuration.getConfigurationSection("commands");
        if (commands == null) {
            return;
        }

        for (String command : commands.getKeys(false)) {
            final ConfigurationSection section = commands.getConfigurationSection(command);
            if (section == null) {
                plugin.getLogger().warning("Invalid permission entry for command \"" + command + "\" in " + FILE_NAME + ", using default (op).");
                continue;
            }
            permissions.put(command.toLowerCase(Locale.ROOT), parsePermission(command, section));
        }
    }

    private @NotNull CommandPermission parsePermission(@NotNull String command, @NotNull ConfigurationSection section) {
        final String baseStr = section.getString("basePermission", "op");
        final BasePermission basePermission;
        try {
            basePermission = BasePermission.of(baseStr == null ? "op" : baseStr);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid basePermission \"" + baseStr + "\" for command \"" + command + "\" in " + FILE_NAME + ", using default (op).");
            return new CommandPermission(command, BasePermission.OP, parseExtraPermissions(command, section));
        }

        return new CommandPermission(command, basePermission, parseExtraPermissions(command, section));
    }

    private @NotNull List<String> parseExtraPermissions(@NotNull String command, @NotNull ConfigurationSection section) {
        final Object raw = section.get("extraPermission");
        if (raw == null) {
            return List.of();
        }

        final List<String> result = new ArrayList<>();
        if (raw instanceof String str) {
            // Be lenient and accept a single node instead of a list.
            if (!str.isBlank()) {
                result.add(str.trim());
            }
        } else if (raw instanceof List<?> list) {
            for (Object element : list) {
                if (element instanceof String str && !str.isBlank()) {
                    result.add(str.trim());
                } else if (element != null) {
                    plugin.getLogger().warning("Ignoring invalid extraPermission entry \"" + element + "\" for command \"" + command + "\" in " + FILE_NAME + ".");
                }
            }
        } else {
            plugin.getLogger().warning("Invalid extraPermission for command \"" + command + "\" in " + FILE_NAME + ", expected a list of permission nodes. Ignoring it.");
        }

        return result;
    }
}
