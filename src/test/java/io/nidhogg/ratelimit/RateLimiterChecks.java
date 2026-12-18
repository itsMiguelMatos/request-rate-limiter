package io.nidhogg.ratelimit;

import java.util.concurrent.atomic.AtomicLong;

public final class RateLimiterChecks {
    public static void main(String[] args) {
        var clock = new AtomicLong();
        var limiter = new RateLimiter(2, clock::get);
        var policy = new RateLimiter.Policy(2, 1);
        var global = new RateLimiter.Quota("global", policy, 1);
        var client = new RateLimiter.Quota("client", policy, 2);
        check(limiter.acquire(global, client).allowed(), "initial admission");
        check(!limiter.acquire(global, client).allowed(), "client exhausted");
        check(limiter.acquire(global).allowed(), "rejection must not charge global");
        check(limiter.acquire(global).retryAfterMillis() == 1000, "retry estimate");
        var other = new RateLimiter.Quota("other", policy, 1);
        check(limiter.acquire(other).reason() == RateLimiter.Reason.CAPACITY, "bounded keys");
        clock.set(1_000_000_000L);
        check(limiter.acquire(global).allowed(), "refill");
        clock.set(500_000_000L);
        check(!limiter.acquire(global).allowed(), "backward clock");
        clock.set(1_000_000_000L);
        check(limiter.acquire(global).retryAfterMillis() == 1000, "no duplicate refill");
        clock.set(3_000_000_000L);
        check(limiter.evictReplenished() == 2, "safe eviction");
        check(limiter.acquire(other).allowed(), "reuse capacity");
        System.out.println("Rate limiter checks passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
