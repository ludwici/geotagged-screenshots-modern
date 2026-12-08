package com.ccr4ft3r.geotaggedscreenshots.util;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

public final class ScreenshotTasks {
    private final ExecutorService executor = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Geotagged Screenshot IO");
        thread.setDaemon(true);
        return thread;
    });

    public boolean isStopping() {
        return executor.isShutdown();
    }

    public boolean submit(Runnable task, Runnable onDiscard) {
        try {
            executor.execute(new Task(task, onDiscard));
            return true;
        } catch (RejectedExecutionException exception) {
            onDiscard.run();
            return false;
        }
    }

    public void shutdown(long timeout, TimeUnit unit) {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(timeout, unit)) {
                discardPending();
            }
        } catch (InterruptedException exception) {
            discardPending();
            Thread.currentThread().interrupt();
        }
    }

    private void discardPending() {
        for (Runnable task : executor.shutdownNow()) {
            if (task instanceof Task pending) {
                pending.onDiscard().run();
            }
        }
    }

    private record Task(Runnable action, Runnable onDiscard) implements Runnable {
        @Override
        public void run() {
            action.run();
        }
    }
}
