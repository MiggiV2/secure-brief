package de.mymiggi.securebrief.ratelimit;

import java.time.Clock;
import java.util.OptionalLong;

import jakarta.enterprise.context.ApplicationScoped;

import io.quarkus.scheduler.Scheduled;

@ApplicationScoped
class RateLimiters
{
	private final boolean enabled;
	private final RateLimiter create;
	private final RateLimiter read;

	public RateLimiters(RateLimitConfig config, Clock clock)
	{
		this.enabled = config.enabled();
		this.create = limiter(config.create(), config.maxTrackedClients(), clock);
		this.read = limiter(config.read(), config.maxTrackedClients(), clock);
	}

	public OptionalLong tryCreate(String client)
	{
		return enabled ? create.tryAcquire(client) : OptionalLong.empty();
	}

	public OptionalLong tryRead(String client)
	{
		return enabled ? read.tryAcquire(client) : OptionalLong.empty();
	}

	@Scheduled(every = "{brief.cleanup.interval}")
	void forgetExpired()
	{
		create.forgetExpired();
		read.forgetExpired();
	}

	private static RateLimiter limiter(RateLimitConfig.Quota quota, int maxTrackedClients, Clock clock)
	{
		return new RateLimiter(quota.max(), quota.window(), maxTrackedClients, clock);
	}
}
