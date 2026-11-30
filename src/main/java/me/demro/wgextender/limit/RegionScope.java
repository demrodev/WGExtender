package me.demro.wgextender.limit;

import java.util.Locale;

public enum RegionScope {

    GLOBAL,
    PER_WORLD;

    public static RegionScope parse(String value) {
        if (value == null || value.isBlank()) {
            return GLOBAL;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return GLOBAL;
        }
    }
}
