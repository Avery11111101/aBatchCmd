package com.avery.abatchcmd.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommandPipelineTest {
    @Test
    void processesRealisticAiReply() {
        String aiOutput = """
            這張截圖顯示的是材料清單：
            ```mcfunction
            /give @s minecraft:deepslate_bricks 159
            give @s minecraft:white_concrete 212
            /give @s minecraft:glass 160
            /give @s minecraft:sea_lantern 6
            ```
            （註：如果失敗請分批給予。）
            """;

        PipelineResult result = CommandPipeline.process(aiOutput, true, true, 64);
        // 159 -> 3, 212 -> 4, 160 -> 3, 6 -> 1 => 共 11 條
        assertEquals(11, result.commands().size());
        assertEquals(7, result.splitAdded());
        assertEquals(4, result.skippedLines());
    }
}
