package com.avery.abatchcmd.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 智慧拆分 /give 指令數量，避免超過單次堆疊上限導致執行失敗。
 */
public final class GiveSplitter {
    private static final Pattern GIVE_PATTERN = Pattern.compile(
        "^(give)\\s+(\\S+)\\s+(\\S+)\\s+(\\d+)(\\s+.*)?$",
        Pattern.CASE_INSENSITIVE
    );

    private GiveSplitter() {
    }

    /**
     * 若為 give 指令且數量大於 stackLimit，拆分為多條上限內的 give 指令。
     */
    public static List<String> splitIfNeeded(String command, int stackLimit) {
        List<String> result = new ArrayList<>();
        if (command == null || command.isBlank()) {
            return result;
        }
        int limit = Math.max(1, stackLimit);
        Matcher matcher = GIVE_PATTERN.matcher(command.trim());
        if (!matcher.matches()) {
            result.add(command);
            return result;
        }

        String verb = matcher.group(1);
        String target = matcher.group(2);
        String item = matcher.group(3);
        String countStr = matcher.group(4);
        String tail = matcher.group(5) == null ? "" : matcher.group(5);

        int total;
        try {
            total = Integer.parseInt(countStr);
        } catch (NumberFormatException ex) {
            result.add(command);
            return result;
        }

        if (total <= limit) {
            result.add(command);
            return result;
        }

        int remaining = total;
        while (remaining > 0) {
            int batch = Math.min(remaining, limit);
            result.add(verb + " " + target + " " + item + " " + batch + tail);
            remaining -= batch;
        }
        return result;
    }
}
