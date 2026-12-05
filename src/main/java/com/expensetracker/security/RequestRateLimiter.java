package com.expensetracker.security;

import java.time.Duration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.LongSupplier;

public final class RequestRateLimiter {

    private final Map<String, Bucket> buckets =
            new HashMap<>();

    private final int maxEntries;

    private final LongSupplier clock;

    public RequestRateLimiter(int maxEntries) {

        this(maxEntries, System::nanoTime);
    }

    public RequestRateLimiter(
            int maxEntries,
            LongSupplier clock) {

        if (maxEntries <= 0) {
            throw new IllegalArgumentException(
                    "Capacity must be positive");
        }

        this.maxEntries = maxEntries;
        this.clock = java.util.Objects.requireNonNull(clock);
    }

    public synchronized boolean allow(
            String key,
            int limit,
            Duration window) {

        java.util.Objects.requireNonNull(key);
        java.util.Objects.requireNonNull(window);

        if (limit <= 0 ||
                window.isZero() ||
                window.isNegative()) {

            throw new IllegalArgumentException(
                    "Invalid rate limit");
        }

        long now = clock.getAsLong();

        Bucket bucket = buckets.get(key);

        if (bucket != null &&
                now - bucket.expiresAt >= 0) {

            buckets.remove(key);
            bucket = null;
        }

        if (bucket == null) {

            if (buckets.size() >= maxEntries) {
                removeExpired(now);
            }

            if (buckets.size() >= maxEntries) {
                return false;
            }

            bucket = new Bucket(
                    now + window.toNanos());

            buckets.put(key, bucket);
        }

        if (bucket.requests >= limit) {
            return false;
        }

        bucket.requests++;

        return true;
    }

    private void removeExpired(long now) {

        Iterator<Map.Entry<String, Bucket>> iterator =
                buckets.entrySet().iterator();

        while (iterator.hasNext()) {

            Bucket bucket =
                    iterator.next().getValue();

            if (now - bucket.expiresAt >= 0) {
                iterator.remove();
            }
        }
    }

    public synchronized int size() {
        return buckets.size();
    }

    private static final class Bucket {

        private final long expiresAt;

        private int requests;

        private Bucket(long expiresAt) {
            this.expiresAt = expiresAt;
        }
    }
}