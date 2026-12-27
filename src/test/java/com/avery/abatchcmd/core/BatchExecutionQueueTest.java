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
}
