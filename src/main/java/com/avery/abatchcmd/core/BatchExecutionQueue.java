package com.avery.abatchcmd.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;

/**
 * 以遊戲 tick 驅動的非阻塞批次指令發送佇列，支援指定次數重複與無限迴圈模式。
 */
public class BatchExecutionQueue {
    private final List<String> template = new ArrayList<>();
    private final Deque<String> queue = new ArrayDeque<>();
    private int delayTicks = 4;
    private int cooldown = 0;
    private int repeatCount = 1;
    private boolean infinite = false;
    private int currentRound = 0;
    private int total = 0;
    private int sent = 0;
    private boolean paused = false;

    /**
     * 以預設單次執行模式排入指令佇列。
     */
    public void enqueue(List<String> commands, int delayTicks) {
        enqueue(commands, delayTicks, 1, false);
    }

    /**
     * 排入指令佇列，並指定重複次數或無限迴圈模式。
     */
    public void enqueue(List<String> commands, int delayTicks, int repeatCount, boolean infinite) {
        template.clear();
        queue.clear();
        if (commands != null) {
            template.addAll(commands);
            queue.addAll(commands);
        }
        this.delayTicks = Math.max(0, delayTicks);
        this.repeatCount = Math.max(1, repeatCount);
        this.infinite = infinite && !template.isEmpty();
        this.cooldown = 0;
        this.sent = 0;
        this.paused = false;
        if (template.isEmpty()) {
            this.currentRound = 0;
            this.total = 0;
        } else {
            this.currentRound = 1;
            this.total = this.infinite ? -1 : safeTotalCount(template.size(), this.repeatCount);
        }
    }

    /**
     * 每經過一個 client tick 呼叫一次，回傳本次是否有送出指令。
     */
    public boolean tick(Consumer<String> sender) {
        if (paused || queue.isEmpty()) {
            return false;
        }
        if (cooldown > 0) {
            cooldown--;
            return false;
        }

        String next = queue.pollFirst();
        if (next != null && sender != null) {
            sender.accept(next);
            sent++;
        }

        // 本輪結束後若尚有剩餘輪次或為無限迴圈，自動補回下一輪指令
        if (queue.isEmpty() && !template.isEmpty() && (infinite || currentRound < repeatCount)) {
            queue.addAll(template);
            currentRound++;
        }

        cooldown = delayTicks;
        return next != null;
    }

    public boolean isRunning() {
        return !queue.isEmpty();
    }

    public boolean isInfinite() {
        return infinite;
    }

    public int getRepeatCount() {
        return repeatCount;
    }

    public int getCurrentRound() {
        return currentRound;
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public void cancel() {
        template.clear();
        queue.clear();
        infinite = false;
        currentRound = 0;
        paused = false;
        cooldown = 0;
    }

    public int getTotal() {
        return total;
    }

    public int getSent() {
        return sent;
    }

    public int getRemaining() {
        return queue.size();
    }

    private int safeTotalCount(int size, int rounds) {
        long product = (long) size * (long) rounds;
        return product > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) product;
    }
}
