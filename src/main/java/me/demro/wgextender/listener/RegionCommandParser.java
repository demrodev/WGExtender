package me.demro.wgextender.listener;

import me.demro.wgextender.util.CommandTokenizer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Распознаёт команды WorldGuard, которые создают или меняют приваты.
 */
public final class RegionCommandParser {

    private static final Set<String> REGION_COMMANDS = Set.of("region", "regions", "rg");

    private static final Map<String, ParsedRegionCommand.Type> SUBCOMMANDS = Map.ofEntries(
            Map.entry("claim", ParsedRegionCommand.Type.CLAIM),
            Map.entry("define", ParsedRegionCommand.Type.DEFINE),
            Map.entry("def", ParsedRegionCommand.Type.DEFINE),
            Map.entry("d", ParsedRegionCommand.Type.DEFINE),
            Map.entry("create", ParsedRegionCommand.Type.DEFINE),
            Map.entry("redefine", ParsedRegionCommand.Type.REDEFINE),
            Map.entry("update", ParsedRegionCommand.Type.REDEFINE),
            Map.entry("move", ParsedRegionCommand.Type.REDEFINE),
            Map.entry("flag", ParsedRegionCommand.Type.FLAG),
            Map.entry("f", ParsedRegionCommand.Type.FLAG)
    );

    private RegionCommandParser() {
    }

    public static @Nullable ParsedRegionCommand parse(@Nullable String rawMessage) {
        if (rawMessage == null || rawMessage.isBlank()) {
            return null;
        }

        String command = rawMessage.trim();
        if (command.startsWith("/")) {
            command = command.substring(1);
        }
        if (command.isBlank()) {
            return null;
        }

        List<String> tokens;
        try {
            tokens = CommandTokenizer.tokenize(command);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
        if (tokens.size() < 2) {
            return null;
        }

        String main = tokens.get(0).toLowerCase(Locale.ROOT);
        int namespace = main.indexOf(':');
        if (namespace >= 0) {
            main = main.substring(namespace + 1);
        }
        if (!REGION_COMMANDS.contains(main)) {
            return null;
        }

        ParsedRegionCommand.Type type = SUBCOMMANDS.get(tokens.get(1).toLowerCase(Locale.ROOT));
        if (type == null) {
            return null;
        }

        return new ParsedRegionCommand(type, List.copyOf(tokens.subList(2, tokens.size())));
    }
}
