package me.demro.wgextender.limit;

import java.util.Locale;

public enum GroupSelectionMode {

    HIGHEST_WEIGHT,
    PRIMARY;

    public static GroupSelectionMode parse(String value) {
        if (value == null || value.isBlank()) {
            return HIGHEST_WEIGHT;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return HIGHEST_WEIGHT;
        }
    }
}
