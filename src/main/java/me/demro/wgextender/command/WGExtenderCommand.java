package me.demro.wgextender.command;

import me.demro.wgextender.WGExtender;
import me.demro.wgextender.WGExtenderBootstrap;
import me.demro.wgextender.config.MessageService;
import me.demro.wgextender.limit.FlagPolicy;
import me.demro.wgextender.limit.GroupLimit;
import me.demro.wgextender.region.RegionUsage;
import me.demro.wgextender.visual.SelectionVisualizer;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Команда /wgextender.
 */
public final class WGExtenderCommand implements CommandExecutor, TabCompleter {

    private static final String PERMISSION_USE = "wgextender.use";
    private static final String PERMISSION_RELOAD = "wgextender.admin.reload";
    private static final String PERMISSION_OTHERS = "wgextender.admin.info.others";

    private final WGExtender plugin;

    public WGExtenderCommand(@NotNull WGExtender plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender,
                             @NotNull Command command,
                             @NotNull String label,
                             @NotNull String[] args) {
        WGExtenderBootstrap bootstrap = plugin.bootstrap();
        MessageService messages = bootstrap.getMessages();

        if (args.length == 0) {
            sendHelp(sender, messages);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "help", "?" -> sendHelp(sender, messages);
            case "reload" -> reload(sender, bootstrap);
            case "info", "limits" -> info(sender, bootstrap, args);
            case "particles", "particle", "visualizer", "viz" ->
                    particles(sender, bootstrap, args);
            case "version" -> messages.send(sender, "command.version",
                    "version", plugin.getPluginMeta().getVersion());
            default -> messages.send(sender, "command.usage");
        }
        return true;
    }

    private void sendHelp(@NotNull CommandSender sender, @NotNull MessageService messages) {
        messages.send(sender, "command.help.header");
        messages.sendList(sender, "command.help.lines");
    }

    private void reload(@NotNull CommandSender sender, @NotNull WGExtenderBootstrap bootstrap) {
        if (!sender.hasPermission(PERMISSION_RELOAD)) {
            bootstrap.getMessages().send(sender, "no-permission");
            return;
        }

        try {
            bootstrap.reload();
            MessageService messages = bootstrap.getMessages();
            messages.send(sender, "command.reload-success",
                    "groups", bootstrap.getConfig().getGroups().size());
        } catch (Throwable throwable) {
            plugin.getLogger().severe("WGExtender: ошибка перезагрузки: " + throwable.getMessage());
            bootstrap.getMessages().send(sender, "command.reload-failed");
        }
    }

    private void info(@NotNull CommandSender sender,
                      @NotNull WGExtenderBootstrap bootstrap,
                      @NotNull String[] args) {
        MessageService messages = bootstrap.getMessages();
        if (sender instanceof Player && !sender.hasPermission(PERMISSION_USE)) {
            messages.send(sender, "no-permission");
            return;
        }

        Player target;
        if (args.length >= 2) {
            target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                messages.send(sender, "command.player-not-found", "player", args[1]);
                return;
            }
            if (!(sender instanceof Player player) || !player.getUniqueId().equals(target.getUniqueId())) {
                if (!sender.hasPermission(PERMISSION_OTHERS)) {
                    messages.send(sender, "no-permission");
                    return;
                }
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            messages.send(sender, "command.players-only");
            return;
        }

        GroupLimit limit = bootstrap.getLimitResolver().resolve(target);
        RegionUsage usage = bootstrap.getUsageService().usage(target);

        messages.send(sender, "command.info.header");
        messages.send(sender, "command.info.player",
                "player", target.getName(),
                "group", limit.getGroup(),
                "primary_group", bootstrap.getLimitResolver().primaryGroup(target),
                "groups", String.join(", ", bootstrap.getLimitResolver().groupNames(target)));
        messages.send(sender, "command.info.regions",
                "current", usage.regions(),
                "max", formatRegions(limit, messages));
        messages.send(sender, "command.info.volume",
                "current", usage.totalVolume(),
                "max_region", formatVolume(limit.getMaxRegionVolume(), messages),
                "max_total", formatVolume(limit.getMaxTotalVolume(), messages));
        messages.send(sender, "command.info.total",
                "max_total", formatVolume(limit.getMaxTotalVolume(), messages));

        FlagPolicy flags = limit.getFlags();
        messages.send(sender, "command.info.flags-allowed", "flags", formatAllowedFlags(flags, messages));
        messages.send(sender, "command.info.flags-denied", "flags", formatDeniedFlags(flags, messages));
    }

