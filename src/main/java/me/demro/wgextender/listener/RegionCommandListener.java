package me.demro.wgextender.listener;

import me.demro.wgextender.config.MessageService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.logging.Level;

/**
 * Перехватывает команды WorldGuard до их выполнения.
 */
public final class RegionCommandListener implements Listener {

    private final JavaPlugin plugin;
    private final RegionCommandGuard guard;
    private final MessageService messages;

    public RegionCommandListener(@NotNull JavaPlugin plugin,
                                 @NotNull RegionCommandGuard guard,
                                 @NotNull MessageService messages) {
        this.plugin = plugin;
        this.guard = guard;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(@NotNull PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        try {
            if (!guard.handle(player, event.getMessage())) {
                event.setCancelled(true);
            }
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.SEVERE,
                    "WGExtender: ошибка проверки команды '" + event.getMessage() + "'. "
                            + "Команда отменена для безопасности.", throwable);
            event.setCancelled(true);
            messages.send(player, "limits.internal-error");
        }
    }
}
