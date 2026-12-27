package de.mymiggi.securebrief;

import java.time.Clock;
import java.util.OptionalLong;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class RateLimiters
{
	private final boolean enabled;
	private final RateLimiter create;
	private final RateLimiter read;

	public RateLimiters(BriefConfig config, Clock clock)
	{
		BriefConfig.RateLimit rateLimit = config.rateLimit();
		this.enabled = rateLimit.enabled();
		this.create = limiter(rateLimit.create(), rateLimit.maxTrackedClients(), clock);
		this.read = limiter(rateLimit.read(), rateLimit.maxTrackedClients(), clock);
	}

	public OptionalLong tryCreate(String client)
	{
		return enabled ? create.tryAcquire(client) : OptionalLong.empty();
	}

	public OptionalLong tryRead(String client)
	{
		return enabled ? read.tryAcquire(client) : OptionalLong.empty();
	}

	private static RateLimiter limiter(BriefConfig.Quota quota, int maxTrackedClients, Clock clock)
	{
		return new RateLimiter(quota.max(), quota.window(), maxTrackedClients, clock);
	}
}
