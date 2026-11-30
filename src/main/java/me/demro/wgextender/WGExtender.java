package me.demro.wgextender;

import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.logging.Level;

/**
 * Главный класс WGExtender.
 */
public final class WGExtender extends JavaPlugin {

    private WGExtenderBootstrap bootstrap;

    @Override
    public void onEnable() {
        this.bootstrap = new WGExtenderBootstrap(this);
        try {
            bootstrap.start();
        } catch (Throwable throwable) {
            getLogger().log(Level.SEVERE, "WGExtender не удалось запустить.", throwable);
            try {
                bootstrap.stop();
            } catch (Throwable stopFailure) {
                getLogger().log(Level.WARNING, "WGExtender: ошибка при аварийной остановке.", stopFailure);
            }
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (bootstrap != null) {
            try {
                bootstrap.stop();
            } catch (Throwable throwable) {
                getLogger().log(Level.WARNING, "WGExtender: ошибка при выключении.", throwable);
            }
            bootstrap = null;
        }
    }

    public @NotNull WGExtenderBootstrap bootstrap() {
        if (bootstrap == null) {
            throw new IllegalStateException("WGExtender ещё не загружен.");
        }
        return bootstrap;
    }

    public @Nullable WGExtenderBootstrap bootstrapOrNull() {
        return bootstrap;
    }
}
