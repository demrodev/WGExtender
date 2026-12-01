package me.demro.wgextender.config;

import lombok.Getter;
import me.demro.wgextender.limit.FlagPolicy;
import me.demro.wgextender.limit.GroupLimit;
import me.demro.wgextender.limit.GroupSelectionMode;
import me.demro.wgextender.limit.RegionScope;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Reads config.yml and limits.yml and keeps an immutable snapshot of settings and limits.
 */
@Getter
public final class ConfigManager {

    private static final String DEFAULT_GROUP = "default";

    private final JavaPlugin plugin;
    private final File limitsFile;

    private String fallbackGroup = DEFAULT_GROUP;
    private GroupSelectionMode groupSelectionMode = GroupSelectionMode.HIGHEST_WEIGHT;
    private RegionScope regionScope = RegionScope.GLOBAL;
    private boolean enforceRedefine = true;
    private boolean allowFlagUnset = true;
    private boolean debug = false;
    private boolean useLuckPermsMeta = true;

    private String defaultLanguage = "en";
    private boolean autoDetectPlayerLocale = true;
    private boolean allowPlayerLanguageChange = true;

    private boolean selectionVisualizerEnabled = true;
    private long selectionVisualizerIntervalTicks = 10L;
    private double selectionVisualizerSpacing = 1.0D;
    private int selectionVisualizerMaxParticles = 512;
    private double selectionVisualizerMaxDistance = 128.0D;
    private int selectionVisualizerDustColor = 0x00E5FF;
    private float selectionVisualizerDustSize = 1.0F;

    private Map<String, GroupLimit> groups = Map.of();
    private Map<String, Map<String, GroupLimit>> worldLimits = Map.of();
    private GroupLimit fallbackLimit = GroupLimit.defaults(DEFAULT_GROUP);

    public ConfigManager(@NotNull JavaPlugin plugin) {
        this.plugin = plugin;
        this.limitsFile = new File(plugin.getDataFolder(), "limits.yml");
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
        this.useLuckPermsMeta = configuration.getBoolean("settings.use-luckperms-meta", true);

        this.defaultLanguage = normalizeLanguage(
                configuration.getString("localization.default-language", "en"));
        this.autoDetectPlayerLocale = configuration.getBoolean(
                "localization.auto-detect-player-locale", true);
        this.allowPlayerLanguageChange = configuration.getBoolean(
                "localization.allow-player-language-change", true);

        this.selectionVisualizerEnabled = configuration.getBoolean("selection-visualizer.enabled", true);
        this.selectionVisualizerIntervalTicks = clamp(
                configuration.getLong("selection-visualizer.update-interval-ticks", 10L), 2L, 200L);
        this.selectionVisualizerSpacing = clamp(
                configuration.getDouble("selection-visualizer.spacing", 1.0D), 0.25D, 16.0D);
        this.selectionVisualizerMaxParticles = clamp(
                configuration.getInt("selection-visualizer.max-particles", 512), 8, 5000);
        this.selectionVisualizerMaxDistance = clamp(
                configuration.getDouble("selection-visualizer.max-selection-distance", 128.0D),
                0.0D, 1024.0D);
        this.selectionVisualizerDustColor = parseColor(
                configuration.getString("selection-visualizer.dust-color", "#00E5FF"));
        this.selectionVisualizerDustSize = (float) clamp(
                configuration.getDouble("selection-visualizer.dust-size", 1.0D), 0.1D, 4.0D);

        loadLimits();
    }

