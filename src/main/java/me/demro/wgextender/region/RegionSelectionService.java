package me.demro.wgextender.region;

import com.sk89q.worldedit.IncompleteRegionException;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.regions.Region;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Получает объём текущего выделения WorldEdit.
 */
public final class RegionSelectionService {

    /**
     * @return выделение или {@code null}, если оно не задано либо задано
     * в другом мире.
     */
    public @Nullable Region selection(@NotNull Player player, @NotNull World targetWorld) {
        try {
            LocalSession session = WorldEdit.getInstance()
                    .getSessionManager()
                    .get(BukkitAdapter.adapt(player));
            if (!session.isSelectionDefined(BukkitAdapter.adapt(targetWorld))) {
                return null;
            }
            return session.getSelection(BukkitAdapter.adapt(targetWorld));
        } catch (IncompleteRegionException | RuntimeException ignored) {
            return null;
        }
    }

    /**
     * @return объём выделения или {@code null}, если выделение не задано
     * либо задано в другом мире.
     */
    public @Nullable Long volume(@NotNull Player player, @NotNull World targetWorld) {
        Region selection = selection(player, targetWorld);
        return selection == null ? null : Math.max(0L, selection.getVolume());
    }
}
