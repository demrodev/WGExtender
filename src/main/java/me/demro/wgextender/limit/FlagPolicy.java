package me.demro.wgextender.limit;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Правила использования флагов WorldGuard для конкретной группы.
 */
@Getter
public final class FlagPolicy {

    private final Set<String> allowed;
    private final Set<String> denied;
    private final List<Pattern> allowedPatterns;
    private final List<Pattern> deniedPatterns;

    public FlagPolicy(@NotNull Set<String> allowed, @NotNull Set<String> denied) {
        this.allowed = normalize(allowed);
        this.denied = normalize(denied);
        this.allowedPatterns = compile(this.allowed);
        this.deniedPatterns = compile(this.denied);
    }

    public static @NotNull FlagPolicy allowAll() {
        return new FlagPolicy(Set.of(), Set.of());
    }

    public boolean hasRestrictions() {
        return !allowed.isEmpty() || !denied.isEmpty();
    }

    /**
     * Флаг разрешён, если он не совпал с deny и либо allow пуст, либо совпал
     * с allow. Поддерживается "*" как glob-шаблон.
     */
    public boolean allows(@NotNull String flag) {
        String normalized = flag.toLowerCase(Locale.ROOT);

        if (matches(denied, deniedPatterns, normalized)) {
            return false;
        }
        if (allowed.isEmpty()) {
            return true;
        }
        return matches(allowed, allowedPatterns, normalized);
    }

    public boolean isAllowedAll() {
        return denied.isEmpty() && (allowed.isEmpty() || allowed.contains("*"));
    }

    private static boolean matches(@NotNull Set<String> exact,
                                   @NotNull List<Pattern> patterns,
                                   @NotNull String value) {
        if (exact.contains(value) || exact.contains("*")) {
            return true;
        }
        for (Pattern pattern : patterns) {
            if (pattern.matcher(value).matches()) {
                return true;
            }
        }
        return false;
    }

    private static @NotNull Set<String> normalize(@NotNull Set<String> input) {
        Set<String> output = new LinkedHashSet<>();
        for (String value : input) {
            if (value == null) {
                continue;
            }
            String normalized = value.trim().toLowerCase(Locale.ROOT);
            if (!normalized.isEmpty()) {
                output.add(normalized);
            }
        }
        return Collections.unmodifiableSet(output);
    }

    private static @NotNull List<Pattern> compile(@NotNull Set<String> values) {
        return values.stream()
                .filter(value -> value.indexOf('*') >= 0)
                .map(FlagPolicy::glob)
                .toList();
    }

    private static @NotNull Pattern glob(@NotNull String value) {
        StringBuilder regex = new StringBuilder(value.length() + 8);
        regex.append('^');
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (character == '*') {
                regex.append(".*");
            } else {
                regex.append(Pattern.quote(String.valueOf(character)));
            }
        }
        regex.append('$');
        return Pattern.compile(regex.toString());
    }
}