    public void loadLimits() {
        ensureLimitsFile();
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration(limitsFile);

        Map<String, GroupLimit> parsedGroups = new TreeMap<>();
        ConfigurationSection limits = configuration.getConfigurationSection("limits");
        if (limits != null) {
            for (String rawGroup : limits.getKeys(false)) {
                String group = normalizeGroup(rawGroup);
                ConfigurationSection section = limits.getConfigurationSection(rawGroup);
                if (section == null) {
                    plugin.getLogger().warning("WGExtender: limits." + rawGroup + " is not a section, skipped.");
                    continue;
                }
                if (parsedGroups.containsKey(group)) {
                    plugin.getLogger().warning("WGExtender: group '" + group
                            + "' is configured more than once; using the last section.");
                }
                parsedGroups.put(group, parseGroup(group, section));
            }
        }

        if (parsedGroups.isEmpty()) {
            plugin.getLogger().warning("WGExtender: limits.yml has no groups. "
                    + "Using built-in limits for the default group.");
            parsedGroups.put(DEFAULT_GROUP, GroupLimit.defaults(DEFAULT_GROUP));
        }

        Map<String, Map<String, GroupLimit>> parsedWorlds = parseWorldLimits(configuration, parsedGroups);

        this.groups = Collections.unmodifiableMap(parsedGroups);
        this.worldLimits = immutableWorldLimits(parsedWorlds);
        updateFallback();
    }

    public @Nullable GroupLimit group(@NotNull String name) {
        return groups.get(normalizeGroup(name));
    }

    public @NotNull Map<String, GroupLimit> groups() {
        return groups;
    }

    public @Nullable GroupLimit worldGroupLimit(@NotNull String world, @NotNull String group) {
        Map<String, GroupLimit> byGroup = worldLimits.get(normalizeWorld(world));
        return byGroup == null ? null : byGroup.get(normalizeGroup(group));
    }

    public boolean hasWorldOverride(@NotNull String world, @NotNull String group) {
        return worldGroupLimit(world, group) != null;
    }

    public @Nullable GroupLimit limitFor(@NotNull String group, @Nullable World world) {
        GroupLimit base = group(group);
        if (base == null) {
            return null;
        }
        if (world != null) {
            GroupLimit override = worldGroupLimit(world.getName(), group);
            if (override != null) {
                return override;
            }
        }
        return base;
    }

    public void saveGroup(@NotNull GroupLimit limit) {
        String group = normalizeGroup(limit.getGroup());
        GroupLimit normalized = copyWithGroup(limit, group);

        Map<String, GroupLimit> updatedGroups = new TreeMap<>(groups);
        updatedGroups.put(group, normalized);
        Map<String, Map<String, GroupLimit>> updatedWorlds = copyWorldLimits();

        persistLimits(updatedGroups, updatedWorlds);
        this.groups = Collections.unmodifiableMap(updatedGroups);
        this.worldLimits = immutableWorldLimits(updatedWorlds);
        updateFallback();
    }

    public void deleteGroup(@NotNull String group) {
        String normalized = normalizeGroup(group);
        if (!groups.containsKey(normalized)) {
            return;
        }
        if (groups.size() <= 1) {
            throw new IllegalArgumentException("The last limit group cannot be deleted.");
        }

        Map<String, GroupLimit> updatedGroups = new TreeMap<>(groups);
        updatedGroups.remove(normalized);
        Map<String, Map<String, GroupLimit>> updatedWorlds = copyWorldLimits();
        updatedWorlds.values().forEach(byGroup -> byGroup.remove(normalized));

        persistLimits(updatedGroups, updatedWorlds);
        this.groups = Collections.unmodifiableMap(updatedGroups);
        this.worldLimits = immutableWorldLimits(updatedWorlds);
        updateFallback();
    }

    public void saveWorldGroup(@NotNull String world, @NotNull GroupLimit limit) {
        String worldKey = normalizeWorld(world);
        String group = normalizeGroup(limit.getGroup());
        if (!groups.containsKey(group)) {
            throw new IllegalArgumentException("Base group '" + group + "' does not exist.");
        }

        Map<String, GroupLimit> updatedGroups = new TreeMap<>(groups);
        Map<String, Map<String, GroupLimit>> updatedWorlds = copyWorldLimits();
        updatedWorlds.computeIfAbsent(worldKey, ignored -> new TreeMap<>())
                .put(group, copyWithGroup(limit, group));

        persistLimits(updatedGroups, updatedWorlds);
        this.groups = Collections.unmodifiableMap(updatedGroups);
        this.worldLimits = immutableWorldLimits(updatedWorlds);
        updateFallback();
    }

