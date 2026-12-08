package com.ccr4ft3r.geotaggedscreenshots.util;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ScreenshotTasksTest {
    @Test
    void shutdownDrainsAcceptedTasksAndRejectsNewTasks() {
        ScreenshotTasks tasks = new ScreenshotTasks();
        AtomicInteger completed = new AtomicInteger();
        AtomicInteger discarded = new AtomicInteger();

        try {
            assertTrue(tasks.submit(completed::incrementAndGet, discarded::incrementAndGet));
            assertTrue(tasks.submit(completed::incrementAndGet, discarded::incrementAndGet));
            tasks.shutdown(3, TimeUnit.SECONDS);

            assertEquals(2, completed.get());
            assertEquals(0, discarded.get());
            assertTrue(tasks.isStopping());
            assertFalse(tasks.submit(completed::incrementAndGet, discarded::incrementAndGet));
            assertEquals(1, discarded.get());
        } finally {
            tasks.shutdown(0, TimeUnit.SECONDS);
        }
    }

    @Test
    void timeoutDiscardsQueuedTasksAndInterruptsRunningTask() throws InterruptedException {
        ScreenshotTasks tasks = new ScreenshotTasks();
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch interrupted = new CountDownLatch(1);
        AtomicBoolean daemon = new AtomicBoolean();
        AtomicInteger discarded = new AtomicInteger();
        AtomicInteger completed = new AtomicInteger();

        try {
            tasks.submit(() -> {
                daemon.set(Thread.currentThread().isDaemon());
                started.countDown();
                try {
                    new CountDownLatch(1).await();
                } catch (InterruptedException exception) {
                    interrupted.countDown();
                    Thread.currentThread().interrupt();
                }
            }, discarded::incrementAndGet);
            assertTrue(started.await(3, TimeUnit.SECONDS));
            assertTrue(tasks.submit(completed::incrementAndGet, discarded::incrementAndGet));
            tasks.shutdown(0, TimeUnit.SECONDS);

            assertTrue(interrupted.await(3, TimeUnit.SECONDS));
            assertTrue(daemon.get());
            assertEquals(0, completed.get());
            assertEquals(1, discarded.get());
        } finally {
            tasks.shutdown(0, TimeUnit.SECONDS);
        }
    }
}
