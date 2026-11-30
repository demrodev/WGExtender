package me.demro.wgextender.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Единый парсер текста для HEX, Legacy (&amp;), MiniMessage и hover/click.
 *
 * <p>Сначала legacy-коды преобразуются в теги MiniMessage, после чего строка
 * разбирается обычным MiniMessage. Благодаря этому форматы можно смешивать
 * в одной строке.</p>
 */
public final class TextUtil {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.builder()
            .strict(false)
            .build();

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('§')
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private static final Pattern HEX = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final Pattern SPIGOT_HEX = Pattern.compile("(?i)&x(&[0-9a-f]){6}");
    private static final Pattern MINI_TAG = Pattern.compile("<[^<>]+>");

    private static final Map<Character, String> LEGACY_TAGS = Map.ofEntries(
            Map.entry('0', "black"),
            Map.entry('1', "dark_blue"),
            Map.entry('2', "dark_green"),
            Map.entry('3', "dark_aqua"),
            Map.entry('4', "dark_red"),
            Map.entry('5', "dark_purple"),
            Map.entry('6', "gold"),
            Map.entry('7', "gray"),
            Map.entry('8', "dark_gray"),
            Map.entry('9', "blue"),
            Map.entry('a', "green"),
            Map.entry('b', "aqua"),
            Map.entry('c', "red"),
            Map.entry('d', "light_purple"),
            Map.entry('e', "yellow"),
            Map.entry('f', "white"),
            Map.entry('k', "obfuscated"),
            Map.entry('l', "bold"),
            Map.entry('m', "strikethrough"),
            Map.entry('n', "underlined"),
            Map.entry('o', "italic"),
            Map.entry('r', "reset")
    );

    private TextUtil() {
    }

    public static @NotNull Component parse(@NotNull String input) {
        if (input.isEmpty()) {
            return Component.empty();
        }

        String prepared = convertLegacy(input);
        try {
            return MINI_MESSAGE.deserialize(prepared);
        } catch (RuntimeException ignored) {
            try {
                return LEGACY.deserialize(convertLegacySection(input));
            } catch (RuntimeException secondFailure) {
                return Component.text(input);
            }
        }
    }

    public static @NotNull Component parseNoItalic(@NotNull String input) {
        return parse(input).decoration(TextDecoration.ITALIC, false);
    }

    public static @NotNull String toPlain(@NotNull String input) {
        return PLAIN.serialize(parse(input));
    }

    public static @NotNull String toPlain(@NotNull Component component) {
        return PLAIN.serialize(component);
    }

    public static @NotNull String toLegacy(@NotNull String input) {
        return LEGACY.serialize(parse(input));
    }

    public static @NotNull String escapeMini(@NotNull String input) {
        return MINI_MESSAGE.escapeTags(input);
    }

    /**
     * Переводит legacy-коды в теги MiniMessage, не трогая уже существующие
     * теги &lt;...&gt;.
     */
    public static @NotNull String convertLegacy(@NotNull String input) {
        String result = convertLegacySection(input);
        result = convertSpigotHex(result);
        result = HEX.matcher(result).replaceAll(match ->
                "<#" + match.group(1).toLowerCase(Locale.ROOT) + ">");

        StringBuilder output = new StringBuilder(result.length() + 32);
        for (int i = 0; i < result.length(); i++) {
            char current = result.charAt(i);
            if (current != '&' || i + 1 >= result.length()) {
                output.append(current);
                continue;
            }

            char next = result.charAt(i + 1);
            if (next == '&') {
                output.append('&');
                i++;
                continue;
            }

            char code = Character.toLowerCase(next);
            String tag = LEGACY_TAGS.get(code);
            if (tag == null) {
                output.append(current);
                continue;
            }

            output.append('<').append(tag).append('>');
            i++;
        }
        return output.toString();
    }

    private static @NotNull String convertLegacySection(@NotNull String input) {
        return input.indexOf('§') < 0 ? input : input.replace('§', '&');
    }

    private static @NotNull String convertSpigotHex(@NotNull String input) {
        Matcher matcher = SPIGOT_HEX.matcher(input);
        if (!matcher.find()) {
            return input;
        }

        StringBuilder output = new StringBuilder(input.length());
        do {
            StringBuilder hex = new StringBuilder(6);
            String sequence = matcher.group();
            for (char character : sequence.toCharArray()) {
                if (character != '&' && character != 'x' && character != 'X') {
                    hex.append(character);
                }
            }
            matcher.appendReplacement(output,
                    Matcher.quoteReplacement("<#" + hex.toString().toLowerCase(Locale.ROOT) + ">"));
        } while (matcher.find());
        matcher.appendTail(output);
        return output.toString();
    }

    public static int visibleLength(@NotNull String input) {
        String withoutLegacy = input
                .replaceAll("(?i)&x(&[0-9a-f]){6}", "")
                .replaceAll("&#[A-Fa-f0-9]{6}", "")
                .replaceAll("&[0-9a-fk-or]", "");
        String withoutTags = MINI_TAG.matcher(withoutLegacy).replaceAll("");
        return withoutTags.codePointCount(0, withoutTags.length());
    }
}
