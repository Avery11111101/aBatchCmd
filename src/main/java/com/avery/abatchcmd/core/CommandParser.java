package com.avery.abatchcmd.core;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * 指令解析與正規化器：過濾 Markdown 雜訊、中文說明與空白行，並統一去除前導斜線。
 */
public final class CommandParser {
    private static final Pattern LIST_PREFIX = Pattern.compile("^(?:[-*+•]|\\d+[.)]|>)\\s+");
    private static final Pattern VALID_COMMAND_HEAD = Pattern.compile("^[a-zA-Z][a-zA-Z0-9_:-]*(?:\\s.*)?$");
    private static final Pattern BACKTICK_WRAPPED = Pattern.compile("^`([^`]+)`$");

    private CommandParser() {
    }

    /**
     * 將單行原始文字解析為可直接交給 sendCommand 的指令（不含前導 '/'）。
     */
    public static Optional<String> parseLine(String rawLine, boolean filterMarkdown) {
        if (rawLine == null) {
            return Optional.empty();
        }
        String line = rawLine.trim();
        if (line.isEmpty()) {
            return Optional.empty();
        }

        if (filterMarkdown) {
            if (isMarkdownFence(line) || isCommentLine(line)) {
                return Optional.empty();
            }
            line = LIST_PREFIX.matcher(line).replaceFirst("").trim();
            if (line.isEmpty()) {
                return Optional.empty();
            }
            if (BACKTICK_WRAPPED.matcher(line).matches()) {
                line = line.substring(1, line.length() - 1).trim();
            }
            // 移除包裹在行頭與行尾的 Markdown 粗體符號
            if (line.startsWith("**") && line.endsWith("**") && line.length() > 4) {
                line = line.substring(2, line.length() - 2).trim();
            }
        }

        // 統一移除一個或多個前導斜線，避免雙斜線造成伺服器指令錯誤
        while (line.startsWith("/")) {
            line = line.substring(1).trim();
        }

        if (line.isEmpty()) {
            return Optional.empty();
        }

        if (filterMarkdown && !VALID_COMMAND_HEAD.matcher(line).matches()) {
            return Optional.empty();
        }

        // 過濾純中文/說明行中剛好以英文字母開頭但沒有空格或含全形標點的非指令文字
        if (filterMarkdown && containsCjkPunctuation(line)) {
            return Optional.empty();
        }

        return Optional.of(line);
    }

    private static boolean isMarkdownFence(String line) {
        return line.startsWith("```") || line.startsWith("~~~");
    }

    private static boolean isCommentLine(String line) {
        return line.startsWith("#") || line.startsWith("// ") || line.startsWith("註") || line.startsWith("（註");
    }

    private static boolean containsCjkPunctuation(String line) {
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '：' || c == '，' || c == '。' || c == '；' || c == '（' || c == '）') {
                return true;
            }
        }
        return false;
    }
}
