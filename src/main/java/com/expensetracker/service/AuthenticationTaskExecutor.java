package com.expensetracker.service;

import jakarta.annotation.PreDestroy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class AuthenticationTaskExecutor {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    AuthenticationTaskExecutor.class);

    private static final int WORKERS = 2;

    private static final int QUEUE_CAPACITY = 100;

    private final ThreadPoolExecutor executor;

    public AuthenticationTaskExecutor() {

        this(WORKERS, QUEUE_CAPACITY);
    }

    AuthenticationTaskExecutor(
            int workers,
            int queueCapacity) {

        if (workers < 1 || queueCapacity < 1) {

            throw new IllegalArgumentException(
                    "Invalid executor configuration.");
        }

        AtomicInteger threadNumber =
                new AtomicInteger();

        this.executor = new ThreadPoolExecutor(
                workers,
                workers,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(queueCapacity),
                task -> {

                    Thread thread = new Thread(
                            task,
                            "fintrack-auth-worker-"
                                + threadNumber.incrementAndGet());

                    thread.setDaemon(true);

                    return thread;
                },
                new ThreadPoolExecutor.AbortPolicy()
        );
    }

    public boolean submit(Runnable task) {

        Objects.requireNonNull(task);

        try {

            executor.execute(() -> {

                try {

                    task.run();

                } catch (RuntimeException exception) {

                    // Never log account identifiers,
                    // tokens, passwords or provider responses.

                    LOGGER.warn(
                            "Authentication background task failed.");
                }
            });

            return true;

        } catch (RejectedExecutionException exception) {

            // Never execute rejected tasks on the
            // HTTP request thread.

            return false;
        }
    }

    public int getQueuedTaskCount() {

        return executor.getQueue().size();
    }

    public int getActiveTaskCount() {

        return executor.getActiveCount();
    }

    public boolean isShutdown() {

        return executor.isShutdown();
    }

    @PreDestroy
    public void shutdown() {

        executor.shutdown();

        try {

            if (!executor.awaitTermination(
                    35, TimeUnit.SECONDS)) {

                executor.shutdownNow();
            }

        } catch (InterruptedException exception) {

            executor.shutdownNow();

            Thread.currentThread().interrupt();
        }
    }
}