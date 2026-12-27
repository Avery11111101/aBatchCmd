package com.avery.abatchcmd.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 指令處理總管線：repeat/運算 -> 雜訊過濾與斜線正規化 -> /give 數量拆分。
 */
public final class CommandPipeline {
    private CommandPipeline() {
    }

    public static PipelineResult process(String rawText, BatchConfig config) {
        if (rawText == null || rawText.isBlank()) {
            return new PipelineResult(List.of(), 0, 0, 0);
        }
        boolean filterMarkdown = config == null || config.isFilterMarkdown();
        boolean splitGive = config == null || config.isSplitGive();
        int stackLimit = config == null ? 64 : config.getGiveStackLimit();

        return process(rawText, filterMarkdown, splitGive, stackLimit);
    }

    public static PipelineResult process(
        String rawText,
        boolean filterMarkdown,
        boolean splitGive,
        int stackLimit
    ) {
        if (rawText == null || rawText.isBlank()) {
            return new PipelineResult(List.of(), 0, 0, 0);
        }

        String[] lines = rawText.split("\\r?\\n");
        List<String> finalCommands = new ArrayList<>();
        int skipped = 0;
        int splitAdded = 0;
        boolean insideCodeFence = false;

        for (String line : lines) {
            String trimmed = line.trim();
            if (filterMarkdown && (trimmed.startsWith("```") || trimmed.startsWith("~~~"))) {
                insideCodeFence = !insideCodeFence;
                skipped++;
                continue;
            }
            if (trimmed.isEmpty()) {
                skipped++;
                continue;
            }

            List<String> expanded = RepeatAndMathProcessor.expandLine(trimmed);
            for (String candidate : expanded) {
                Optional<String> parsed = CommandParser.parseLine(candidate, filterMarkdown);
                if (parsed.isEmpty()) {
                    skipped++;
                    continue;
                }
                String cmd = parsed.get();
                if (splitGive) {
                    List<String> parts = GiveSplitter.splitIfNeeded(cmd, stackLimit);
                    splitAdded += Math.max(0, parts.size() - 1);
                    finalCommands.addAll(parts);
                } else {
                    finalCommands.add(cmd);
                }
            }
        }

        return new PipelineResult(List.copyOf(finalCommands), lines.length, skipped, splitAdded);
    }
}
