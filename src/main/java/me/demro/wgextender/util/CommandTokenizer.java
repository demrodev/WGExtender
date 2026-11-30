package me.demro.wgextender.util;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Разбирает командную строку с поддержкой кавычек и экранирования.
 */
public final class CommandTokenizer {

    private CommandTokenizer() {
    }

    public static @NotNull List<String> tokenize(@NotNull String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        char quote = 0;
        boolean escaped = false;

        for (int i = 0; i < input.length(); i++) {
            char character = input.charAt(i);

            if (escaped) {
                current.append(character);
                escaped = false;
                continue;
            }

            if (character == '\\') {
                escaped = true;
                continue;
            }

            if (quote != 0) {
                if (character == quote) {
                    quote = 0;
                } else {
                    current.append(character);
                }
                continue;
            }

            if (character == '\'' || character == '"') {
                quote = character;
                continue;
            }

            if (Character.isWhitespace(character)) {
                if (!current.isEmpty()) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
                continue;
            }

            current.append(character);
        }

        if (escaped) {
            current.append('\\');
        }
        if (quote != 0) {
            throw new IllegalArgumentException("Незакрытая кавычка в команде.");
        }
        if (!current.isEmpty()) {
            tokens.add(current.toString());
        }
        return tokens;
    }
}
