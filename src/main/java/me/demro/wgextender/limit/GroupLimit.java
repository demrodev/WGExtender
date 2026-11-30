package me.demro.wgextender.limit;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NonNull;

/**
 * Набор лимитов одной группы LuckPerms.
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class GroupLimit {

    private final String group;
    private final int maxRegions;
    private final long maxRegionVolume;
    private final long maxTotalVolume;
    @NonNull
    private final FlagPolicy flags;

    public static GroupLimit defaults(String group) {
        return GroupLimit.builder()
                .group(group)
                .maxRegions(3)
                .maxRegionVolume(10_000L)
                .maxTotalVolume(20_000L)
                .flags(FlagPolicy.allowAll())
                .build();
    }

    public boolean regionsUnlimited() {
        return maxRegions < 0;
    }

    public boolean regionVolumeUnlimited() {
        return maxRegionVolume < 0;
    }

    public boolean totalVolumeUnlimited() {
        return maxTotalVolume < 0;
    }
}
