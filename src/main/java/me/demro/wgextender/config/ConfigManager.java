package me.demro.wgextender.config;

import lombok.Getter;
import me.demro.wgextender.limit.FlagPolicy;
import me.demro.wgextender.limit.GroupLimit;
import me.demro.wgextender.limit.GroupSelectionMode;
import me.demro.wgextender.limit.RegionScope;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Читает config.yml и хранит неизменяемый снимок настроек.
 */
@Getter
public final class ConfigManager {

    private static final String DEFAULT_GROUP = "default";

    private final JavaPlugin plugin;

    private String fallbackGroup = DEFAULT_GROUP;
    private GroupSelectionMode groupSelectionMode = GroupSelectionMode.HIGHEST_WEIGHT;
    private RegionScope regionScope = RegionScope.GLOBAL;
    private boolean enforceRedefine = true;
    private boolean allowFlagUnset = true;
    private boolean debug = false;

    private Map<String, GroupLimit> groups = Map.of();
    private GroupLimit fallbackLimit = GroupLimit.defaults(DEFAULT_GROUP);

    public ConfigManager(@NotNull JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();

        FileConfiguration configuration = plugin.getConfig();
        this.fallbackGroup = normalizeGroup(configuration.getString("settings.fallback-group", DEFAULT_GROUP));
        this.groupSelectionMode = GroupSelectionMode.parse(configuration.getString("settings.group-selection"));
        this.regionScope = RegionScope.parse(configuration.getString("settings.region-scope"));
        this.enforceRedefine = configuration.getBoolean("settings.enforce-redefine", true);
        this.allowFlagUnset = configuration.getBoolean("settings.allow-flag-unset", true);
        this.debug = configuration.getBoolean("settings.debug", false);

        Map<String, GroupLimit> parsed = new TreeMap<>();
        ConfigurationSection limits = configuration.getConfigurationSection("limits");
        if (limits != null) {
            for (String rawGroup : limits.getKeys(false)) {
                String group = normalizeGroup(rawGroup);
                ConfigurationSection section = limits.getConfigurationSection(rawGroup);
                if (section == null) {
                    plugin.getLogger().warning("WGExtender: секция limits." + rawGroup + " пропущена.");
                    continue;
                }
                if (parsed.containsKey(group)) {
                    plugin.getLogger().warning("WGExtender: группа '" + group
                            + "' указана несколько раз, используется последняя секция.");
                }
                parsed.put(group, parseGroup(group, section));
            }
        }

        if (parsed.isEmpty()) {
            plugin.getLogger().warning("WGExtender: в config.yml нет ни одной группы. "
                    + "Используются встроенные лимиты для группы default.");
            parsed.put(DEFAULT_GROUP, GroupLimit.defaults(DEFAULT_GROUP));
        }

        GroupLimit fallback = parsed.get(fallbackGroup);
        if (fallback == null) {
            fallback = parsed.get(DEFAULT_GROUP);
            if (fallback == null) {
                String first = parsed.keySet().iterator().next();
                fallback = parsed.get(first);
                plugin.getLogger().warning("WGExtender: группа fallback-group '" + fallbackGroup
                        + "' не найдена, используется '" + first + "'.");
            } else if (!fallbackGroup.equals(DEFAULT_GROUP)) {
                plugin.getLogger().warning("WGExtender: группа fallback-group '" + fallbackGroup
                        + "' не найдена, используется 'default'.");
            }
            this.fallbackGroup = fallback.getGroup();
        }

        this.groups = Collections.unmodifiableMap(parsed);
        this.fallbackLimit = fallback;
    }

    public @Nullable GroupLimit group(@NotNull String name) {
        return groups.get(normalizeGroup(name));
    }

    public @NotNull Map<String, GroupLimit> groups() {
        return groups;
    }

    public static @NotNull String normalizeGroup(@Nullable String group) {
        if (group == null || group.isBlank()) {
            return DEFAULT_GROUP;
        }
        return group.trim().toLowerCase(Locale.ROOT);
    }

    private @NotNull GroupLimit parseGroup(@NotNull String group, @NotNull ConfigurationSection section) {
        int maxRegions = section.getInt("max-regions", 3);
        long maxRegionVolume = section.getLong("max-region-volume", 10_000L);
        long maxTotalVolume = section.getLong("max-total-volume", 20_000L);

        if (maxRegions < -1) {
            plugin.getLogger().warning("WGExtender: limits." + group
                    + ".max-regions < -1, используется -1 (без ограничений).");
            maxRegions = -1;
        }
        if (maxRegionVolume < -1) {
            plugin.getLogger().warning("WGExtender: limits." + group
                    + ".max-region-volume < -1, используется -1 (без ограничений).");
            maxRegionVolume = -1;
        }
        if (maxTotalVolume < -1) {
            plugin.getLogger().warning("WGExtender: limits." + group
                    + ".max-total-volume < -1, используется -1 (без ограничений).");
            maxTotalVolume = -1;
        }

        ConfigurationSection flagsSection = section.getConfigurationSection("flags");
        Set<String> allowed = flagsSection == null
                ? Set.of()
                : readStringSet(flagsSection, "allow", "allowed");
        Set<String> denied = flagsSection == null
                ? Set.of()
                : readStringSet(flagsSection, "deny", "denied");

        return GroupLimit.builder()
                .group(group)
                .maxRegions(maxRegions)
                .maxRegionVolume(maxRegionVolume)
                .maxTotalVolume(maxTotalVolume)
                .flags(new FlagPolicy(allowed, denied))
                .build();
    }

    private @NotNull Set<String> readStringSet(@NotNull ConfigurationSection section,
                                               @NotNull String primaryPath,
                                               @NotNull String legacyPath) {
        List<String> values = section.getStringList(primaryPath);
        if (values.isEmpty()) {
            values = section.getStringList(legacyPath);
        }
        if (values.isEmpty()) {
            String raw = section.getString(primaryPath);
            if (raw != null && !raw.isBlank()) {
                values = List.of(raw.split(","));
            }
        }

        Set<String> result = new LinkedHashSet<>();
        for (String value : values) {
            if (value == null) {
                continue;
            }
            String normalized = value.trim().toLowerCase(Locale.ROOT);
            if (!normalized.isEmpty()) {
                result.add(normalized);
            }
        }
        return result;
    }
}
