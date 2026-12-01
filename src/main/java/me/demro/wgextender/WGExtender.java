package me.demro.wgextender;

import org.bukkit.plugin.java.JavaPlugin;
import me.demro.wgextender.extraflags.ExtraFlagsRegistrar;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.logging.Level;

/**
 * Главный класс WGExtender.
 */
public final class WGExtender extends JavaPlugin {

    private static WGExtender instance;
    private WGExtenderBootstrap bootstrap;

    @Override
    public void onLoad() {
        instance = this;
        try {
            ExtraFlagsRegistrar.registerAll(this);
        } catch (Throwable throwable) {
            getLogger().log(Level.SEVERE,
                    "WGExtender: failed to register WG Extra Flags-compatible flags. "
                            + "The extra flags will be unavailable.", throwable);
        }
    }

    @Override
    public void onEnable() {
        instance = this;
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
        instance = null;
    }

    public static @NotNull WGExtender get() {
        if (instance == null) {
            throw new IllegalStateException("WGExtender ещё не загружен.");
        }
        return instance;
    }

    public static @Nullable WGExtender getOrNull() {
        return instance;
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
