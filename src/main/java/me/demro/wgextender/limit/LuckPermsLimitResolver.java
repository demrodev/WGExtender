package me.demro.wgextender.limit;

import me.demro.wgextender.config.ConfigManager;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.cacheddata.CachedMetaData;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.platform.PlayerAdapter;
import net.luckperms.api.query.QueryOptions;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;

/**
 * Resolves the effective limit profile for a player.
 *
 * <p>Contextual LuckPerms inheritance is used for group selection, then
 * per-world overrides from limits.yml, then optional context-aware meta
 * overrides are applied.</p>
 */
public final class LuckPermsLimitResolver {

    private static final String META_MAX_REGIONS = "wgextender.limit.max-regions";
    private static final String META_MAX_REGION_VOLUME = "wgextender.limit.max-region-volume";
    private static final String META_MAX_TOTAL_VOLUME = "wgextender.limit.max-total-volume";
    private static final String META_FLAGS_ALLOW = "wgextender.limit.flags.allow";
    private static final String META_FLAGS_DENY = "wgextender.limit.flags.deny";

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final LuckPerms luckPerms;
    private final PlayerAdapter<Player> playerAdapter;
    private final Set<String> warnedMetaValues = new LinkedHashSet<>();

    public LuckPermsLimitResolver(@NotNull JavaPlugin plugin, @NotNull ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
        this.luckPerms = LuckPermsProvider.get();
        this.playerAdapter = luckPerms.getPlayerAdapter(Player.class);
    }

    public @NotNull GroupLimit resolve(@NotNull Player player) {
        return resolve(player, player.getWorld());
    }

    public @NotNull GroupLimit resolve(@NotNull Player player, @Nullable World world) {
        User user = user(player);
        if (user == null) {
            if (config.isDebug()) {
                plugin.getLogger().warning("WGExtender: LuckPerms User for " + player.getName()
                        + " is not loaded; using fallback limits.");
            }
            return withWorld(config.getFallbackLimit(), world);
        }

        QueryOptions options = queryOptions(player);
        String primary = ConfigManager.normalizeGroup(user.getPrimaryGroup());
        String selectedGroup = selectGroup(player, user, options, primary);
        GroupLimit base = config.group(selectedGroup);
        if (base == null) {
            base = config.getFallbackLimit();
        }
        GroupLimit worldLimit = withWorld(base, world);
        GroupLimit effective = applyMeta(player, user, options, worldLimit);

        if (config.isDebug()) {
            plugin.getLogger().info("WGExtender: " + player.getName() + " -> group "
                    + effective.getGroup() + (world == null ? "" : " in " + world.getName())
                    + " (regions=" + effective.getMaxRegions() + ").");
        }
        return effective;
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
        Set<String> groups = inheritedGroupNames(user, queryOptions(player));
        groups.add(ConfigManager.normalizeGroup(user.getPrimaryGroup()));
        return Collections.unmodifiableSet(groups);
    }

    private @NotNull String selectGroup(@NotNull Player player,
                                        @NotNull User user,
                                        @NotNull QueryOptions options,
                                        @NotNull String primary) {
        if (config.getGroupSelectionMode() == GroupSelectionMode.PRIMARY) {
            return config.group(primary) != null ? primary : config.getFallbackLimit().getGroup();
        }

        Set<String> inherited = inheritedGroupNames(user, options);
        inherited.add(primary);

        String best = null;
        int bestWeight = Integer.MIN_VALUE;
        for (String name : new TreeSet<>(inherited)) {
            if (config.group(name) == null) {
                continue;
            }
            int weight = groupWeight(name);
            boolean better = best == null
                    || weight > bestWeight
                    || weight == bestWeight && name.equals(primary);
            if (better) {
                best = name;
                bestWeight = weight;
            }
        }

        if (best == null) {
            return config.group(primary) != null
                    ? primary
                    : config.getFallbackLimit().getGroup();
        }
        return best;
    }

    private @NotNull GroupLimit withWorld(@NotNull GroupLimit base, @Nullable World world) {
        if (world == null) {
            return base;
        }
        GroupLimit override = config.limitFor(base.getGroup(), world);
        return override == null ? base : override;
    }

