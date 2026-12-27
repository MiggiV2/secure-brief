package de.mymiggi.securebrief.ratelimit;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.OptionalLong;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

@ApplicationScoped
class SharedRateLimiter
{
	private static final String COUNT_CALL = """
		INSERT INTO create_quota AS quota (client_hash, calls, window_ends_at)
		VALUES (:clientHash, 1, :newEnd)
		ON CONFLICT (client_hash) DO UPDATE SET
			calls = CASE WHEN quota.window_ends_at <= :now THEN 1 ELSE LEAST(quota.calls, :max) + 1 END,
			window_ends_at = CASE WHEN quota.window_ends_at <= :now THEN excluded.window_ends_at ELSE quota.window_ends_at END
		RETURNING calls, window_ends_at
		""";

	private final EntityManager entityManager;
	private final RateLimitConfig config;
	private final Clock clock;

	public SharedRateLimiter(EntityManager entityManager, RateLimitConfig config, Clock clock)
	{
		this.entityManager = entityManager;
		this.config = config;
		this.clock = clock;
	}

	@Transactional
	public OptionalLong tryAcquire(String client)
	{
		RateLimitConfig.Quota quota = config.create();
		Instant now = clock.instant();
		Object[] counted = (Object[])entityManager.createNativeQuery(COUNT_CALL)
			.setParameter("clientHash", sha256(client))
			.setParameter("newEnd", now.plus(quota.window()))
			.setParameter("now", now)
			.setParameter("max", quota.max())
			.getSingleResult();
		RateWindow window = new RateWindow((Instant)counted[1], (Integer)counted[0]);
		return window.calls() > quota.max() ? OptionalLong.of(window.secondsLeft(now)) : OptionalLong.empty();
	}

	@Transactional
	public void forgetExpired()
	{
		entityManager.createNativeQuery("DELETE FROM create_quota WHERE window_ends_at <= :now")
			.setParameter("now", clock.instant())
			.executeUpdate();
	}

	private static byte[] sha256(String value)
	{
		try
		{
			return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
		}
		catch (NoSuchAlgorithmException e)
		{
			throw new IllegalStateException(e);
		}
	}
}
