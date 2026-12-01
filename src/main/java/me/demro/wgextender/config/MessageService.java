package me.demro.wgextender.config;

import lombok.Getter;
import me.demro.wgextender.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.apache.commons.text.StringSubstitutor;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Loads language files and resolves messages per player.
 *
 * <p>Bundled languages live in {@code lang/<code>.yml}. Player choices are
 * stored in the player's persistent data container; when no choice is stored,
 * the client locale can be used as a fallback.</p>
 */
public final class MessageService {

    private static final List<String> BUNDLED_LANGUAGES = List.of("en", "ru");
    private static final String MISSING_PREFIX = "<red>Missing message: ";

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final File languageDirectory;
    private final NamespacedKey languageKey;
    private final Map<String, YamlConfiguration> bundles = new LinkedHashMap<>();

    @Getter
    private YamlConfiguration fallbackBundle = new YamlConfiguration();
    @Getter
    private String defaultLanguage = "en";

    public MessageService(@NotNull JavaPlugin plugin, @NotNull ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
        this.languageDirectory = new File(plugin.getDataFolder(), "lang");
        this.languageKey = new NamespacedKey(plugin, "language");
    }

    public void load() {
        if (!languageDirectory.exists() && !languageDirectory.mkdirs()) {
            plugin.getLogger().warning("WGExtender: could not create the lang directory.");
        }

        for (String code : BUNDLED_LANGUAGES) {
            File file = new File(languageDirectory, code + ".yml");
            if (!file.exists() && plugin.getResource("lang/" + code + ".yml") != null) {
                plugin.saveResource("lang/" + code + ".yml", false);
            }
        }

        Map<String, YamlConfiguration> loadedBundles = new LinkedHashMap<>();
        File[] files = languageDirectory.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                String code = file.getName().substring(0, file.getName().length() - 4)
                        .toLowerCase(Locale.ROOT);
                YamlConfiguration loaded = YamlConfiguration.loadConfiguration(file);
                YamlConfiguration defaults = loadBundledDefaults(code);
                if (defaults != null) {
                    loaded.setDefaults(defaults);
                    loaded.options().copyDefaults(true);
                }
                loadedBundles.put(code, loaded);
            }
        }

        if (loadedBundles.isEmpty()) {
            YamlConfiguration fallback = loadBundledDefaults("en");
            if (fallback == null) {
                throw new IllegalStateException("No bundled language files were found.");
            }
            loadedBundles.put("en", fallback);
        }

        this.bundles.clear();
        this.bundles.putAll(loadedBundles);
        this.defaultLanguage = ConfigManager.normalizeLanguage(config.getDefaultLanguage());
        if (!bundles.containsKey(defaultLanguage)) {
            if (bundles.containsKey("en")) {
                this.defaultLanguage = "en";
            } else {
                this.defaultLanguage = bundles.keySet().iterator().next();
            }
            plugin.getLogger().warning("WGExtender: language '" + config.getDefaultLanguage()
                    + "' was not found; using '" + defaultLanguage + "'.");
        }
        this.fallbackBundle = bundles.get(defaultLanguage);

        File legacy = new File(plugin.getDataFolder(), "messages.yml");
        if (legacy.exists()) {
            plugin.getLogger().info("WGExtender: messages.yml is no longer used; messages are now in lang/*.yml.");
        }

        if (config.isDebug()) {
            plugin.getLogger().info("WGExtender: loaded languages " + bundles.keySet()
                    + ", default " + defaultLanguage + ".");
        }
    }

    private @Nullable YamlConfiguration loadBundledDefaults(@NotNull String code) {
        try (InputStream stream = plugin.getResource("lang/" + code + ".yml")) {
            if (stream == null) {
                return null;
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return YamlConfiguration.loadConfiguration(reader);
            }
        } catch (Exception exception) {
            plugin.getLogger().warning("WGExtender: could not read bundled language " + code
                    + ": " + exception.getMessage());
            return null;
        }
    }

    public @NotNull String language(@NotNull CommandSender sender) {
        if (sender instanceof Player player) {
            return playerLanguage(player);
        }
        return defaultLanguage;
    }

    public @NotNull String playerLanguage(@NotNull Player player) {
        String stored = player.getPersistentDataContainer().get(languageKey, PersistentDataType.STRING);
        if (stored != null && !stored.isBlank()) {
            if (stored.equalsIgnoreCase("auto")) {
                return config.isAutoDetectPlayerLocale() ? detectClientLanguage(player) : defaultLanguage;
            }
            String normalized = ConfigManager.normalizeLanguage(stored);
            if (bundles.containsKey(normalized)) {
                return normalized;
            }
        }

        if (config.isAutoDetectPlayerLocale()) {
            return detectClientLanguage(player);
        }
        return defaultLanguage;
    }

    public boolean supportsLanguage(@NotNull String code) {
        return code.equalsIgnoreCase("auto") || bundles.containsKey(ConfigManager.normalizeLanguage(code));
    }

    public void setPlayerLanguage(@NotNull Player player, @NotNull String code) {
        if (code.equalsIgnoreCase("auto")) {
            player.getPersistentDataContainer().remove(languageKey);
            return;
        }

        String normalized = ConfigManager.normalizeLanguage(code);
        if (!bundles.containsKey(normalized)) {
            throw new IllegalArgumentException("Unsupported language: " + code);
        }
        player.getPersistentDataContainer().set(languageKey, PersistentDataType.STRING, normalized);
    }

    public @NotNull Set<String> availableLanguages() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(bundles.keySet()));
    }

    private @NotNull String detectClientLanguage(@NotNull Player player) {
        String clientLanguage = player.locale().getLanguage().toLowerCase(Locale.ROOT);
        return bundles.containsKey(clientLanguage) ? clientLanguage : defaultLanguage;
    }

    public @NotNull String raw(@NotNull CommandSender sender, @NotNull String key) {
        YamlConfiguration bundle = bundleFor(sender);
        String value = bundle.getString(key);
        if (value == null && bundle != fallbackBundle) {
            value = fallbackBundle.getString(key);
        }
        return value == null ? MISSING_PREFIX + key : value;
    }

    public @NotNull String constant(@NotNull CommandSender sender,
                                    @NotNull String key,
                                    @NotNull String fallback) {
        YamlConfiguration bundle = bundleFor(sender);
        String value = bundle.getString("constants." + key);
        if (value == null && bundle != fallbackBundle) {
            value = fallbackBundle.getString("constants." + key);
        }
        return value == null ? fallback : value;
    }

    public @NotNull String text(@NotNull CommandSender sender,
                                @NotNull String key,
                                Object... placeholders) {
        return apply(sender, raw(sender, key), placeholders);
    }

    public @NotNull Component component(@NotNull CommandSender sender,
                                        @NotNull String key,
                                        Object... placeholders) {
        return TextUtil.parse(text(sender, key, placeholders));
    }

    public @NotNull Component componentFromRaw(@NotNull CommandSender sender,
                                               @NotNull String raw,
                                               Object... placeholders) {
        return TextUtil.parse(apply(sender, raw, placeholders));
    }

    public @NotNull List<Component> lore(@NotNull CommandSender sender,
                                         @NotNull String key,
                                         Object... placeholders) {
        YamlConfiguration bundle = bundleFor(sender);
        List<String> lines = bundle.getStringList(key);
        if (lines.isEmpty() && bundle != fallbackBundle) {
            lines = fallbackBundle.getStringList(key);
        }
        if (lines.isEmpty()) {
            String single = raw(sender, key);
            if (single.startsWith(MISSING_PREFIX)) {
                return List.of();
            }
            return List.of(TextUtil.parse(apply(sender, single, placeholders)));
        }

        List<Component> components = new ArrayList<>(lines.size());
        for (String line : lines) {
            components.add(TextUtil.parse(apply(sender, line, placeholders)));
        }
        return components;
    }

    public void send(@NotNull CommandSender sender, @NotNull String key, Object... placeholders) {
        sender.sendMessage(component(sender, key, placeholders));
    }

    public void sendRaw(@NotNull CommandSender sender, @NotNull String raw, Object... placeholders) {
        sender.sendMessage(componentFromRaw(sender, raw, placeholders));
    }

    public void sendList(@NotNull CommandSender sender, @NotNull String key, Object... placeholders) {
        YamlConfiguration bundle = bundleFor(sender);
        List<String> lines = bundle.getStringList(key);
        if (lines.isEmpty() && bundle != fallbackBundle) {
            lines = fallbackBundle.getStringList(key);
        }
        if (lines.isEmpty()) {
            String single = bundle.getString(key);
            if (single == null && bundle != fallbackBundle) {
                single = fallbackBundle.getString(key);
            }
            if (single != null) {
                sendRaw(sender, single, placeholders);
            }
            return;
        }
        for (String line : lines) {
            sendRaw(sender, line, placeholders);
        }
    }

    private @NotNull YamlConfiguration bundleFor(@NotNull CommandSender sender) {
        String language = sender instanceof Player player ? playerLanguage(player) : defaultLanguage;
        YamlConfiguration bundle = bundles.get(language);
        return bundle == null ? fallbackBundle : bundle;
    }

    private @NotNull String apply(@NotNull CommandSender sender,
                                  @NotNull String raw,
                                  Object... placeholders) {
        YamlConfiguration bundle = bundleFor(sender);
        Map<String, Object> values = new LinkedHashMap<>();
        String prefix = bundle.getString("prefix");
        if (prefix == null && bundle != fallbackBundle) {
            prefix = fallbackBundle.getString("prefix", "");
        }
        values.put("prefix", prefix == null ? "" : prefix);

        if (placeholders != null) {
            if (placeholders.length % 2 != 0) {
                throw new IllegalArgumentException("Placeholders must be key/value pairs.");
            }
            for (int index = 0; index < placeholders.length; index += 2) {
                Object key = placeholders[index];
                if (key == null) {
                    continue;
                }
                Object value = placeholders[index + 1];
                values.put(String.valueOf(key), value == null ? "" : value);
            }
        }

        StringSubstitutor substitutor = new StringSubstitutor(values, "{", "}");
        substitutor.setEnableUndefinedVariableException(false);
        return substitutor.replace(raw);
    }
}
