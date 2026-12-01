package me.demro.wgextender.gui;

import me.demro.wgextender.config.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Temporary chat input used by the limits GUI for exact values and group names.
 */
public final class ChatInputService implements Listener {

    private final JavaPlugin plugin;
    private final MessageService messages;
    private final Map<UUID, Consumer<String>> pending = new HashMap<>();

    public ChatInputService(@NotNull JavaPlugin plugin, @NotNull MessageService messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    public void request(@NotNull Player player,
                        @NotNull String promptKey,
                        @NotNull Consumer<String> callback,
                        Object... placeholders) {
        pending.put(player.getUniqueId(), callback);
        player.closeInventory();
        messages.send(player, promptKey, placeholders);
    }

    public void clear() {
        pending.clear();
    }

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(@NotNull AsyncPlayerChatEvent event) {
        Consumer<String> callback = pending.remove(event.getPlayer().getUniqueId());
        if (callback == null) {
            return;
        }

        event.setCancelled(true);
        Player player = event.getPlayer();
        String input = event.getMessage().trim();
        boolean cancelled = input.equalsIgnoreCase("cancel")
                || input.equalsIgnoreCase("отмена")
                || input.equalsIgnoreCase("отменить");

        Bukkit.getScheduler().runTask(plugin, () -> {
            try {
                if (cancelled) {
                    messages.send(player, "gui.input.cancelled");
                    callback.accept(null);
                } else {
                    callback.accept(input);
                }
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.WARNING,
                        "WGExtender: GUI input callback failed for " + player.getName(), throwable);
            }
        });
    }

    @EventHandler
    public void onQuit(@NotNull PlayerQuitEvent event) {
        pending.remove(event.getPlayer().getUniqueId());
    }
}