    private @NotNull GroupLimit applyMeta(@NotNull Player player,
                                          @NotNull User user,
                                          @NotNull QueryOptions options,
                                          @NotNull GroupLimit base) {
        if (!config.isUseLuckPermsMeta()) {
            return base;
        }

        CachedMetaData meta;
        try {
            meta = user.getCachedData().getMetaData(options);
        } catch (RuntimeException exception) {
            if (config.isDebug()) {
                plugin.getLogger().warning("WGExtender: could not read LuckPerms meta for "
                        + player.getName() + ": " + exception.getMessage());
            }
            return base;
        }

        Integer maxRegions = parseIntMeta(player, meta, META_MAX_REGIONS);
        Long maxRegionVolume = parseLongMeta(player, meta, META_MAX_REGION_VOLUME);
        Long maxTotalVolume = parseLongMeta(player, meta, META_MAX_TOTAL_VOLUME);
        String allowRaw = meta.getMetaValue(META_FLAGS_ALLOW);
        String denyRaw = meta.getMetaValue(META_FLAGS_DENY);

        if (maxRegions == null && maxRegionVolume == null && maxTotalVolume == null
                && allowRaw == null && denyRaw == null) {
            return base;
        }

        Set<String> allowed = allowRaw == null
                ? base.getFlags().getAllowed()
                : parseFlagList(allowRaw);
        Set<String> denied = denyRaw == null
                ? base.getFlags().getDenied()
                : parseFlagList(denyRaw);

        return GroupLimit.builder()
                .group(base.getGroup())
                .maxRegions(maxRegions == null ? base.getMaxRegions() : maxRegions)
                .maxRegionVolume(maxRegionVolume == null ? base.getMaxRegionVolume() : maxRegionVolume)
                .maxTotalVolume(maxTotalVolume == null ? base.getMaxTotalVolume() : maxTotalVolume)
                .flags(new FlagPolicy(allowed, denied))
                .build();
    }

    private @Nullable Integer parseIntMeta(@NotNull Player player,
                                           @NotNull CachedMetaData meta,
                                           @NotNull String key) {
        String raw = meta.getMetaValue(key);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int value = Integer.parseInt(raw.trim());
            return Math.max(-1, value);
        } catch (NumberFormatException exception) {
            warnMeta(player, key, raw);
            return null;
        }
    }

    private @Nullable Long parseLongMeta(@NotNull Player player,
                                         @NotNull CachedMetaData meta,
                                         @NotNull String key) {
        String raw = meta.getMetaValue(key);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            long value = Long.parseLong(raw.trim());
            return Math.max(-1L, value);
        } catch (NumberFormatException exception) {
            warnMeta(player, key, raw);
            return null;
        }
    }

    private void warnMeta(@NotNull Player player, @NotNull String key, @NotNull String raw) {
        String warningKey = player.getUniqueId() + ":" + key + ":" + raw;
        if (warnedMetaValues.add(warningKey)) {
            plugin.getLogger().warning("WGExtender: invalid LuckPerms meta " + key
                    + "='" + raw + "' for " + player.getName() + "; ignored.");
        }
    }

    private @NotNull Set<String> parseFlagList(@NotNull String raw) {
        Set<String> values = new LinkedHashSet<>();
        for (String part : raw.split(",")) {
            String value = part.trim().toLowerCase(java.util.Locale.ROOT);
            if (!value.isEmpty()) {
                values.add(value);
            }
        }
        return values;
    }

    private User user(@NotNull Player player) {
        try {
            return playerAdapter.getUser(player);
        } catch (RuntimeException exception) {
            plugin.getLogger().warning("WGExtender: could not read LuckPerms User for "
                    + player.getName() + ": " + exception.getMessage());
            return null;
        }
    }

    private @NotNull QueryOptions queryOptions(@NotNull Player player) {
        try {
            return playerAdapter.getQueryOptions(player);
        } catch (RuntimeException exception) {
            return QueryOptions.defaultContextualOptions();
        }
    }

    private @NotNull Set<String> inheritedGroupNames(@NotNull User user,
                                                      @NotNull QueryOptions options) {
        try {
            Set<String> groups = new LinkedHashSet<>();
            for (Group group : user.getInheritedGroups(options)) {
                groups.add(ConfigManager.normalizeGroup(group.getName()));
            }
            return groups;
        } catch (RuntimeException exception) {
            if (config.isDebug()) {
                plugin.getLogger().warning("WGExtender: could not read inherited groups: "
                        + exception.getMessage());
            }
            return new LinkedHashSet<>();
        }
    }

    private int groupWeight(@NotNull String groupName) {
        Group group = luckPerms.getGroupManager().getGroup(groupName);
        return group == null ? 0 : group.getWeight().orElse(0);
    }
}
