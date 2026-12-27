package com.avery.abatchcmd.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 前處理器：展開 repeat N: 指令與計算行內 {{運算式}}。
 */
public final class RepeatAndMathProcessor {
    private static final int MAX_REPEAT = 200;
    private static final Pattern REPEAT_PATTERN = Pattern.compile(
        "^repeat\\s+(\\d+)\\s*:\\s*(.+)$",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern MATH_PATTERN = Pattern.compile("\\{\\{([^}]+)}}");

    private RepeatAndMathProcessor() {
    }

    /**
     * 對單行執行 repeat 展開與行內四則運算求值。
     */
    public static List<String> expandLine(String rawLine) {
        List<String> result = new ArrayList<>();
        if (rawLine == null) {
            return result;
        }
        String evaluated = evaluateInlineMath(rawLine.trim());
        Matcher repeatMatcher = REPEAT_PATTERN.matcher(evaluated);
        if (repeatMatcher.matches()) {
            int count = Math.min(MAX_REPEAT, Math.max(0, Integer.parseInt(repeatMatcher.group(1))));
            String inner = repeatMatcher.group(2).trim();
            for (int i = 0; i < count; i++) {
                result.add(inner);
            }
            return result;
        }
        result.add(evaluated);
        return result;
    }

    /**
     * 將字串中的所有 {{運算式}} 替換為整數結果；解析失敗時保留原文。
     */
    public static String evaluateInlineMath(String input) {
        if (input == null || !input.contains("{{")) {
            return input == null ? "" : input;
        }
        Matcher matcher = MATH_PATTERN.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String expr = matcher.group(1).trim();
            String replacement;
            try {
                long value = Math.round(new ExprParser(expr).parse());
                replacement = Long.toString(value);
            } catch (IllegalArgumentException ex) {
                replacement = matcher.group(0);
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * 安全的遞迴下降四則運算解析器（僅支援數字、+、-、*、/、括號）。
     */
    private static final class ExprParser {
        private final String src;
        private int pos = -1;
        private int ch;

        ExprParser(String src) {
            this.src = src;
        }

        double parse() {
            nextChar();
            double x = parseExpression();
            skipWhitespace();
            if (pos < src.length()) {
                throw new IllegalArgumentException("不支援的字元: " + (char) ch);
            }
            return x;
        }

        private void nextChar() {
            pos++;
            ch = pos < src.length() ? src.charAt(pos) : -1;
        }

        private boolean eat(int charToEat) {
            skipWhitespace();
            if (ch == charToEat) {
                nextChar();
                return true;
            }
            return false;
        }

        private void skipWhitespace() {
            while (ch == ' ' || ch == '\t') {
                nextChar();
            }
        }

        private double parseExpression() {
            double x = parseTerm();
            while (true) {
                if (eat('+')) {
                    x += parseTerm();
                } else if (eat('-')) {
                    x -= parseTerm();
                } else {
                    return x;
                }
            }
        }

        private double parseTerm() {
            double x = parseFactor();
            while (true) {
                if (eat('*')) {
                    x *= parseFactor();
                } else if (eat('/')) {
                    double divisor = parseFactor();
                    if (divisor == 0.0) {
                        throw new IllegalArgumentException("不可除以零");
                    }
                    x /= divisor;
                } else {
                    return x;
                }
            }
        }

        private double parseFactor() {
            if (eat('+')) {
                return parseFactor();
            }
            if (eat('-')) {
                return -parseFactor();
            }
            skipWhitespace();
            int start = this.pos;
            double x;
            if (eat('(')) {
                x = parseExpression();
                if (!eat(')')) {
                    throw new IllegalArgumentException("缺少右括號");
                }
            } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                while ((ch >= '0' && ch <= '9') || ch == '.') {
                    nextChar();
                }
                x = Double.parseDouble(src.substring(start, this.pos));
            } else {
                throw new IllegalArgumentException("預期數字或括號");
            }
            return x;
        }
    }
}
