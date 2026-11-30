package me.demro.wgextender.util;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandArgumentsTest {

    @Test
    void parsesInterspersedFlags() {
        CommandArguments arguments = CommandArguments.parse(
                List.of("-w", "world", "shop", "-n", "Owner"),
                Set.of('w'),
                Set.of('n'));

        assertEquals("shop", arguments.value(0));
        assertEquals("Owner", arguments.value(1));
        assertEquals("world", arguments.flag('w'));
        assertTrue(arguments.hasFlag('n'));
    }

    @Test
    void parsesCombinedBooleanFlagsAndAttachedValue() {
        CommandArguments arguments = CommandArguments.parse(
                List.of("-ng", "-wworld", "shop"),
                Set.of('w'),
                Set.of('n', 'g'));

        assertTrue(arguments.hasFlag('n'));
        assertTrue(arguments.hasFlag('g'));
        assertEquals("world", arguments.flag('w'));
        assertEquals("shop", arguments.value(0));
    }

    @Test
    void returnsNullForUnknownOrIncompleteFlags() {
        assertNull(CommandArguments.parse(List.of("shop", "-z"), Set.of('w'), Set.of()));
        assertNull(CommandArguments.parse(List.of("shop", "-w"), Set.of('w'), Set.of()));
    }

    @Test
    void keepsQuotedValuesTogether() {
        List<String> tokens = CommandTokenizer.tokenize("-w \"my world\" shop");
        CommandArguments arguments = CommandArguments.parse(tokens, Set.of('w'), Set.of());
        assertEquals("my world", arguments.flag('w'));
        assertEquals("shop", arguments.value(0));
    }
}
