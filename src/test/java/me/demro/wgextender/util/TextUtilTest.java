package me.demro.wgextender.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextUtilTest {

    @Test
    void parsesLegacyAndHex() {
        Component component = TextUtil.parse("&#12AB34Hello &lworld &r!");
        assertEquals("Hello world !", PlainTextComponentSerializer.plainText().serialize(component));
    }

    @Test
    void parsesSpigotHex() {
        Component component = TextUtil.parse("&x&1&2&A&B&3&4Hello");
        assertEquals("Hello", PlainTextComponentSerializer.plainText().serialize(component));
    }

    @Test
    void parsesMiniMessage() {
        Component component = TextUtil.parse("<gradient:#00E5FF:#7A5CFF><bold>WGExtender</bold></gradient>");
        assertEquals("WGExtender", PlainTextComponentSerializer.plainText().serialize(component));
    }

    @Test
    void parsesHoverText() {
        Component component = TextUtil.parse("<hover:show_text:'&7Подсказка'>Наведи</hover>");
        assertNotNull(component.hoverEvent());
        assertEquals(HoverEvent.Action.SHOW_TEXT, component.hoverEvent().action());
        assertEquals("Наведи", PlainTextComponentSerializer.plainText().serialize(component));

        HoverEvent<?> hover = component.hoverEvent();
        assertTrue(hover.value() instanceof Component);
        Component hoverComponent = (Component) hover.value();
        assertEquals("Подсказка", PlainTextComponentSerializer.plainText().serialize(hoverComponent));
    }

    @Test
    void doesNotBreakEscapedAmpersand() {
        Component component = TextUtil.parse("A&&B");
        assertEquals("A&B", PlainTextComponentSerializer.plainText().serialize(component));
    }
}
