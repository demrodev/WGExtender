package me.demro.wgextender.util;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Позиционные аргументы и флаги WorldGuard-подобной команды.
 */
public final class CommandArguments {

    private final List<String> values;
    private final Map<Character, String> flags;

    private CommandArguments(@NotNull List<String> values, @NotNull Map<Character, String> flags) {
        this.values = values;
        this.flags = flags;
    }

    /**
     * @return аргументы или {@code null}, если встретился неизвестный флаг —
     * в этом случае лучше не перехватывать команду и дать WorldGuard
     * показать собственную ошибку.
     */
    public static @Nullable CommandArguments parse(@NotNull List<String> raw,
                                                   @NotNull Set<Character> valueFlags,
                                                   @NotNull Set<Character> booleanFlags) {
        List<String> values = new ArrayList<>();
        Map<Character, String> flags = new LinkedHashMap<>();
        boolean parseFlags = true;

        for (int i = 0; i < raw.size(); i++) {
            String token = raw.get(i);

            if (!parseFlags) {
                values.add(token);
                continue;
            }
            if (token.equals("--")) {
                parseFlags = false;
                continue;
            }
            if (token.length() < 2 || token.charAt(0) != '-') {
                values.add(token);
                continue;
            }

            for (int index = 1; index < token.length(); index++) {
                char flag = token.charAt(index);
                if (booleanFlags.contains(flag)) {
                    flags.put(flag, "");
                    continue;
                }
                if (!valueFlags.contains(flag)) {
                    return null;
                }

                String value;
                if (index + 1 < token.length()) {
                    value = token.substring(index + 1);
                } else if (i + 1 < raw.size()) {
                    value = raw.get(++i);
                } else {
                    return null;
                }
                flags.put(flag, value);
                break;
            }
        }

        return new CommandArguments(List.copyOf(values), Map.copyOf(flags));
    }

    public @NotNull List<String> values() {
        return values;
    }

    public @Nullable String value(int index) {
        return index >= 0 && index < values.size() ? values.get(index) : null;
    }

    public @Nullable String joinedValues(int fromIndex) {
        if (fromIndex < 0 || fromIndex >= values.size()) {
            return null;
        }
        return String.join(" ", values.subList(fromIndex, values.size()));
    }

    public boolean hasFlag(char flag) {
        return flags.containsKey(flag);
    }

    public @Nullable String flag(char flag) {
        return flags.get(flag);
    }

    public @NotNull Map<Character, String> flags() {
        return Collections.unmodifiableMap(flags);
    }
}
