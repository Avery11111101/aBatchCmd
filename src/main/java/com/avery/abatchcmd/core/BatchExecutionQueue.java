package com.avery.abatchcmd.core;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;

/**
 * 以遊戲 tick 驅動的非阻塞批次指令發送佇列。
 */
public class BatchExecutionQueue {
    private final Deque<String> queue = new ArrayDeque<>();
    private int delayTicks = 4;
    private int cooldown = 0;
    private int total = 0;
    private int sent = 0;
    private boolean paused = false;

    public void enqueue(List<String> commands, int delayTicks) {
        queue.clear();
        if (commands != null) {
            queue.addAll(commands);
        }
        this.delayTicks = Math.max(0, delayTicks);
        this.cooldown = 0;
        this.total = queue.size();
        this.sent = 0;
        this.paused = false;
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
        cooldown = delayTicks;
        return next != null;
    }

    public boolean isRunning() {
        return !queue.isEmpty();
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public void cancel() {
        queue.clear();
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
}