    private void particles(@NotNull CommandSender sender,
                           @NotNull WGExtenderBootstrap bootstrap,
                           @NotNull String[] args) {
        MessageService messages = bootstrap.getMessages();
        if (!(sender instanceof Player player)) {
            messages.send(sender, "command.players-only");
            return;
        }
        if (!player.hasPermission(SelectionVisualizer.PERMISSION)) {
            messages.send(sender, "no-permission");
            return;
        }
        if (args.length > 2) {
            messages.send(sender, "command.particles.usage");
            return;
        }

        SelectionVisualizer visualizer = bootstrap.getSelectionVisualizer();
        boolean enabled;
        if (args.length == 1) {
            enabled = visualizer.togglePreference(player);
        } else {
            String value = args[1].toLowerCase(Locale.ROOT);
            if (value.equals("on") || value.equals("true")
                    || value.equals("enable") || value.equals("enabled")) {
                enabled = true;
            } else if (value.equals("off") || value.equals("false")
                    || value.equals("disable") || value.equals("disabled")) {
                enabled = false;
            } else {
                messages.send(sender, "command.particles.usage");
                return;
            }
            visualizer.setPreference(player, enabled);
        }

        messages.send(sender, enabled
                ? "command.particles.enabled"
                : "command.particles.disabled");
    }

    private @NotNull String formatRegions(@NotNull GroupLimit limit, @NotNull MessageService messages) {
        return limit.regionsUnlimited()
                ? messages.constant("unlimited", "∞")
                : String.valueOf(limit.getMaxRegions());
    }

    private @NotNull String formatVolume(long value, @NotNull MessageService messages) {
        return value < 0 ? messages.constant("unlimited", "∞") : String.valueOf(value);
    }

    private @NotNull String formatAllowedFlags(@NotNull FlagPolicy policy, @NotNull MessageService messages) {
        Set<String> allowed = policy.getAllowed();
        if (policy.isAllowedAll() || allowed.isEmpty() || allowed.contains("*")) {
            return messages.constant("all", "все");
        }
        List<String> sorted = new ArrayList<>(allowed);
        Collections.sort(sorted);
        return String.join(", ", sorted);
    }

    private @NotNull String formatDeniedFlags(@NotNull FlagPolicy policy, @NotNull MessageService messages) {
        Set<String> denied = policy.getDenied();
        if (denied.isEmpty()) {
            return messages.constant("none", "нет");
        }
        List<String> sorted = new ArrayList<>(denied);
        Collections.sort(sorted);
        return String.join(", ", sorted);
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender,
                                                @NotNull Command command,
                                                @NotNull String alias,
                                                @NotNull String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>(List.of("help", "info"));
            if (sender.hasPermission(PERMISSION_RELOAD)) {
                options.add("reload");
            }
            if (sender.hasPermission(SelectionVisualizer.PERMISSION)) {
                options.add("particles");
            }
            options.add("version");
            return filter(options, args[0]);
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("particles")
                || args[0].equalsIgnoreCase("particle")
                || args[0].equalsIgnoreCase("visualizer")
                || args[0].equalsIgnoreCase("viz"))) {
            if (!sender.hasPermission(SelectionVisualizer.PERMISSION)) {
                return List.of();
            }
            return filter(List.of("on", "off"), args[1]);
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("info")
                || args[0].equalsIgnoreCase("limits"))) {
            if (!sender.hasPermission(PERMISSION_OTHERS) && sender instanceof Player) {
                return List.of();
            }
            return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[1]);
        }

        return List.of();
    }

    private @NotNull List<String> filter(@NotNull List<String> options, @NotNull String input) {
        List<String> result = new ArrayList<>();
        for (String option : options) {
            if (StringUtil.startsWithIgnoreCase(option, input)) {
                result.add(option);
            }
        }
        return result;
    }
}
