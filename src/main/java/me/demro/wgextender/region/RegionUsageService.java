package me.demro.wgextender.region;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.domains.DefaultDomain;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import me.demro.wgextender.config.ConfigManager;
import me.demro.wgextender.limit.RegionScope;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Считает приваты и суммарный объём, принадлежащие игроку.
 */
public final class RegionUsageService {

    private final Plugin plugin;
    private final ConfigManager config;
    private final Set<String> reportedFailures = new HashSet<>();

    public RegionUsageService(@NotNull Plugin plugin, @NotNull ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
    }

    public @NotNull RegionUsage usage(@NotNull org.bukkit.entity.Player player) {
        return usage(player.getUniqueId(), player.getName(), player.getWorld());
    }

    public @NotNull RegionUsage usage(@NotNull UUID playerId,
                                      @Nullable String playerName,
                                      @Nullable World targetWorld) {
        int regions = 0;
        long totalVolume = 0L;

        for (World world : worldsToScan(targetWorld)) {
            RegionManager manager = manager(world);
            if (manager == null) {
                continue;
            }

            for (ProtectedRegion region : manager.getRegions().values()) {
                if (ProtectedRegion.GLOBAL_REGION.equals(region.getId())) {
                    continue;
                }
                if (!isOwner(region, playerId, playerName)) {
                    continue;
                }
                regions++;
                totalVolume += volume(region);
            }
        }

        return new RegionUsage(regions, totalVolume);
    }

    public @Nullable RegionManager manager(@NotNull World world) {
        try {
            RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
            return container.get(BukkitAdapter.adapt(world));
        } catch (RuntimeException exception) {
            String worldName = world.getName();
            if (reportedFailures.add(worldName)) {
                plugin.getLogger().log(Level.WARNING,
                        "WGExtender: не удалось получить RegionManager для мира " + worldName, exception);
            }
            return null;
        }
    }

    public @Nullable ProtectedRegion region(@NotNull World world, @Nullable String regionId) {
        if (regionId == null || regionId.isBlank()) {
            return null;
        }
        RegionManager manager = manager(world);
        return manager == null ? null : manager.getRegion(regionId);
    }

    public boolean isOwner(@NotNull ProtectedRegion region,
                           @NotNull UUID playerId,
                           @Nullable String playerName) {
        DefaultDomain owners = region.getOwners();
        if (owners.getUniqueIds().contains(playerId)) {
            return true;
        }
        if (playerName != null) {
            for (String name : owners.getPlayers()) {
                if (name.equalsIgnoreCase(playerName)) {
                    return true;
                }
            }
        }
        return false;
    }

    public long volume(@NotNull ProtectedRegion region) {
        return Math.max(0L, region.volume());
    }

    private @NotNull List<World> worldsToScan(@Nullable World targetWorld) {
        if (config.getRegionScope() == RegionScope.PER_WORLD && targetWorld != null) {
            return List.of(targetWorld);
        }
        return Bukkit.getWorlds();
    }
}
