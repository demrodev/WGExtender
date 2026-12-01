package me.demro.wgextender;

import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import lombok.Getter;
import me.demro.wgextender.command.WGExtenderCommand;
import me.demro.wgextender.config.ConfigManager;
import me.demro.wgextender.config.MessageService;
import me.demro.wgextender.extraflags.ExtraFlagsModule;
import me.demro.wgextender.extraflags.ExtraFlagsRegistrar;
import me.demro.wgextender.gui.ChatInputService;
import me.demro.wgextender.gui.LimitsGui;
import me.demro.wgextender.limit.LuckPermsLimitResolver;
import me.demro.wgextender.listener.RegionCommandGuard;
import me.demro.wgextender.listener.RegionCommandListener;
import me.demro.wgextender.region.RegionSelectionService;
import me.demro.wgextender.region.RegionUsageService;
import me.demro.wgextender.visual.SelectionVisualizer;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.jetbrains.annotations.NotNull;

/**
 * Загрузчик WGExtender: конфигурация, сообщения, LuckPerms и WorldGuard.
 */
@Getter
public final class WGExtenderBootstrap {

    private final WGExtender plugin;

    private ConfigManager config;
    private MessageService messages;
    private LuckPermsLimitResolver limitResolver;
    private RegionUsageService usageService;
    private RegionSelectionService selectionService;
    private RegionCommandGuard commandGuard;
    private RegionCommandListener commandListener;
    private SelectionVisualizer selectionVisualizer;
    private ChatInputService chatInputService;
    private LimitsGui limitsGui;
    private ExtraFlagsModule extraFlagsModule;

    public WGExtenderBootstrap(@NotNull WGExtender plugin) {
        this.plugin = plugin;
    }

    public void start() {
        verifyDependencies();

        this.config = new ConfigManager(plugin);
        config.load();

        this.messages = new MessageService(plugin, config);
        messages.load();

        this.limitResolver = new LuckPermsLimitResolver(plugin, config);
        this.usageService = new RegionUsageService(plugin, config);
        this.selectionService = new RegionSelectionService();
        this.commandGuard = new RegionCommandGuard(plugin, config, messages,
                limitResolver, usageService, selectionService);
        this.commandListener = new RegionCommandListener(plugin, commandGuard, messages);
        this.selectionVisualizer = new SelectionVisualizer(plugin, config, selectionService);
        this.chatInputService = new ChatInputService(plugin, messages);
        this.limitsGui = new LimitsGui(plugin, config, messages, chatInputService);

        if (ExtraFlagsRegistrar.isAvailable()
                && Bukkit.getPluginManager().getPlugin("WorldGuardExtraFlags") == null) {
            this.extraFlagsModule = new ExtraFlagsModule(plugin);
            extraFlagsModule.start();
        }

        PluginManager pluginManager = Bukkit.getPluginManager();
        pluginManager.registerEvents(commandListener, plugin);
        pluginManager.registerEvents(chatInputService, plugin);
        pluginManager.registerEvents(limitsGui, plugin);

        registerCommand();
        selectionVisualizer.start();

        plugin.getLogger().info("WGExtender включён. Групп: " + config.getGroups().size()
                + ", режим: " + config.getGroupSelectionMode()
                + ", охват: " + config.getRegionScope() + ".");
    }

    public void stop() {
        if (selectionVisualizer != null) {
            selectionVisualizer.stop();
        }
        if (chatInputService != null) {
            chatInputService.clear();
        }
        if (extraFlagsModule != null) {
            extraFlagsModule.stop();
            extraFlagsModule = null;
        }
        plugin.getLogger().info("WGExtender выключен.");
    }

    public void reload() {
        if (config == null || messages == null) {
            throw new IllegalStateException("WGExtender ещё не инициализирован.");
        }

        config.load();
        messages.load();
        if (selectionVisualizer != null) {
            selectionVisualizer.reload();
        }

        plugin.getLogger().info("WGExtender перезагружен. Групп: " + config.getGroups().size()
                + ", fallback: " + config.getFallbackLimit().getGroup() + ".");
    }

    private void verifyDependencies() {
        Plugin worldGuard = Bukkit.getPluginManager().getPlugin("WorldGuard");
        if (!(worldGuard instanceof WorldGuardPlugin)) {
            throw new IllegalStateException("WorldGuard не найден или не загружен.");
        }

        Plugin worldEdit = Bukkit.getPluginManager().getPlugin("WorldEdit");
        if (worldEdit == null || !worldEdit.isEnabled()) {
            throw new IllegalStateException("WorldEdit не найден или не загружен.");
        }

        Plugin luckPerms = Bukkit.getPluginManager().getPlugin("LuckPerms");
        if (luckPerms == null || !luckPerms.isEnabled()) {
            throw new IllegalStateException("LuckPerms не найден или не загружен.");
        }
    }

    private void registerCommand() {
        PluginCommand command = plugin.getCommand("wgextender");
        if (command == null) {
            throw new IllegalStateException("Команда wgextender отсутствует в plugin.yml.");
        }

        WGExtenderCommand executor = new WGExtenderCommand(plugin);
        command.setExecutor(executor);
        command.setTabCompleter(executor);
    }
}