    public void deleteWorldGroup(@NotNull String world, @NotNull String group) {
        String worldKey = normalizeWorld(world);
        String normalizedGroup = normalizeGroup(group);
        Map<String, Map<String, GroupLimit>> updatedWorlds = copyWorldLimits();
        Map<String, GroupLimit> byGroup = updatedWorlds.get(worldKey);
        if (byGroup == null || byGroup.remove(normalizedGroup) == null) {
            return;
        }
        if (byGroup.isEmpty()) {
            updatedWorlds.remove(worldKey);
        }

        persistLimits(new TreeMap<>(groups), updatedWorlds);
        this.worldLimits = immutableWorldLimits(updatedWorlds);
        updateFallback();
    }

    public static @NotNull String normalizeGroup(@Nullable String group) {
        if (group == null || group.isBlank()) {
            return DEFAULT_GROUP;
        }
        return group.trim().toLowerCase(Locale.ROOT);
    }

    public static @NotNull String normalizeWorld(@Nullable String world) {
        if (world == null || world.isBlank()) {
            return "";
        }
        return world.trim().toLowerCase(Locale.ROOT);
    }

    public static @NotNull String normalizeLanguage(@Nullable String language) {
        if (language == null || language.isBlank()) {
            return "en";
        }
        return language.trim().toLowerCase(Locale.ROOT);
    }

    private @NotNull Map<String, Map<String, GroupLimit>> parseWorldLimits(
            @NotNull YamlConfiguration configuration,
            @NotNull Map<String, GroupLimit> baseGroups) {
        Map<String, Map<String, GroupLimit>> result = new TreeMap<>();
        ConfigurationSection worlds = configuration.getConfigurationSection("world-limits");
        if (worlds == null) {
            return result;
        }

        for (String rawWorld : worlds.getKeys(false)) {
            ConfigurationSection worldSection = worlds.getConfigurationSection(rawWorld);
            if (worldSection == null) {
                plugin.getLogger().warning("WGExtender: world-limits." + rawWorld
                        + " is not a section, skipped.");
                continue;
            }
            String worldKey = normalizeWorld(rawWorld);
            Map<String, GroupLimit> byGroup = new TreeMap<>();

            for (String rawGroup : worldSection.getKeys(false)) {
                String group = normalizeGroup(rawGroup);
                GroupLimit base = baseGroups.get(group);
                if (base == null) {
                    plugin.getLogger().warning("WGExtender: world-limits." + rawWorld + "." + rawGroup
                            + " has no base group in limits.yml, skipped.");
                    continue;
                }
                ConfigurationSection section = worldSection.getConfigurationSection(rawGroup);
                if (section == null) {
                    plugin.getLogger().warning("WGExtender: world-limits." + rawWorld + "." + rawGroup
                            + " is not a section, skipped.");
                    continue;
                }
                byGroup.put(group, parseWorldGroup(base, section));
            }

            if (!byGroup.isEmpty()) {
                result.put(worldKey, byGroup);
            }
        }
        return result;
    }

