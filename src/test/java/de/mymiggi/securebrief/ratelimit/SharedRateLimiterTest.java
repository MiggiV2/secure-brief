package de.mymiggi.securebrief.ratelimit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.OptionalLong;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;

import de.mymiggi.securebrief.time.MutableClock;

@QuarkusTest
@TestProfile(RateLimitProfile.class)
class SharedRateLimiterTest
{
	@Inject
	MutableClock clock;

	@Inject
	EntityManager entityManager;

	@Inject
	RateLimitConfig config;

	@AfterEach
	void reset()
	{
		clock.reset();
		QuarkusTransaction.requiringNew().run(() -> entityManager.createNativeQuery("DELETE FROM create_quota").executeUpdate());
	}

	@Test
	void shouldCountTogetherAcrossInstances()
	{
		// given
		SharedRateLimiter firstPod = new SharedRateLimiter(entityManager, config, clock);
		SharedRateLimiter secondPod = new SharedRateLimiter(entityManager, config, clock);
		acquire(firstPod, "a");
		acquire(secondPod, "a");

		// when
		OptionalLong retryAfterSeconds = acquire(firstPod, "a");

		// then
		assertEquals(OptionalLong.of(3600), retryAfterSeconds);
		assertTrue(acquire(secondPod, "a").isPresent());
		assertTrue(acquire(secondPod, "b").isEmpty());
	}

	@Test
	void shouldNotExceedTheLimitUnderConcurrentCalls() throws Exception
	{
		// given
		SharedRateLimiter limiter = new SharedRateLimiter(entityManager, config, clock);
		List<Callable<OptionalLong>> calls = Stream.generate(() -> (Callable<OptionalLong>)() -> acquire(limiter, "a")).limit(20).toList();

		// when
		long allowed = 0;
		try (ExecutorService executor = Executors.newFixedThreadPool(8))
		{
			for (Future<OptionalLong> result : executor.invokeAll(calls))
			{
				allowed += result.get().isEmpty() ? 1 : 0;
			}
		}

		// then
		assertEquals(2, allowed);
	}

	@Test
	void shouldForgetOnlyClientsWhoseWindowHasEnded()
	{
		// given
		SharedRateLimiter limiter = new SharedRateLimiter(entityManager, config, clock);
		acquire(limiter, "old");
		clock.advance(Duration.ofMinutes(40));
		acquire(limiter, "recent");
		clock.advance(Duration.ofMinutes(20));

		// when
		QuarkusTransaction.requiringNew().run(limiter::forgetExpired);

		// then
		assertEquals(1L, entityManager.createNativeQuery("SELECT count(*) FROM create_quota", Long.class).getSingleResult());
		acquire(limiter, "recent");
		assertTrue(acquire(limiter, "recent").isPresent());
	}

	private static OptionalLong acquire(SharedRateLimiter limiter, String client)
	{
		return QuarkusTransaction.requiringNew().call(() -> limiter.tryAcquire(client));
	}
}
