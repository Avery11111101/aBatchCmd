package com.avery.abatchcmd.core;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandParserTest {
    @Test
    void normalizesOptionalLeadingSlash() {
        assertEquals(Optional.of("give @s minecraft:glass 64"), CommandParser.parseLine("/give @s minecraft:glass 64", true));
        assertEquals(Optional.of("give @s minecraft:glass 64"), CommandParser.parseLine("give @s minecraft:glass 64", true));
        assertEquals(Optional.of("time set day"), CommandParser.parseLine("///time set day", true));
    }

    @Test
    void filtersMarkdownAndProse() {
        assertTrue(CommandParser.parseLine("```", true).isEmpty());
        assertTrue(CommandParser.parseLine("```mcfunction", true).isEmpty());
        assertTrue(CommandParser.parseLine("", true).isEmpty());
        assertTrue(CommandParser.parseLine("# 註解行", true).isEmpty());
        assertTrue(CommandParser.parseLine("這張截圖顯示的是 Minecraft 建築管理插件：", true).isEmpty());
        assertEquals(Optional.of("give @s minecraft:stone 10"), CommandParser.parseLine("- `/give @s minecraft:stone 10`", true));
        assertEquals(Optional.of("say hello"), CommandParser.parseLine("1. **say hello**", true));
    }
}
