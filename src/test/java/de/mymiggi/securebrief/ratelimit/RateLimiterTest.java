package de.mymiggi.securebrief.ratelimit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.OptionalLong;

import org.junit.jupiter.api.Test;

import de.mymiggi.securebrief.time.MutableClock;

class RateLimiterTest
{
	private final MutableClock clock = new MutableClock();

	@Test
	void shouldForgetLeastRecentlySeenClientWhenFull()
	{
		// given
		RateLimiter limiter = new RateLimiter(1, Duration.ofMinutes(1), 2, clock);
		limiter.tryAcquire("a");
		limiter.tryAcquire("b");
		limiter.tryAcquire("a");

		// when
		limiter.tryAcquire("c");

		// then
		assertEquals(2, limiter.trackedClients());
		assertTrue(limiter.tryAcquire("a").isPresent());
		assertTrue(limiter.tryAcquire("b").isEmpty());
	}

	@Test
	void shouldReportAtLeastOneSecondUntilRetry()
	{
		// given
		RateLimiter limiter = new RateLimiter(1, Duration.ofMillis(300), 10, clock);
		limiter.tryAcquire("a");

		// when
		OptionalLong retryAfterSeconds = limiter.tryAcquire("a");

		// then
		assertEquals(OptionalLong.of(1), retryAfterSeconds);
	}
}
