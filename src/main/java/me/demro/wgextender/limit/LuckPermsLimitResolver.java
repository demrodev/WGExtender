package me.demro.wgextender.limit;

import me.demro.wgextender.config.ConfigManager;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.platform.PlayerAdapter;
import net.luckperms.api.query.QueryOptions;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;

/**
 * Определяет группу LuckPerms, чьи лимиты нужно применить к игроку.
 */
public final class LuckPermsLimitResolver {

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final LuckPerms luckPerms;
    private final PlayerAdapter<Player> playerAdapter;

    public LuckPermsLimitResolver(@NotNull JavaPlugin plugin, @NotNull ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
        this.luckPerms = LuckPermsProvider.get();
        this.playerAdapter = luckPerms.getPlayerAdapter(Player.class);
    }

    public @NotNull GroupLimit resolve(@NotNull Player player) {
        User user = user(player);
        if (user == null) {
            if (config.isDebug()) {
                plugin.getLogger().warning("WGExtender: LuckPerms User для " + player.getName()
                        + " ещё не загружен, применяются fallback-лимиты.");
            }
            return config.getFallbackLimit();
        }

        String primary = ConfigManager.normalizeGroup(user.getPrimaryGroup());
        if (config.getGroupSelectionMode() == GroupSelectionMode.PRIMARY) {
            GroupLimit primaryLimit = config.group(primary);
            return primaryLimit == null ? config.getFallbackLimit() : primaryLimit;
        }

        Set<String> inherited = inheritedGroupNames(player, user);
        inherited.add(primary);

        GroupLimit best = null;
        int bestWeight = Integer.MIN_VALUE;

        for (String name : new TreeSet<>(inherited)) {
            GroupLimit limit = config.group(name);
            if (limit == null) {
                continue;
            }

            int weight = groupWeight(name);
            boolean better = best == null
                    || weight > bestWeight
                    || weight == bestWeight && name.equals(primary);
            if (better) {
                best = limit;
                bestWeight = weight;
            }
        }

        if (best == null) {
            GroupLimit primaryLimit = config.group(primary);
            if (primaryLimit != null) {
                return primaryLimit;
            }
            if (config.isDebug()) {
                plugin.getLogger().info("WGExtender: у " + player.getName()
                        + " нет настроенной группы, применяются fallback-лимиты ("
                        + config.getFallbackLimit().getGroup() + ").");
            }
            return config.getFallbackLimit();
        }

        if (config.isDebug()) {
            plugin.getLogger().info("WGExtender: " + player.getName()
                    + " -> группа " + best.getGroup() + " (weight=" + bestWeight + ").");
        }
        return best;
    }

    public @NotNull String primaryGroup(@NotNull Player player) {
        User user = user(player);
        if (user == null) {
            return config.getFallbackLimit().getGroup();
        }
        return ConfigManager.normalizeGroup(user.getPrimaryGroup());
    }

    public @NotNull Set<String> groupNames(@NotNull Player player) {
        User user = user(player);
        if (user == null) {
            return Set.of(config.getFallbackLimit().getGroup());
        }
        Set<String> groups = inheritedGroupNames(player, user);
        groups.add(ConfigManager.normalizeGroup(user.getPrimaryGroup()));
        return Collections.unmodifiableSet(groups);
    }

    private User user(@NotNull Player player) {
        try {
            return playerAdapter.getUser(player);
        } catch (RuntimeException exception) {
            plugin.getLogger().warning("WGExtender: не удалось получить LuckPerms User для "
                    + player.getName() + ": " + exception.getMessage());
            return null;
        }
    }

    private @NotNull Set<String> inheritedGroupNames(@NotNull Player player, @NotNull User user) {
        try {
            QueryOptions options = playerAdapter.getQueryOptions(player);
            Set<String> groups = new LinkedHashSet<>();
            for (Group group : user.getInheritedGroups(options)) {
                groups.add(ConfigManager.normalizeGroup(group.getName()));
            }
            return groups;
        } catch (RuntimeException exception) {
            if (config.isDebug()) {
                plugin.getLogger().warning("WGExtender: не удалось прочитать наследование групп "
                        + player.getName() + ": " + exception.getMessage());
            }
            return new LinkedHashSet<>();
        }
    }

    private int groupWeight(@NotNull String groupName) {
        Group group = luckPerms.getGroupManager().getGroup(groupName);
        return group == null ? 0 : group.getWeight().orElse(0);
    }
}
