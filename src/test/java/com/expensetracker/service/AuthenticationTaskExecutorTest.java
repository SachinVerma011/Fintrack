package com.expensetracker.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class AuthenticationTaskExecutorTest {

    private AuthenticationTaskExecutor executor;

    @BeforeEach
    void setup() {

        executor = new AuthenticationTaskExecutor(1, 1);
    }

    @AfterEach
    void cleanup() {

        executor.shutdown();
    }

    @Test
    void executesAcceptedTask() throws Exception {

        CountDownLatch completed =
                new CountDownLatch(1);

        assertTrue(executor.submit(
                completed::countDown));

        assertTrue(completed.await(
                5, TimeUnit.SECONDS));
    }

    @Test
    void executesOutsideRequestThread() throws Exception {

        String caller =
                Thread.currentThread().getName();

        AtomicReference<String> worker =
                new AtomicReference<>();

        CountDownLatch completed =
                new CountDownLatch(1);

        assertTrue(executor.submit(() -> {

            worker.set(
                    Thread.currentThread().getName());

            completed.countDown();
        }));

        assertTrue(completed.await(
                5, TimeUnit.SECONDS));

        assertNotEquals(caller, worker.get());

        assertTrue(worker.get().startsWith(
                "fintrack-auth-worker-"));
    }

    @Test
    void boundedQueueRejectsOverflow() throws Exception {

        CountDownLatch started =
                new CountDownLatch(1);

        CountDownLatch release =
                new CountDownLatch(1);

        try {

            assertTrue(executor.submit(() -> {

                started.countDown();

                awaitRelease(release);
            }));

            assertTrue(started.await(
                    5, TimeUnit.SECONDS));

            assertTrue(executor.submit(() -> {}));

            assertEquals(
                    1, executor.getQueuedTaskCount());

            assertFalse(executor.submit(() -> {}));

        } finally {

            release.countDown();
        }
    }

    @Test
    void rejectedTaskNeverRunsOnCaller()
            throws Exception {

        CountDownLatch started =
                new CountDownLatch(1);

        CountDownLatch release =
                new CountDownLatch(1);

        AtomicBoolean rejectedTaskExecuted =
                new AtomicBoolean(false);

        try {

            assertTrue(executor.submit(() -> {

                started.countDown();

                awaitRelease(release);
            }));

            assertTrue(started.await(
                    5, TimeUnit.SECONDS));

            assertTrue(executor.submit(() -> {}));

            assertFalse(executor.submit(() ->
                    rejectedTaskExecuted.set(true)));

            assertFalse(rejectedTaskExecuted.get());

        } finally {

            release.countDown();
        }

        executor.shutdown();

        assertFalse(rejectedTaskExecuted.get());
    }

    @Test
    void workerSurvivesTaskFailure() throws Exception {

        CountDownLatch completed =
                new CountDownLatch(1);

        assertTrue(executor.submit(() -> {

            throw new IllegalStateException(
                    "Synthetic test failure");
        }));

        assertTrue(executor.submit(
                completed::countDown));

        assertTrue(completed.await(
                5, TimeUnit.SECONDS));
    }

    @Test
    void rejectsNullTask() {

        assertThrows(
                NullPointerException.class,
                () -> executor.submit(null));
    }

    @Test
    void rejectsTasksAfterShutdown() {

        executor.shutdown();

        assertTrue(executor.isShutdown());

        assertFalse(executor.submit(() -> {}));
    }

    @Test
    void rejectsInvalidConfiguration() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new AuthenticationTaskExecutor(
                        0, 100));

        assertThrows(
                IllegalArgumentException.class,
                () -> new AuthenticationTaskExecutor(
                        2, 0));
    }

    private static void awaitRelease(
            CountDownLatch release) {

        try {

            release.await(
                    10, TimeUnit.SECONDS);

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();
        }
    }
}