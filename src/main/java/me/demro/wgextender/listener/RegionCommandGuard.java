package me.demro.wgextender.listener;

import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import me.demro.wgextender.config.ConfigManager;
import me.demro.wgextender.config.MessageService;
import me.demro.wgextender.limit.GroupLimit;
import me.demro.wgextender.limit.LuckPermsLimitResolver;
import me.demro.wgextender.region.RegionSelectionService;
import me.demro.wgextender.region.RegionUsage;
import me.demro.wgextender.region.RegionUsageService;
import me.demro.wgextender.util.CommandArguments;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * Проверяет лимиты до выполнения команды WorldGuard.
 *
 * <p>WorldGuard 7 не публикует события создания региона, поэтому проверка
 * выполняется на {@code PlayerCommandPreprocessEvent} для /rg claim, define,
 * redefine и flag. Прямые вызовы WorldGuard API другими плагинами не
 * перехватываются.</p>
 */
public final class RegionCommandGuard {

    private static final String BYPASS_ALL = "wgextender.bypass";
    private static final String BYPASS_REGIONS = "wgextender.bypass.regions";
    private static final String BYPASS_VOLUME = "wgextender.bypass.volume";
    private static final String BYPASS_FLAGS = "wgextender.bypass.flags";

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final MessageService messages;
    private final LuckPermsLimitResolver limits;
    private final RegionUsageService usage;
    private final RegionSelectionService selections;

    public RegionCommandGuard(@NotNull JavaPlugin plugin,
                              @NotNull ConfigManager config,
                              @NotNull MessageService messages,
                              @NotNull LuckPermsLimitResolver limits,
                              @NotNull RegionUsageService usage,
                              @NotNull RegionSelectionService selections) {
        this.plugin = plugin;
        this.config = config;
        this.messages = messages;
        this.limits = limits;
        this.usage = usage;
        this.selections = selections;
    }

    /**
     * @return {@code false}, если команду нужно отменить.
     */
    public boolean handle(@NotNull Player player, @NotNull String rawMessage) {
        ParsedRegionCommand command = RegionCommandParser.parse(rawMessage);
        if (command == null) {
            return true;
        }

        return switch (command.type()) {
            case CLAIM -> handleClaim(player, command.arguments());
            case DEFINE -> handleDefine(player, command.arguments());
            case REDEFINE -> handleRedefine(player, command.arguments());
            case FLAG -> handleFlag(player, command.arguments());
        };
    }

    private boolean handleClaim(@NotNull Player player, @NotNull List<String> arguments) {
        if (arguments.size() != 1) {
            return true;
        }

        boolean countCheck = countCheck(player);
        boolean volumeCheck = volumeCheck(player);
        if (!countCheck && !volumeCheck) {
            return true;
        }

        String regionId = arguments.get(0);
        World world = player.getWorld();
        GroupLimit limit = limits.resolve(player, world);

        Long selectedVolume = null;
        if (volumeCheck) {
            selectedVolume = selections.volume(player, world);
            if (selectedVolume == null) {
                sendNoSelection(player, world);
                return false;
            }
        }

        ProtectedRegion existing = usage.region(world, regionId);
        boolean replacement = false;
        if (existing != null) {
            if (!usage.isOwner(existing, player.getUniqueId(), player.getName())) {
                // Пусть WorldGuard сам сообщит, что регион принадлежит другому игроку.
                return true;
            }
            replacement = true;
        }

        long volume = selectedVolume == null ? 0L : selectedVolume;
        RegionUsage current = usage.usage(player);
        return checkNewRegion(player, world, regionId, volume, current, limit,
                existing, replacement, countCheck, volumeCheck);
    }

    private boolean handleDefine(@NotNull Player player, @NotNull List<String> arguments) {
        CommandArguments parsed = CommandArguments.parse(arguments, Set.of('w'), Set.of('n', 'g'));
        if (parsed == null || parsed.hasFlag('g')) {
            return true;
        }

        String regionId = parsed.value(0);
        if (regionId == null) {
            return true;
        }

        boolean countCheck = countCheck(player);
        boolean volumeCheck = volumeCheck(player);
        if (!countCheck && !volumeCheck) {
            return true;
        }

        World world = resolveWorld(player, parsed.flag('w'));
        if (world == null) {
            return true;
        }

        Long selectedVolume = null;
        if (volumeCheck) {
            selectedVolume = selections.volume(player, world);
            if (selectedVolume == null) {
                sendNoSelection(player, world);
                return false;
            }
        }

        GroupLimit limit = limits.resolve(player, world);
        RegionUsage current = usage.usage(player.getUniqueId(), player.getName(), world);
        return checkNewRegion(player, world, regionId,
                selectedVolume == null ? 0L : selectedVolume,
                current, limit, null, false, countCheck, volumeCheck);
    }

    private boolean handleRedefine(@NotNull Player player, @NotNull List<String> arguments) {
        if (!config.isEnforceRedefine()) {
            return true;
        }

        CommandArguments parsed = CommandArguments.parse(arguments, Set.of('w'), Set.of('g'));
        if (parsed == null || parsed.hasFlag('g')) {
            return true;
        }

        String regionId = parsed.value(0);
        if (regionId == null) {
            return true;
        }

        boolean volumeCheck = volumeCheck(player);
        if (!volumeCheck) {
            return true;
        }

        World world = resolveWorld(player, parsed.flag('w'));
        if (world == null) {
            return true;
        }

        ProtectedRegion existing = usage.region(world, regionId);
        if (existing == null || ProtectedRegion.GLOBAL_REGION.equals(existing.getId())) {
            return true;
        }

        boolean owner = usage.isOwner(existing, player.getUniqueId(), player.getName());
        if (!owner && existing.getOwners().size() > 0) {
            // Изменение чужого региона — зона ответственности WorldGuard,
            // а не лимитов группы выполняющего команду.
            return true;
        }

        Long selectedVolume = selections.volume(player, world);
        if (selectedVolume == null) {
            sendNoSelection(player, world);
            return false;
        }

        GroupLimit limit = limits.resolve(player, world);
        RegionUsage current = usage.usage(player.getUniqueId(), player.getName(), world);
        return checkNewRegion(player, world, regionId, selectedVolume, current, limit,
                existing, owner, false, true);
    }