    private @NotNull GroupLimit parseGroup(@NotNull String group, @NotNull ConfigurationSection section) {
        int maxRegions = section.getInt("max-regions", 3);
        long maxRegionVolume = section.getLong("max-region-volume", 10_000L);
        long maxTotalVolume = section.getLong("max-total-volume", 20_000L);

        if (maxRegions < -1) {
            plugin.getLogger().warning("WGExtender: limits." + group
                    + ".max-regions < -1; using -1 (unlimited).");
            maxRegions = -1;
        }
        if (maxRegionVolume < -1) {
            plugin.getLogger().warning("WGExtender: limits." + group
                    + ".max-region-volume < -1; using -1 (unlimited).");
            maxRegionVolume = -1;
        }
        if (maxTotalVolume < -1) {
            plugin.getLogger().warning("WGExtender: limits." + group
                    + ".max-total-volume < -1; using -1 (unlimited).");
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

    private @NotNull GroupLimit parseWorldGroup(@NotNull GroupLimit base,
                                                @NotNull ConfigurationSection section) {
        int maxRegions = section.isSet("max-regions")
                ? section.getInt("max-regions")
                : base.getMaxRegions();
        long maxRegionVolume = section.isSet("max-region-volume")
                ? section.getLong("max-region-volume")
                : base.getMaxRegionVolume();
        long maxTotalVolume = section.isSet("max-total-volume")
                ? section.getLong("max-total-volume")
                : base.getMaxTotalVolume();

        if (maxRegions < -1) {
            maxRegions = -1;
        }
        if (maxRegionVolume < -1) {
            maxRegionVolume = -1;
        }
        if (maxTotalVolume < -1) {
            maxTotalVolume = -1;
        }

        FlagPolicy flags = base.getFlags();
        ConfigurationSection flagsSection = section.getConfigurationSection("flags");
        if (flagsSection != null) {
            boolean hasAllow = flagsSection.isSet("allow") || flagsSection.isSet("allowed");
            boolean hasDeny = flagsSection.isSet("deny") || flagsSection.isSet("denied");
            if (hasAllow || hasDeny) {
                Set<String> allowed = hasAllow
                        ? readStringSet(flagsSection, "allow", "allowed")
                        : base.getFlags().getAllowed();
                Set<String> denied = hasDeny
                        ? readStringSet(flagsSection, "deny", "denied")
                        : base.getFlags().getDenied();
                flags = new FlagPolicy(allowed, denied);
            }
        }

        return GroupLimit.builder()
                .group(base.getGroup())
                .maxRegions(maxRegions)
                .maxRegionVolume(maxRegionVolume)
                .maxTotalVolume(maxTotalVolume)
                .flags(flags)
                .build();
    }

    private void ensureLimitsFile() {
        if (limitsFile.exists()) {
            return;
        }

        if (limitsFile.getParentFile() != null) {
            limitsFile.getParentFile().mkdirs();
        }

        // Migrate limits from the old config.yml location when upgrading.
        if (plugin.getConfig().isConfigurationSection("limits")) {
            YamlConfiguration migrated = new YamlConfiguration();
            migrated.set("limits", plugin.getConfig().getConfigurationSection("limits"));
            if (plugin.getConfig().isConfigurationSection("world-limits")) {
                migrated.set("world-limits", plugin.getConfig().getConfigurationSection("world-limits"));
            }
            try {
                migrated.save(limitsFile);
                plugin.getLogger().info("WGExtender: limits migrated from config.yml to limits.yml.");
                return;
            } catch (IOException exception) {
                throw new IllegalStateException("Could not migrate limits.yml", exception);
            }
        }

        if (plugin.getResource("limits.yml") == null) {
            throw new IllegalStateException("Bundled limits.yml resource is missing.");
        }
        plugin.saveResource("limits.yml", false);
    }

    private void persistLimits(@NotNull Map<String, GroupLimit> groups,
                               @NotNull Map<String, Map<String, GroupLimit>> worlds) {
        YamlConfiguration configuration = new YamlConfiguration();
        ConfigurationSection limitsSection = configuration.createSection("limits");
        for (Map.Entry<String, GroupLimit> entry : groups.entrySet()) {
            writeGroup(limitsSection.createSection(entry.getKey()), entry.getValue());
        }

        ConfigurationSection worldsSection = configuration.createSection("world-limits");
        for (Map.Entry<String, Map<String, GroupLimit>> worldEntry : worlds.entrySet()) {
            ConfigurationSection worldSection = worldsSection.createSection(worldEntry.getKey());
            for (Map.Entry<String, GroupLimit> groupEntry : worldEntry.getValue().entrySet()) {
                writeGroup(worldSection.createSection(groupEntry.getKey()), groupEntry.getValue());
            }
        }

        try {
            configuration.save(limitsFile);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not save limits.yml", exception);
        }
    }

    private void writeGroup(@NotNull ConfigurationSection section, @NotNull GroupLimit limit) {
        section.set("max-regions", limit.getMaxRegions());
        section.set("max-region-volume", limit.getMaxRegionVolume());
        section.set("max-total-volume", limit.getMaxTotalVolume());

        ConfigurationSection flags = section.createSection("flags");
        flags.set("allow", List.copyOf(limit.getFlags().getAllowed()));
        flags.set("deny", List.copyOf(limit.getFlags().getDenied()));
    }

    private void updateFallback() {
        GroupLimit fallback = groups.get(fallbackGroup);
        if (fallback == null) {
            fallback = groups.get(DEFAULT_GROUP);
            if (fallback == null) {
                if (groups.isEmpty()) {
                    fallback = GroupLimit.defaults(DEFAULT_GROUP);
                    groups = Map.of(DEFAULT_GROUP, fallback);
                    fallbackGroup = DEFAULT_GROUP;
                } else {
                    String first = groups.keySet().iterator().next();
                    fallback = groups.get(first);
                    fallbackGroup = first;
                }
            } else {
                fallbackGroup = DEFAULT_GROUP;
            }
        }
        this.fallbackLimit = fallback;
    }

    private @NotNull GroupLimit copyWithGroup(@NotNull GroupLimit limit, @NotNull String group) {
        return GroupLimit.builder()
                .group(group)
                .maxRegions(limit.getMaxRegions())
                .maxRegionVolume(limit.getMaxRegionVolume())
                .maxTotalVolume(limit.getMaxTotalVolume())
                .flags(limit.getFlags())
                .build();
    }

    private @NotNull Map<String, Map<String, GroupLimit>> copyWorldLimits() {
        Map<String, Map<String, GroupLimit>> copy = new TreeMap<>();
        for (Map.Entry<String, Map<String, GroupLimit>> entry : worldLimits.entrySet()) {
            copy.put(entry.getKey(), new TreeMap<>(entry.getValue()));
        }
        return copy;
    }

    private @NotNull Map<String, Map<String, GroupLimit>> immutableWorldLimits(
            @NotNull Map<String, Map<String, GroupLimit>> source) {
        Map<String, Map<String, GroupLimit>> copy = new TreeMap<>();
        for (Map.Entry<String, Map<String, GroupLimit>> entry : source.entrySet()) {
            copy.put(entry.getKey(), Collections.unmodifiableMap(new TreeMap<>(entry.getValue())));
        }
        return Collections.unmodifiableMap(copy);
    }

    private long clamp(long value, long min, long max) {
        return Math.max(min, Math.min(max, value));
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private int parseColor(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return 0x00E5FF;
        }

        String value = raw.trim();
        if (value.startsWith("#")) {
            value = value.substring(1);
        } else if (value.startsWith("0x") || value.startsWith("0X")) {
            value = value.substring(2);
        }

        try {
            return Integer.parseInt(value, 16) & 0xFFFFFF;
        } catch (NumberFormatException exception) {
            plugin.getLogger().warning("WGExtender: invalid selection-visualizer.dust-color '"
                    + raw + "', using #00E5FF.");
            return 0x00E5FF;
        }
    }

    private @NotNull Set<String> readStringSet(@NotNull ConfigurationSection section,
                                               @NotNull String primaryPath,
                                               @NotNull String legacyPath) {
        List<String> values = section.getStringList(primaryPath);
        if (values.isEmpty()) {
            values = section.getStringList(legacyPath);
        }
        if (values.isEmpty() && section.isString(primaryPath)) {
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
