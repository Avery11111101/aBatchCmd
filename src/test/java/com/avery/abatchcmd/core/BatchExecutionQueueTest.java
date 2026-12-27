package com.avery.abatchcmd.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BatchExecutionQueueTest {
    @Test
    void respectsTickDelayAndCancellation() {
        BatchExecutionQueue queue = new BatchExecutionQueue();
        List<String> sent = new ArrayList<>();
        queue.enqueue(List.of("cmd1", "cmd2", "cmd3"), 2);

        assertTrue(queue.tick(sent::add)); // tick 0 -> cmd1
        assertFalse(queue.tick(sent::add)); // cooldown 2
        assertFalse(queue.tick(sent::add)); // cooldown 1
        assertTrue(queue.tick(sent::add)); // cmd2
        assertEquals(List.of("cmd1", "cmd2"), sent);

        queue.cancel();
        assertFalse(queue.isRunning());
        assertFalse(queue.tick(sent::add));
    }

    @Test
    void repeatsConfiguredNumberOfTimes() {
        BatchExecutionQueue queue = new BatchExecutionQueue();
        List<String> sent = new ArrayList<>();
        queue.enqueue(List.of("say hi", "say bye"), 0, 3, false);

        assertEquals(6, queue.getTotal());
        assertFalse(queue.isInfinite());
        while (queue.isRunning()) {
            queue.tick(sent::add);
        }

        assertEquals(List.of("say hi", "say bye", "say hi", "say bye", "say hi", "say bye"), sent);
        assertEquals(6, queue.getSent());
        assertFalse(queue.isRunning());
    }

    @Test
    void repeatsSingleCommandFiftyTimes() {
        BatchExecutionQueue queue = new BatchExecutionQueue();
        List<String> sent = new ArrayList<>();
        queue.enqueue(List.of("give @s diamond 1"), 0, 50, false);

        while (queue.isRunning()) {
            queue.tick(sent::add);
        }

        assertEquals(50, sent.size());
        assertEquals(50, queue.getTotal());
        assertEquals(50, queue.getSent());
    }

    @Test
    void infiniteLoopRefillsUntilCancelled() {
        BatchExecutionQueue queue = new BatchExecutionQueue();
        List<String> sent = new ArrayList<>();
        queue.enqueue(List.of("a", "b"), 0, 1, true);

        assertTrue(queue.isInfinite());
        assertEquals(-1, queue.getTotal());

        for (int i = 0; i < 5; i++) {
            assertTrue(queue.tick(sent::add));
            assertTrue(queue.isRunning());
        }

        assertEquals(List.of("a", "b", "a", "b", "a"), sent);
        assertEquals(3, queue.getCurrentRound());
        assertEquals(5, queue.getSent());

        queue.cancel();
        assertFalse(queue.isRunning());
        assertFalse(queue.isInfinite());
        assertFalse(queue.tick(sent::add));
    }
}
