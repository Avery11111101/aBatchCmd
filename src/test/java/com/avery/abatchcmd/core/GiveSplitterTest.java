package com.avery.abatchcmd.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GiveSplitterTest {
    @Test
    void splitsScreenshotExampleQuantities() {
        assertEquals(
            List.of(
                "give @s minecraft:deepslate_bricks 64",
                "give @s minecraft:deepslate_bricks 64",
                "give @s minecraft:deepslate_bricks 31"
            ),
            GiveSplitter.splitIfNeeded("give @s minecraft:deepslate_bricks 159", 64)
        );

        assertEquals(
            List.of(
                "give @s minecraft:white_concrete 64",
                "give @s minecraft:white_concrete 64",
                "give @s minecraft:white_concrete 64",
                "give @s minecraft:white_concrete 20"
            ),
            GiveSplitter.splitIfNeeded("give @s minecraft:white_concrete 212", 64)
        );

        assertEquals(
            List.of("give @s minecraft:sea_lantern 6"),
            GiveSplitter.splitIfNeeded("give @s minecraft:sea_lantern 6", 64)
        );
    }

    @Test
    void preservesTrailingComponents() {
        assertEquals(
            List.of(
                "give @p minecraft:stone[custom_name='test'] 16",
                "give @p minecraft:stone[custom_name='test'] 4"
            ),
            GiveSplitter.splitIfNeeded("give @p minecraft:stone[custom_name='test'] 20", 16)
        );
    }
}
