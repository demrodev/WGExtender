package me.demro.wgextender.config;

import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.apache.commons.text.StringSubstitutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import me.demro.wgextender.util.TextUtil;

/**
 * Загружает messages.yml и отправляет сообщения с плейсхолдерами.
 */
public final class MessageService {

    private final JavaPlugin plugin;

    @Getter
    private YamlConfiguration messages = new YamlConfiguration();
    @Getter
    private String prefix = "";

    public MessageService(@NotNull JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }

        YamlConfiguration loaded = YamlConfiguration.loadConfiguration(file);
        try (InputStream stream = plugin.getResource("messages.yml")) {
            if (stream != null) {
                try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                    YamlConfiguration defaults = YamlConfiguration.loadConfiguration(reader);
                    loaded.setDefaults(defaults);
                    loaded.options().copyDefaults(true);
                }
            }
        } catch (Exception exception) {
            plugin.getLogger().warning("WGExtender: не удалось прочитать встроенные сообщения: "
                    + exception.getMessage());
        }

        this.messages = loaded;
        this.prefix = loaded.getString("prefix", "");
    }

    public @NotNull String raw(@NotNull String key) {
        return messages.getString(key, "<red>Отсутствует сообщение: " + key);
    }

    public @NotNull String constant(@NotNull String key, @NotNull String fallback) {
        return messages.getString("constants." + key, fallback);
    }

    public @NotNull Component component(@NotNull String key, Object... placeholders) {
        return TextUtil.parse(apply(raw(key), placeholders));
    }

    public @NotNull Component componentFromRaw(@NotNull String raw, Object... placeholders) {
        return TextUtil.parse(apply(raw, placeholders));
    }

    public void send(@NotNull CommandSender sender, @NotNull String key, Object... placeholders) {
        sender.sendMessage(component(key, placeholders));
    }

    public void sendRaw(@NotNull CommandSender sender, @NotNull String raw, Object... placeholders) {
        sender.sendMessage(componentFromRaw(raw, placeholders));
    }

    public void sendList(@NotNull CommandSender sender, @NotNull String key, Object... placeholders) {
        List<String> lines = messages.getStringList(key);
        if (lines.isEmpty()) {
            String single = messages.getString(key);
            if (single != null) {
                sendRaw(sender, single, placeholders);
            }
            return;
        }
        for (String line : lines) {
            sendRaw(sender, line, placeholders);
        }
    }

    public @NotNull List<String> rawList(@NotNull String key) {
        return Collections.unmodifiableList(messages.getStringList(key));
    }

    public @NotNull Map<String, Object> placeholders(Object... placeholders) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("prefix", prefix);

        if (placeholders == null) {
            return values;
        }
        if (placeholders.length % 2 != 0) {
            throw new IllegalArgumentException("Плейсхолдеры должны идти парами: ключ, значение.");
        }

        for (int index = 0; index < placeholders.length; index += 2) {
            Object key = placeholders[index];
            if (key == null) {
                continue;
            }
            Object value = placeholders[index + 1];
            values.put(String.valueOf(key), value == null ? "" : value);
        }
        return values;
    }

    private @NotNull String apply(@NotNull String raw, Object... placeholders) {
        StringSubstitutor substitutor = new StringSubstitutor(placeholders(placeholders), "{", "}");
        substitutor.setEnableUndefinedVariableException(false);
        return substitutor.replace(raw);
    }
}