    private boolean handleFlag(@NotNull Player player, @NotNull List<String> arguments) {
        if (player.hasPermission(BYPASS_ALL) || player.hasPermission(BYPASS_FLAGS)) {
            return true;
        }

        CommandArguments parsed = CommandArguments.parse(arguments,
                Set.of('g', 'w', 'h'), Set.of('e'));
        if (parsed == null) {
            return true;
        }

        String regionId = parsed.value(0);
        String rawFlag = parsed.value(1);
        if (regionId == null || rawFlag == null) {
            return true;
        }

        boolean unset = parsed.value(2) == null && !parsed.hasFlag('g');
        if (unset && config.isAllowFlagUnset()) {
            return true;
        }

        World world = resolveWorld(player, parsed.flag('w'));
        if (world == null) {
            return true;
        }

        ProtectedRegion region = usage.region(world, regionId);
        if (region == null) {
            return true;
        }

        Flag<?> flag = Flags.fuzzyMatchFlag(WorldGuard.getInstance().getFlagRegistry(), rawFlag);
        if (flag == null) {
            return true;
        }

        GroupLimit limit = limits.resolve(player, world);
        String canonicalName = flag.getName();
        if (limit.getFlags().allows(canonicalName)) {
            return true;
        }

        messages.send(player, "limits.flag-denied",
                "flag", canonicalName,
                "raw_flag", rawFlag,
                "region", region.getId(),
                "group", limit.getGroup());
        debug(player, "flag " + canonicalName + " denied for group " + limit.getGroup());
        return false;
    }

    private boolean checkNewRegion(@NotNull Player player,
                                   @NotNull World world,
                                   @NotNull String regionId,
                                   long newVolume,
                                   @NotNull RegionUsage current,
                                   @NotNull GroupLimit limit,
                                   @Nullable ProtectedRegion existing,
                                   boolean replacement,
                                   boolean countCheck,
                                   boolean volumeCheck) {
        if (countCheck && !limit.regionsUnlimited()) {
            int newCount = current.regions() + (replacement ? 0 : 1);
            if (newCount > limit.getMaxRegions()) {
                messages.send(player, "limits.region-count",
                        "current", current.regions(),
                        "new", newCount,
                        "max", limit.getMaxRegions(),
                        "region", regionId,
                        "group", limit.getGroup());
                debug(player, "region count " + newCount + " > " + limit.getMaxRegions());
                return false;
            }
        }

        if (!volumeCheck) {
            return true;
        }

        // Не мешаем игроку уменьшать уже существующий приват, даже если
        // после смены группы он временно стал больше нового лимита.
        if (replacement && existing != null && newVolume <= usage.volume(existing)) {
            return true;
        }

        if (!limit.regionVolumeUnlimited() && newVolume > limit.getMaxRegionVolume()) {
            messages.send(player, "limits.region-volume",
                    "volume", newVolume,
                    "max", limit.getMaxRegionVolume(),
                    "region", regionId,
                    "world", world.getName(),
                    "group", limit.getGroup());
            debug(player, "region volume " + newVolume + " > " + limit.getMaxRegionVolume());
            return false;
        }

        if (!limit.totalVolumeUnlimited()) {
            long oldVolume = replacement && existing != null ? usage.volume(existing) : 0L;
            long newTotal = current.totalVolume() - oldVolume + newVolume;
            if (newTotal > limit.getMaxTotalVolume()) {
                messages.send(player, "limits.total-volume",
                        "total", newTotal,
                        "new_total", newTotal,
                        "current", current.totalVolume(),
                        "new_volume", newVolume,
                        "max", limit.getMaxTotalVolume(),
                        "region", regionId,
                        "world", world.getName(),
                        "group", limit.getGroup());
                debug(player, "total volume " + newTotal + " > " + limit.getMaxTotalVolume());
                return false;
            }
        }

        return true;
    }

    private boolean countCheck(@NotNull Player player) {
        return !player.hasPermission(BYPASS_ALL) && !player.hasPermission(BYPASS_REGIONS);
    }

    private boolean volumeCheck(@NotNull Player player) {
        return !player.hasPermission(BYPASS_ALL) && !player.hasPermission(BYPASS_VOLUME);
    }

    private @Nullable World resolveWorld(@NotNull Player player, @Nullable String worldName) {
        if (worldName == null || worldName.isBlank()) {
            return player.getWorld();
        }

        World exact = Bukkit.getWorld(worldName);
        if (exact != null) {
            return exact;
        }
        for (World world : Bukkit.getWorlds()) {
            if (world.getName().equalsIgnoreCase(worldName)) {
                return world;
            }
        }
        // Неизвестный мир: WorldGuard покажет собственную ошибку.
        return null;
    }

    private void sendNoSelection(@NotNull Player player, @NotNull World world) {
        messages.send(player, "limits.no-selection", "world", world.getName());
    }

    private void debug(@NotNull Player player, @NotNull String message) {
        if (config.isDebug()) {
            plugin.getLogger().info("WGExtender: " + player.getName() + ": " + message);
        }
    }
}
