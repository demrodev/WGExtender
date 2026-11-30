package me.demro.wgextender.listener;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RegionCommandParserTest {

    @Test
    void parsesClaimWithAliasAndNamespace() {
        ParsedRegionCommand command = RegionCommandParser.parse("/worldguard:rg claim home");
        assertEquals(ParsedRegionCommand.Type.CLAIM, command.type());
        assertEquals(List.of("home"), command.arguments());
    }

    @Test
    void parsesDefineWithFlags() {
        ParsedRegionCommand command = RegionCommandParser.parse("/region def -w world -n shop Owner");
        assertEquals(ParsedRegionCommand.Type.DEFINE, command.type());
        assertEquals(List.of("-w", "world", "-n", "shop", "Owner"), command.arguments());
    }

    @Test
    void parsesFlagAlias() {
        ParsedRegionCommand command = RegionCommandParser.parse("/rg f -w world -g members shop pvp deny");
        assertEquals(ParsedRegionCommand.Type.FLAG, command.type());
        assertEquals(List.of("-w", "world", "-g", "members", "shop", "pvp", "deny"), command.arguments());
    }

    @Test
    void ignoresOtherCommands() {
        assertNull(RegionCommandParser.parse("/home"));
        assertNull(RegionCommandParser.parse("//wand"));
        assertNull(RegionCommandParser.parse("/rg info home"));
    }
}
