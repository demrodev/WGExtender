package me.demro.wgextender.region;

/**
 * Текущее использование лимитов игроком.
 */
public record RegionUsage(int regions, long totalVolume) {

    public RegionUsage {
        regions = Math.max(0, regions);
        totalVolume = Math.max(0L, totalVolume);
    }
}
