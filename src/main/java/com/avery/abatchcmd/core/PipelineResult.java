package com.avery.abatchcmd.core;

import java.util.List;

/**
 * 指令管線解析後的輸出結果與統計摘要。
 */
public record PipelineResult(
    List<String> commands,
    int rawLines,
    int skippedLines,
    int splitAdded
) {
    public boolean isEmpty() {
        return commands.isEmpty();
    }
}
