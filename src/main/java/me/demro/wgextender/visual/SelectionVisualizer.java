package me.demro.wgextender.visual;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.Region;
import me.demro.wgextender.config.ConfigManager;
import me.demro.wgextender.region.RegionSelectionService;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Draws a particle outline around the player's current WorldEdit selection.
 *
 * <p>The implementation only uses the standard WorldEdit API, so it works with
 * both WorldEdit and FastAsyncWorldEdit (FAWE). The selection is polled, which
 * also covers wand clicks and selection changes made by other commands.</p>
 */
public final class SelectionVisualizer {

    public static final String PERMISSION = "wgextender.selection.visualize";
    private static final long INITIAL_DELAY_TICKS = 20L;

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final RegionSelectionService selections;
    private final NamespacedKey preferenceKey;
    private final Map<UUID, CachedOutline> outlines = new HashMap<>();

    private BukkitTask task;
    private Particle.DustOptions dustOptions;

    public SelectionVisualizer(@NotNull JavaPlugin plugin,
                               @NotNull ConfigManager config,
                               @NotNull RegionSelectionService selections) {
        this.plugin = plugin;
        this.config = config;
        this.selections = selections;
        this.preferenceKey = new NamespacedKey(plugin, "selection_particles_enabled");
    }

    public void start() {
        stop();
        if (!config.isSelectionVisualizerEnabled()) {
            return;
        }

        this.dustOptions = new Particle.DustOptions(
                Color.fromRGB(config.getSelectionVisualizerDustColor()),
                Math.max(0.1F, Math.min(4.0F, config.getSelectionVisualizerDustSize()))
        );

        long interval = Math.max(2L, config.getSelectionVisualizerIntervalTicks());
        this.task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, INITIAL_DELAY_TICKS, interval);

        if (config.isDebug()) {
            plugin.getLogger().info("WGExtender: particle selection visualizer started (interval="
                    + interval + " ticks).");
        }
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        outlines.clear();
        dustOptions = null;
    }

    public void reload() {
        start();
    }

    /**
     * Per-player preference. Missing data means enabled by default.
     */
    public boolean isPreferenceEnabled(@NotNull Player player) {
        Byte value = player.getPersistentDataContainer().get(preferenceKey, PersistentDataType.BYTE);
        return value == null || value != 0;
    }

    public void setPreference(@NotNull Player player, boolean enabled) {
        if (enabled) {
            player.getPersistentDataContainer().remove(preferenceKey);
        } else {
            player.getPersistentDataContainer().set(preferenceKey, PersistentDataType.BYTE, (byte) 0);
            outlines.remove(player.getUniqueId());
        }
    }

    public boolean togglePreference(@NotNull Player player) {
        boolean enabled = !isPreferenceEnabled(player);
        setPreference(player, enabled);
        return enabled;
    }

    public boolean isVisible(@NotNull Player player) {
        return player.hasPermission(PERMISSION) && isPreferenceEnabled(player);
    }

    private void tick() {
        if (!config.isSelectionVisualizerEnabled()) {
            return;
        }

        Set<UUID> online = new HashSet<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID playerId = player.getUniqueId();
            online.add(playerId);

            if (!isVisible(player)) {
                outlines.remove(playerId);
                continue;
            }

            try {
                render(player);
            } catch (RuntimeException exception) {
                outlines.remove(playerId);
                if (config.isDebug()) {
                    plugin.getLogger().warning("WGExtender: selection visualizer failed for "
                            + player.getName() + ": " + exception.getMessage());
                }
            }
        }

        outlines.keySet().retainAll(online);
    }

    private void render(@NotNull Player player) {
        Region selection = selections.selection(player, player.getWorld());
        if (selection == null) {
            outlines.remove(player.getUniqueId());
            return;
        }

        BlockVector3 min = selection.getMinimumPoint();
        BlockVector3 max = selection.getMaximumPoint();
        UUID worldId = player.getWorld().getUID();

        CachedOutline cached = outlines.get(player.getUniqueId());
        if (cached == null || !cached.matches(worldId, min, max)) {
            SelectionOutlineBuilder.Outline outline = SelectionOutlineBuilder.build(
                    min.x(), min.y(), min.z(),
                    max.x(), max.y(), max.z(),
                    config.getSelectionVisualizerSpacing(),
                    config.getSelectionVisualizerMaxParticles()
            );
            cached = new CachedOutline(worldId,
                    min.x(), min.y(), min.z(),
                    max.x(), max.y(), max.z(),
                    outline);
            outlines.put(player.getUniqueId(), cached);
        }

        if (!withinDistance(player, min, max)) {
            return;
        }

        Particle.DustOptions data = dustOptions;
        if (data == null) {
            data = new Particle.DustOptions(
                    Color.fromRGB(config.getSelectionVisualizerDustColor()),
                    Math.max(0.1F, Math.min(4.0F, config.getSelectionVisualizerDustSize()))
            );
            dustOptions = data;
        }

        for (SelectionOutlineBuilder.Point point : cached.outline().points()) {
            player.spawnParticle(Particle.DUST,
                    point.x(), point.y(), point.z(),
                    1, 0.0D, 0.0D, 0.0D, 0.0D,
                    data, true);
        }
    }

    private boolean withinDistance(@NotNull Player player,
                                   @NotNull BlockVector3 min,
                                   @NotNull BlockVector3 max) {
        double maxDistance = config.getSelectionVisualizerMaxDistance();
        if (maxDistance <= 0.0D) {
            return true;
        }

        Location location = player.getLocation();
        double nearestX = clamp(location.getX(), min.x(), max.x() + 1.0D);
        double nearestY = clamp(location.getY(), min.y(), max.y() + 1.0D);
        double nearestZ = clamp(location.getZ(), min.z(), max.z() + 1.0D);

        double dx = location.getX() - nearestX;
        double dy = location.getY() - nearestY;
        double dz = location.getZ() - nearestZ;
        return dx * dx + dy * dy + dz * dz <= maxDistance * maxDistance;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private record CachedOutline(UUID worldId,
                                 int minX, int minY, int minZ,
                                 int maxX, int maxY, int maxZ,
                                 @NotNull SelectionOutlineBuilder.Outline outline) {

        private boolean matches(@NotNull UUID worldId,
                                @NotNull BlockVector3 min,
                                @NotNull BlockVector3 max) {
            return this.worldId.equals(worldId)
                    && minX == min.x() && minY == min.y() && minZ == min.z()
                    && maxX == max.x() && maxY == max.y() && maxZ == max.z();
        }
    }
}

